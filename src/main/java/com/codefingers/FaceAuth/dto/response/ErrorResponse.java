package com.codefingers.FaceAuth.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ErrorResponse {
    private String error;
    private String message;
    private String path;
    private Integer status;
    private LocalDateTime timestamp;
    private String traceId;

    public static ErrorResponse of(String error, String message, Integer status) {
        return ErrorResponse.builder()
                .error(error)
                .message(message)
                .status(status)
                .timestamp(LocalDateTime.now())
                .build();
    }
}