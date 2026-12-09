package com.carecircle.service;

import com.carecircle.model.User;
import com.carecircle.repo.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Handles passwords and login tokens.
// After login the browser gets a random token and sends it back in every request.
@Service
public class AuthService {

    @Autowired
    private UserRepository users;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Map<String, Long> tokens = new ConcurrentHashMap<>();   // token -> user id

    public String hash(String password) {
        return encoder.encode(password);
    }

    public boolean passwordMatches(String password, String hash) {
        return encoder.matches(password, hash);
    }

    public String createToken(User user) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, user.id);
        return token;
    }

    public void removeToken(HttpServletRequest request) {
        String token = readToken(request);
        if (token != null) tokens.remove(token);
    }

    // Finds the logged-in user. If allowedRoles are given, the user must have one of them.
    public User getUser(HttpServletRequest request, String... allowedRoles) {
        String token = readToken(request);
        Long id = (token == null) ? null : tokens.get(token);
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again.");
        }
        User user = users.findById(id).orElse(null);
        if (user == null || !user.active) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in again.");
        }
        if (allowedRoles.length > 0) {
            boolean allowed = false;
            for (String role : allowedRoles) {
                if (role.equals(user.role)) allowed = true;
            }
            if (!allowed) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to do this.");
            }
        }
        return user;
    }

    private String readToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
