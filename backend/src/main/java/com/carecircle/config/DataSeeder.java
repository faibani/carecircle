package com.carecircle.config;

import com.carecircle.model.*;
import com.carecircle.repo.*;
import com.carecircle.service.AlertService;
import com.carecircle.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

// Runs once when the database is empty. Creates demo accounts and sample data.
@Component
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private UserRepository users;
    @Autowired
    private ReadingRepository readings;
    @Autowired
    private MealRepository meals;
    @Autowired
    private MedicationRepository medications;
    @Autowired
    private ShareRepository shares;
    @Autowired
    private CarePlanRepository plans;
    @Autowired
    private AuthService auth;
    @Autowired
    private AlertService alerts;

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;

        addUser("Admin", "admin@carecircle.com", "admin123", "ADMIN", null);
        User patient = addUser("Sam Patient", "patient@demo.com", "demo123", "PATIENT", null);
        User doctor = addUser("Dr. Dana Doctor", "doctor@demo.com", "demo123", "DOCTOR", "BC-12345");
        User nurse = addUser("Nina Nurse", "nurse@demo.com", "demo123", "NURSE", "RN-67890");
        User caregiver = addUser("Casey Caregiver", "caregiver@demo.com", "demo123", "CAREGIVER", null);

        // doctor and caregiver already accepted, nurse invite is still pending
        addShare(patient, doctor, "ACCEPTED", true, true, true);
        addShare(patient, caregiver, "ACCEPTED", true, true, false);
        addShare(patient, nurse, "PENDING", true, false, false);

        CarePlan plan = new CarePlan();
        plan.patientId = patient.id;
        plan.doctorId = doctor.id;
        plan.doctorName = doctor.fullName;
        plan.targetLow = 4.0;
        plan.targetHigh = 8.0;
        plan.dailyCarbLimit = 180;
        plan.notes = "Walk 20 minutes after dinner. Keep carbs spread evenly through the day. Check blood sugar before bed.";
        plan.createdAt = LocalDateTime.now().minusDays(6);
        plans.save(plan);

        // sample history for the last 9 days
        double[] morning = {6.2, 7.1, 5.8, 9.4, 6.6, 7.8, 5.5, 8.9, 6.9, 7.2};
        double[] evening = {8.3, 7.4, 6.9, 10.2, 7.7, 8.1, 3.8, 9.1, 7.0, 7.9};
        for (int d = 9; d >= 1; d--) {
            addReading(patient, morning[d], d, 8, "Before breakfast");
            addReading(patient, evening[d], d, 19, "After dinner");
            addMeal(patient, "Oatmeal and fruit", 55, d, 8);
            addMeal(patient, "Chicken rice bowl", 70, d, 13);
            addMeal(patient, "Pasta with salad", 65, d, 19);
            addMedication(patient, "Metformin", "500 mg", d, 8);
        }

        // some entries for today
        LocalDateTime earlier = LocalDateTime.now().minusMinutes(90).withSecond(0).withNano(0);
        Meal breakfast = new Meal();
        breakfast.patientId = patient.id;
        breakfast.description = "Toast and eggs";
        breakfast.carbs = 30;
        breakfast.mealTime = earlier;
        meals.save(breakfast);

        // a high reading right now: the caregiver gets an alert
        Reading high = new Reading();
        high.patientId = patient.id;
        high.glucose = 12.4;
        high.readingTime = LocalDateTime.now().minusMinutes(5).withSecond(0).withNano(0);
        high.note = "Felt thirsty";
        readings.save(high);
        alerts.checkReading(patient, high);

        System.out.println("CareCircle demo data created. See README for the demo logins.");
    }

    private User addUser(String name, String email, String password, String role, String license) {
        User u = new User();
        u.fullName = name;
        u.email = email;
        u.passwordHash = auth.hash(password);
        u.role = role;
        u.licenseNumber = license;
        u.verified = true;
        return users.save(u);
    }

    private void addShare(User patient, User invitee, String status, boolean r, boolean m, boolean med) {
        Share s = new Share();
        s.patientId = patient.id;
        s.patientName = patient.fullName;
        s.inviteeEmail = invitee.email;
        s.inviteeId = invitee.id;
        s.inviteeName = invitee.fullName;
        s.inviteeRole = invitee.role;
        s.status = status;
        s.canSeeReadings = r;
        s.canSeeMeals = m;
        s.canSeeMedication = med;
        shares.save(s);
    }

    private LocalDateTime daysAgo(int days, int hour) {
        return LocalDateTime.now().minusDays(days).withHour(hour).withMinute(0).withSecond(0).withNano(0);
    }

    private void addReading(User patient, double glucose, int days, int hour, String note) {
        Reading r = new Reading();
        r.patientId = patient.id;
        r.glucose = glucose;
        r.readingTime = daysAgo(days, hour);
        r.note = note;
        readings.save(r);
    }

    private void addMeal(User patient, String description, double carbs, int days, int hour) {
        Meal m = new Meal();
        m.patientId = patient.id;
        m.description = description;
        m.carbs = carbs;
        m.mealTime = daysAgo(days, hour);
        meals.save(m);
    }

    private void addMedication(User patient, String name, String dose, int days, int hour) {
        Medication m = new Medication();
        m.patientId = patient.id;
        m.name = name;
        m.dose = dose;
        m.takenTime = daysAgo(days, hour);
        medications.save(m);
    }
}
