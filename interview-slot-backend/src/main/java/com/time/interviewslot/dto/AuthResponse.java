package com.time.interviewslot.dto;

import com.time.interviewslot.model.Role;

public record AuthResponse(String token, String tokenType, String id, String name, String email, Role role) {
}
