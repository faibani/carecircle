package com.carecircle.controller;

import com.carecircle.model.User;
import com.carecircle.repo.UserRepository;
import com.carecircle.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

// Admins verify doctors/nurses and can switch accounts on or off
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private UserRepository users;
    @Autowired
    private AuthService auth;

    @GetMapping("/users")
    public List<User> allUsers(HttpServletRequest request) {
        auth.getUser(request, "ADMIN");
        return users.findAll();
    }

    @PostMapping("/users/{id}/verify")
    public User verify(HttpServletRequest request, @PathVariable Long id) {
        auth.getUser(request, "ADMIN");
        User user = findUser(id);
        user.verified = true;
        return users.save(user);
    }

    @PostMapping("/users/{id}/toggle-active")
    public User toggleActive(HttpServletRequest request, @PathVariable Long id) {
        User admin = auth.getUser(request, "ADMIN");
        User user = findUser(id);
        if (user.id.equals(admin.id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own account.");
        }
        user.active = !user.active;
        return users.save(user);
    }

    private User findUser(Long id) {
        return users.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }
}
