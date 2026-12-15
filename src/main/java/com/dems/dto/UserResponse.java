package com.dems.dto;

import com.dems.model.Role;
import java.time.Instant;

public record UserResponse(
    Long id,
    String username,
    String fullName,
    Role role,
    boolean active,
    Instant createdAt
) {}
