package com.carecircle.service;

import com.carecircle.model.CarePlan;
import com.carecircle.model.Meal;
import com.carecircle.model.Reading;
import com.carecircle.repo.CarePlanRepository;
import com.carecircle.repo.MealRepository;
import com.carecircle.repo.ReadingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Calculations: current plan, in-range check, today's numbers and the 30-day summary
@Service
public class ReportService {

    public static final double DEFAULT_LOW = 4.0;
    public static final double DEFAULT_HIGH = 10.0;

    @Autowired
    private ReadingRepository readings;
    @Autowired
    private MealRepository meals;
    @Autowired
    private CarePlanRepository plans;

    // The newest plan, or null if the doctor has not written one
    public CarePlan currentPlan(Long patientId) {
        List<CarePlan> list = plans.findByPatientIdOrderByCreatedAtDesc(patientId);
        if (list.isEmpty()) return null;
        return list.get(0);
    }

    public double low(CarePlan plan) {
        return plan == null ? DEFAULT_LOW : plan.targetLow;
    }

    public double high(CarePlan plan) {
        return plan == null ? DEFAULT_HIGH : plan.targetHigh;
    }

    public String statusOf(double glucose, CarePlan plan) {
        if (glucose < low(plan)) return "LOW";
        if (glucose > high(plan)) return "HIGH";
        return "IN_RANGE";
    }

    public void markStatus(List<Reading> list, CarePlan plan) {
        for (Reading r : list) {
            r.status = statusOf(r.glucose, plan);
        }
    }

    private double round(double x) {
        return Math.round(x * 10.0) / 10.0;
    }

    // Numbers for the patient dashboard: today's readings and carbs compared with the plan
    public Map<String, Object> today(Long patientId) {
        CarePlan plan = currentPlan(patientId);
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();

        List<Reading> todayReadings = readings.findByPatientIdAndReadingTimeAfterOrderByReadingTimeDesc(patientId, startOfDay);
        int inRange = 0;
        for (Reading r : todayReadings) {
            if (statusOf(r.glucose, plan).equals("IN_RANGE")) inRange++;
        }

        double carbs = 0;
        for (Meal m : meals.findByPatientIdAndMealTimeAfter(patientId, startOfDay)) {
            carbs += m.carbs;
        }

        Reading latest = readings.findFirstByPatientIdOrderByReadingTimeDesc(patientId).orElse(null);
        if (latest != null) latest.status = statusOf(latest.glucose, plan);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("plan", plan);
        result.put("low", low(plan));
        result.put("high", high(plan));
        result.put("carbLimit", plan == null ? null : plan.dailyCarbLimit);
        result.put("latest", latest);
        result.put("readingsToday", todayReadings.size());
        result.put("inRangeToday", inRange);
        result.put("carbsToday", round(carbs));
        return result;
    }

    // 30-day summary a doctor can read in a minute
    public Map<String, Object> summary(Long patientId) {
        CarePlan plan = currentPlan(patientId);
        LocalDateTime since = LocalDateTime.now().minusDays(30);
        List<Reading> list = readings.findByPatientIdAndReadingTimeAfterOrderByReadingTimeDesc(patientId, since);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", list.size());
        if (list.isEmpty()) return result;

        double total = 0, min = list.get(0).glucose, max = list.get(0).glucose;
        int inRange = 0, high = 0, low = 0;
        for (Reading r : list) {
            total += r.glucose;
            if (r.glucose < min) min = r.glucose;
            if (r.glucose > max) max = r.glucose;
            String status = statusOf(r.glucose, plan);
            if (status.equals("IN_RANGE")) inRange++;
            if (status.equals("HIGH")) high++;
            if (status.equals("LOW")) low++;
        }
        result.put("average", round(total / list.size()));
        result.put("min", round(min));
        result.put("max", round(max));
        result.put("inRangePercent", Math.round(100.0 * inRange / list.size()));
        result.put("highCount", high);
        result.put("lowCount", low);

        // average carbs on the days that have meals logged
        double carbTotal = 0;
        Set<LocalDate> days = new HashSet<>();
        for (Meal m : meals.findByPatientIdAndMealTimeAfter(patientId, since)) {
            carbTotal += m.carbs;
            days.add(m.mealTime.toLocalDate());
        }
        if (!days.isEmpty()) result.put("avgDailyCarbs", round(carbTotal / days.size()));
        return result;
    }
}
