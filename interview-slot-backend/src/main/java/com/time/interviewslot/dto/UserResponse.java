package com.time.interviewslot.dto;

import com.time.interviewslot.model.Role;
import com.time.interviewslot.model.User;

public record UserResponse(String id, String name, String email, Role role) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}
