package com.codefingers.FaceAuth.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Component
public class ImageValidator {

    private static final Set<String> VALID_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png"
    );

    private static final long MAX_SIZE = 5 * 1024 * 1024; // 5MB

    public boolean isValid(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }

        if (file.getSize() > MAX_SIZE) {
            return false;
        }

        String contentType = file.getContentType();
        return contentType != null && VALID_CONTENT_TYPES.contains(contentType);
    }
}