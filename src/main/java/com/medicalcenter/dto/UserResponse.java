package com.medicalcenter.dto;

import com.medicalcenter.model.Role;
import com.medicalcenter.model.UserAccount;

public record UserResponse(String username, String fullName, Role role) {

    public static UserResponse from(UserAccount u) {
        return new UserResponse(u.getUsername(), u.getFullName(), u.getRole());
    }
}
