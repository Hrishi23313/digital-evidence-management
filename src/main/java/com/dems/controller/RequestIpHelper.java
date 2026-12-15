package com.dems.controller;

import jakarta.servlet.http.HttpServletRequest;

final class RequestIpHelper {

    private RequestIpHelper() {}

    static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
