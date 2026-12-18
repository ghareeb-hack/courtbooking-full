package com.example.courtbooking.DTO;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequestScope
public class AuthRequestContext {

    private final String requestId = UUID.randomUUID().toString().substring(0, 8);
    private final LocalDateTime timestamp = LocalDateTime.now();

    public String getRequestId() { return requestId; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
