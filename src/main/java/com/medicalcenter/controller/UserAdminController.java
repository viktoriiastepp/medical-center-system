package com.medicalcenter.controller;

import com.medicalcenter.dto.CreateUserRequest;
import com.medicalcenter.dto.UpdateRoleRequest;
import com.medicalcenter.dto.UserResponse;
import com.medicalcenter.security.CurrentUserService;
import com.medicalcenter.service.UserAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserAdminController {

    private final UserAdminService userAdminService;
    private final CurrentUserService currentUser;

    public UserAdminController(UserAdminService userAdminService, CurrentUserService currentUser) {
        this.userAdminService = userAdminService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<UserResponse> list() {
        return userAdminService.list(currentUser.current()).stream().map(UserResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return UserResponse.from(userAdminService.create(request, currentUser.current()));
    }

    @PutMapping("/{username}/role")
    public UserResponse changeRole(@PathVariable("username") String username,
                                   @Valid @RequestBody UpdateRoleRequest request) {
        return UserResponse.from(userAdminService.changeRole(username, request, currentUser.current()));
    }
}
