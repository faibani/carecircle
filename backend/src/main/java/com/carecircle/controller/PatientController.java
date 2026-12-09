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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Everything a patient can do: log data, share with others, see the plan
@RestController
@RequestMapping("/api/patient")
public class PatientController {

    @Autowired
    private AuthService auth;
    @Autowired
    private ReportService reports;
    @Autowired
    private AlertService alerts;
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

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Entry not found.");
    }

    // ---------------- dashboard ----------------

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        Map<String, Object> result = reports.today(me.id);
        result.put("summary", reports.summary(me.id));
        return result;
    }

    @GetMapping("/plan")
    public Map<String, Object> plan(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        List<CarePlan> history = plans.findByPatientIdOrderByCreatedAtDesc(me.id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("current", history.isEmpty() ? null : history.get(0));
        result.put("history", history);
        return result;
    }

    // ---------------- blood sugar readings ----------------

    @GetMapping("/readings")
    public List<Reading> getReadings(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        List<Reading> list = readings.findByPatientIdOrderByReadingTimeDesc(me.id);
        reports.markStatus(list, reports.currentPlan(me.id));
        return list;
    }

    @PostMapping("/readings")
    public Reading addReading(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        User me = auth.getUser(request, "PATIENT");
        double glucose = Check.number(body.get("glucose"), "Blood sugar");
        if (glucose <= 0 || glucose > 50) throw Check.error("Blood sugar must be between 0 and 50 mmol/L.");

        Reading r = new Reading();
        r.patientId = me.id;
        r.glucose = glucose;
        r.readingTime = Check.time(body.get("time"));
        r.note = Check.text(body.get("note"));
        readings.save(r);

        alerts.checkReading(me, r);   // emails caregivers if the reading is out of range
        r.status = reports.statusOf(r.glucose, reports.currentPlan(me.id));
        return r;
    }

    @DeleteMapping("/readings/{id}")
    public void deleteReading(HttpServletRequest request, @PathVariable Long id) {
        User me = auth.getUser(request, "PATIENT");
        Reading r = readings.findById(id).orElseThrow(this::notFound);
        if (!r.patientId.equals(me.id)) throw notFound();
        readings.delete(r);
    }

    // ---------------- meals ----------------

    @GetMapping("/meals")
    public List<Meal> getMeals(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        return meals.findByPatientIdOrderByMealTimeDesc(me.id);
    }

    @PostMapping("/meals")
    public Meal addMeal(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        User me = auth.getUser(request, "PATIENT");
        double carbs = Check.number(body.get("carbs"), "Carbs");
        if (carbs < 0 || carbs > 1000) throw Check.error("Carbs must be between 0 and 1000 grams.");

        Meal m = new Meal();
        m.patientId = me.id;
        m.carbs = carbs;
        m.description = Check.text(body.get("description"));
        if (m.description.isEmpty()) m.description = "Meal";
        m.mealTime = Check.time(body.get("time"));
        return meals.save(m);
    }

    @DeleteMapping("/meals/{id}")
    public void deleteMeal(HttpServletRequest request, @PathVariable Long id) {
        User me = auth.getUser(request, "PATIENT");
        Meal m = meals.findById(id).orElseThrow(this::notFound);
        if (!m.patientId.equals(me.id)) throw notFound();
        meals.delete(m);
    }

    // ---------------- medication ----------------

    @GetMapping("/medications")
    public List<Medication> getMedications(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        return medications.findByPatientIdOrderByTakenTimeDesc(me.id);
    }

    @PostMapping("/medications")
    public Medication addMedication(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        User me = auth.getUser(request, "PATIENT");
        String name = Check.text(body.get("name"));
        if (name.isEmpty()) throw Check.error("Medication name is required.");

        Medication m = new Medication();
        m.patientId = me.id;
        m.name = name;
        m.dose = Check.text(body.get("dose"));
        m.takenTime = Check.time(body.get("time"));
        return medications.save(m);
    }

    @DeleteMapping("/medications/{id}")
    public void deleteMedication(HttpServletRequest request, @PathVariable Long id) {
        User me = auth.getUser(request, "PATIENT");
        Medication m = medications.findById(id).orElseThrow(this::notFound);
        if (!m.patientId.equals(me.id)) throw notFound();
        medications.delete(m);
    }

    // ---------------- sharing ----------------

    @GetMapping("/shares")
    public List<Share> getShares(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        return shares.findByPatientIdOrderByIdDesc(me.id);
    }

    @PostMapping("/shares")
    public Share invite(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        User me = auth.getUser(request, "PATIENT");
        String email = Check.text(body.get("email")).toLowerCase();
        if (!email.contains("@")) throw Check.error("Please enter a valid email.");
        if (email.equals(me.email)) throw Check.error("You cannot invite yourself.");

        User invitee = users.findByEmailIgnoreCase(email).orElse(null);
        if (invitee != null && (invitee.role.equals("PATIENT") || invitee.role.equals("ADMIN"))) {
            throw Check.error("Records can only be shared with a doctor, nurse or caregiver.");
        }

        Share share = shares.findByPatientIdAndInviteeEmailIgnoreCase(me.id, email).orElse(null);
        if (share != null && (share.status.equals("PENDING") || share.status.equals("ACCEPTED"))) {
            throw Check.error("You already invited this person.");
        }
        if (share == null) {
            share = new Share();
            share.patientId = me.id;
            share.patientName = me.fullName;
            share.inviteeEmail = email;
        }
        share.status = "PENDING";
        share.createdAt = LocalDateTime.now();
        share.canSeeReadings = Check.yes(body.get("canSeeReadings"));
        share.canSeeMeals = Check.yes(body.get("canSeeMeals"));
        share.canSeeMedication = Check.yes(body.get("canSeeMedication"));
        if (invitee != null) {
            share.inviteeId = invitee.id;
            share.inviteeName = invitee.fullName;
            share.inviteeRole = invitee.role;
        }
        return shares.save(share);
    }

    // Change what one person is allowed to see
    @PutMapping("/shares/{id}")
    public Share updatePermissions(HttpServletRequest request, @PathVariable Long id,
                                   @RequestBody Map<String, Object> body) {
        User me = auth.getUser(request, "PATIENT");
        Share share = ownShare(id, me);
        share.canSeeReadings = Check.yes(body.get("canSeeReadings"));
        share.canSeeMeals = Check.yes(body.get("canSeeMeals"));
        share.canSeeMedication = Check.yes(body.get("canSeeMedication"));
        return shares.save(share);
    }

    // Take access back. The person can no longer open the data.
    @PostMapping("/shares/{id}/revoke")
    public Share revoke(HttpServletRequest request, @PathVariable Long id) {
        User me = auth.getUser(request, "PATIENT");
        Share share = ownShare(id, me);
        share.status = "REVOKED";
        return shares.save(share);
    }

    private Share ownShare(Long id, User me) {
        Share share = shares.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite not found."));
        if (!share.patientId.equals(me.id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite not found.");
        }
        return share;
    }

    // ---------------- who viewed my records ----------------

    @GetMapping("/views")
    public List<ViewLog> views(HttpServletRequest request) {
        User me = auth.getUser(request, "PATIENT");
        return viewLogs.findByPatientIdOrderByViewedAtDesc(me.id);
    }
}
