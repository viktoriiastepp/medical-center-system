package com.medicalcenter.controller;

import com.medicalcenter.dto.UserResponse;
import com.medicalcenter.security.CurrentUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final CurrentUserService currentUser;

    public AuthController(CurrentUserService currentUser) {
        this.currentUser = currentUser;
    }

    /** Shows who is logged in and with which role. */
    @GetMapping("/me")
    public UserResponse me() {
        return UserResponse.from(currentUser.current());
    }
}
