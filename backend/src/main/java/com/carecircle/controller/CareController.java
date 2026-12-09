package com.carecircle.controller;

import com.carecircle.model.*;
import com.carecircle.repo.*;
import com.carecircle.service.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Everything for doctors, nurses and caregivers.
// They only see what the patient shared with them.
@RestController
@RequestMapping("/api/care")
public class CareController {

    @Autowired
    private AuthService auth;
    @Autowired
    private ReportService reports;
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
    private ViewLogRepository viewLogs;
    @Autowired
    private AlertRepository alerts;

    // ---------------- invites ----------------

    @GetMapping("/invites")
    public List<Share> pendingInvites(HttpServletRequest request) {
        User me = auth.getUser(request, "DOCTOR", "NURSE", "CAREGIVER");
        return shares.findByInviteeEmailIgnoreCaseAndStatus(me.email, "PENDING");
    }

    @PostMapping("/invites/{id}/accept")
    public Share accept(HttpServletRequest request, @PathVariable Long id) {
        User me = auth.getUser(request, "DOCTOR", "NURSE", "CAREGIVER");
        Share share = myPendingInvite(id, me);
        share.status = "ACCEPTED";
        share.inviteeId = me.id;
        share.inviteeName = me.fullName;
        share.inviteeRole = me.role;
        return shares.save(share);
    }

    @PostMapping("/invites/{id}/decline")
    public Share decline(HttpServletRequest request, @PathVariable Long id) {
        User me = auth.getUser(request, "DOCTOR", "NURSE", "CAREGIVER");
        Share share = myPendingInvite(id, me);
        share.status = "DECLINED";
        return shares.save(share);
    }

    private Share myPendingInvite(Long id, User me) {
        Share share = shares.findById(id).orElse(null);
        if (share == null || !share.status.equals("PENDING") || !share.inviteeEmail.equalsIgnoreCase(me.email)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite not found.");
        }
        return share;
    }

    // ---------------- patient list ----------------

    @GetMapping("/patients")
    public List<Map<String, Object>> myPatients(HttpServletRequest request) {
        User me = auth.getUser(request, "DOCTOR", "NURSE", "CAREGIVER");
        List<Map<String, Object>> result = new ArrayList<>();

        for (Share share : shares.findByInviteeIdAndStatus(me.id, "ACCEPTED")) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("patientId", share.patientId);
            row.put("patientName", share.patientName);
            row.put("canSeeReadings", share.canSeeReadings);
            row.put("canSeeMeals", share.canSeeMeals);
            row.put("canSeeMedication", share.canSeeMedication);

            if (share.canSeeReadings) {
                Reading latest = readings.findFirstByPatientIdOrderByReadingTimeDesc(share.patientId).orElse(null);
                if (latest != null) {
                    latest.status = reports.statusOf(latest.glucose, reports.currentPlan(share.patientId));
                    row.put("latest", latest);
                }
            }
            result.add(row);
        }
        return result;
    }

    // ---------------- one patient ----------------

    @GetMapping("/patients/{patientId}")
    public Map<String, Object> patientDetail(HttpServletRequest request, @PathVariable Long patientId) {
        User me = auth.getUser(request, "DOCTOR", "NURSE", "CAREGIVER");
        Share share = acceptedShare(me, patientId);
        User patient = users.findById(patientId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found."));
        logView(patient, me);

        CarePlan plan = reports.currentPlan(patientId);
        List<Reading> readingList = new ArrayList<>();
        List<Meal> mealList = new ArrayList<>();
        List<Medication> medList = new ArrayList<>();
        // only send what the patient allowed
        if (share.canSeeReadings) {
            readingList = readings.findByPatientIdOrderByReadingTimeDesc(patientId);
            reports.markStatus(readingList, plan);
        }
        if (share.canSeeMeals) mealList = meals.findByPatientIdOrderByMealTimeDesc(patientId);
        if (share.canSeeMedication) medList = medications.findByPatientIdOrderByTakenTimeDesc(patientId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("patientName", patient.fullName);
        result.put("canSeeReadings", share.canSeeReadings);
        result.put("canSeeMeals", share.canSeeMeals);
        result.put("canSeeMedication", share.canSeeMedication);
        result.put("readings", readingList);
        result.put("meals", mealList);
        result.put("medications", medList);
        result.put("summary", share.canSeeReadings ? reports.summary(patientId) : null);
        result.put("plan", plan);
        result.put("planHistory", plans.findByPatientIdOrderByCreatedAtDesc(patientId));
        return result;
    }

    // ---------------- doctor writes a plan ----------------

    @PostMapping("/patients/{patientId}/plan")
    public CarePlan writePlan(HttpServletRequest request, @PathVariable Long patientId,
                              @RequestBody Map<String, Object> body) {
        User me = auth.getUser(request, "DOCTOR");   // only doctors
        acceptedShare(me, patientId);

        double low = Check.number(body.get("targetLow"), "Lowest target");
        double high = Check.number(body.get("targetHigh"), "Highest target");
        double carbs = Check.number(body.get("dailyCarbLimit"), "Daily carb limit");
        if (low <= 0 || high <= low) throw Check.error("The highest target must be bigger than the lowest target.");
        if (carbs <= 0) throw Check.error("Daily carb limit must be more than 0.");

        CarePlan plan = new CarePlan();
        plan.patientId = patientId;
        plan.doctorId = me.id;
        plan.doctorName = me.fullName;
        plan.targetLow = low;
        plan.targetHigh = high;
        plan.dailyCarbLimit = carbs;
        plan.notes = Check.text(body.get("notes"));
        return plans.save(plan);   // old plans stay in the table as history
    }

    // ---------------- alerts (for caregivers) ----------------

    @GetMapping("/alerts")
    public List<Alert> myAlerts(HttpServletRequest request) {
        User me = auth.getUser(request, "DOCTOR", "NURSE", "CAREGIVER");
        return alerts.findByCaregiverIdOrderByCreatedAtDesc(me.id);
    }

    // ---------------- helpers ----------------

    // The patient must have an ACCEPTED share with me, otherwise no access
    private Share acceptedShare(User me, Long patientId) {
        return shares.findByPatientIdAndInviteeIdAndStatus(patientId, me.id, "ACCEPTED").orElseThrow(
                () -> new ResponseStatusException(HttpStatus.FORBIDDEN, "This patient has not shared records with you."));
    }

    // Save "who viewed" but not more than once every 10 minutes per person
    private void logView(User patient, User viewer) {
        ViewLog last = viewLogs.findFirstByPatientIdAndViewerIdOrderByViewedAtDesc(patient.id, viewer.id).orElse(null);
        if (last != null && last.viewedAt.isAfter(LocalDateTime.now().minusMinutes(10))) return;

        ViewLog log = new ViewLog();
        log.patientId = patient.id;
        log.viewerId = viewer.id;
        log.viewerName = viewer.fullName;
        log.viewerRole = viewer.role;
        viewLogs.save(log);
    }
}
