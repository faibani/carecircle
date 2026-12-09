package com.carecircle.controller;

import com.carecircle.model.User;
import com.carecircle.repo.UserRepository;
import com.carecircle.service.AuthService;
import com.carecircle.service.Check;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserRepository users;
    @Autowired
    private AuthService auth;

    private static final List<String> SELF_SIGNUP_ROLES = List.of("PATIENT", "DOCTOR", "NURSE", "CAREGIVER");

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, Object> body) {
        String fullName = Check.text(body.get("fullName"));
        String email = Check.text(body.get("email")).toLowerCase();
        String password = Check.text(body.get("password"));
        String role = Check.text(body.get("role"));
        String license = Check.text(body.get("licenseNumber"));

        if (fullName.isEmpty()) throw Check.error("Full name is required.");
        if (!email.contains("@") || !email.contains(".")) throw Check.error("Please enter a valid email.");
        if (password.length() < 6) throw Check.error("Password must be at least 6 characters.");
        if (!SELF_SIGNUP_ROLES.contains(role)) throw Check.error("Please choose a role.");
        boolean needsVerification = role.equals("DOCTOR") || role.equals("NURSE");
        if (needsVerification && license.isEmpty()) throw Check.error("License number is required for doctors and nurses.");
        if (users.findByEmailIgnoreCase(email).isPresent()) throw Check.error("An account with this email already exists.");

        User user = new User();
        user.fullName = fullName;
        user.email = email;
        user.passwordHash = auth.hash(password);
        user.role = role;
        user.licenseNumber = needsVerification ? license : null;
        user.verified = !needsVerification;
        users.save(user);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("needsVerification", needsVerification);
        result.put("message", needsVerification
                ? "Account created. An administrator must verify your license before you can log in."
                : "Account created. You can log in now.");
        return result;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        String email = Check.text(body.get("email"));
        String password = Check.text(body.get("password"));
        String role = Check.text(body.get("role"));

        User user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !auth.passwordMatches(password, user.passwordHash)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password.");
        }
        if (!user.role.equals(role)) {
            throw Check.error("This account is not registered as " + role.toLowerCase() + ". Please pick the right role.");
        }
        if (!user.active) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been deactivated.");
        if (!user.verified) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is waiting for admin verification.");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", auth.createToken(user));
        result.put("user", userInfo(user));
        return result;
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        return userInfo(auth.getUser(request));
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request) {
        auth.removeToken(request);
    }

    private Map<String, Object> userInfo(User user) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("id", user.id);
        info.put("fullName", user.fullName);
        info.put("email", user.email);
        info.put("role", user.role);
        return info;
    }
}
