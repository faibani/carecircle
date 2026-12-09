package com.carecircle.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

// Small helpers to read and validate values sent from the browser
public class Check {

    public static ResponseStatusException error(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public static String text(Object value) {
        if (value == null) return "";
        return String.valueOf(value).trim();
    }

    public static double number(Object value, String name) {
        String s = text(value);
        if (s.isEmpty()) throw error(name + " is required.");
        try {
            double d = Double.parseDouble(s);
            if (Double.isNaN(d) || Double.isInfinite(d)) throw error(name + " must be a number.");
            return d;
        } catch (NumberFormatException e) {
            throw error(name + " must be a number.");
        }
    }

    public static LocalDateTime time(Object value) {
        String s = text(value);
        if (s.isEmpty()) throw error("Date and time are required.");
        try {
            return LocalDateTime.parse(s);
        } catch (Exception e) {
            throw error("Date and time are not valid.");
        }
    }

    public static boolean yes(Object value) {
        return "true".equals(text(value));
    }
}
