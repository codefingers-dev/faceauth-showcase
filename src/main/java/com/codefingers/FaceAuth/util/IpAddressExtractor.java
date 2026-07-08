package com.codefingers.FaceAuth.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class IpAddressExtractor {

    public String extract(HttpServletRequest request) {
        String[] headers = {"X-Forwarded-For", "X-Real-IP", "X-Client-IP"};

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty()) {
                return ip.split(",")[0].trim();
            }
        }

        return request.getRemoteAddr();
    }
}