package com.recircle.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Guards /admin and /demo with the team's password in {@code X-Admin-Password}. No password set = always closed. */
@Component
class AdminLock implements HandlerInterceptor {
    /** Wrong tries per minute, from everyone together, before all tries are refused for the rest of it. */
    static final int MAX_WRONG = 20;

    private final byte[] password;
    private long minute;
    private int wrong;

    AdminLock(@Value("${recircle.admin-password}") String password) {
        this.password = password.strip().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (request.getMethod().equals("OPTIONS")) return true; // a browser's CORS question carries no password
        if (password.length == 0) throw ApiException.forbidden("ADMIN_OFF", "ADMIN_PASSWORD is not set on the server.");
        check(request.getHeader("X-Admin-Password"));
        return true;
    }

    private synchronized void check(String given) {
        long now = System.currentTimeMillis() / 60_000;
        if (now != minute) {
            minute = now;
            wrong = 0;
        }
        if (wrong >= MAX_WRONG) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_TRIES", "Too many wrong passwords. Wait a minute.");
        }
        if (given == null) throw ApiException.forbidden("ADMIN_ONLY", "This needs the admin password.");
        // browsers only allow plain characters in headers, so the app sends it URL-encoded
        byte[] sent;
        try {
            sent = URLDecoder.decode(given, StandardCharsets.UTF_8).getBytes(StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            sent = new byte[0];
        }
        if (!MessageDigest.isEqual(password, sent)) {
            wrong++;
            throw ApiException.forbidden("ADMIN_ONLY", "The admin password is wrong.");
        }
    }
}
