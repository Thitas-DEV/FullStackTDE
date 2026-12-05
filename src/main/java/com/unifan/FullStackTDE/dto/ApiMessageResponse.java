package com.unifan.FullStackTDE.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiMessageResponse {
    private String message;
    private Object id;
    private Instant timestamp;

    public static ApiMessageResponse of(String message) {
        return ApiMessageResponse.builder()
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    public static ApiMessageResponse of(String message, Object id) {
        return ApiMessageResponse.builder()
                .message(message)
                .id(id)
                .timestamp(Instant.now())
                .build();
    }
}
