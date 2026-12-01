package com.medicalcenter.service;

import com.medicalcenter.dto.CreateUserRequest;
import com.medicalcenter.dto.UpdateRoleRequest;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.ResourceNotFoundException;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.SpecialistRepository;
import com.medicalcenter.repository.UserAccountRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** System administrator manages login accounts, roles and permissions. */
@Service
public class UserAdminService {

    private final UserAccountRepository users;
    private final SpecialistRepository specialists;
    private final AccessControlService access;
    private final PasswordEncoder passwordEncoder;

    public UserAdminService(UserAccountRepository users, SpecialistRepository specialists,
                            AccessControlService access, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.specialists = specialists;
        this.access = access;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserAccount> list(UserAccount actor) {
        access.requireRole(actor, "list user accounts", Role.ADMIN);
        return users.findAll();
    }

    @Transactional
    public UserAccount create(CreateUserRequest request, UserAccount actor) {
        access.requireRole(actor, "create user accounts", Role.ADMIN);
        String username = request.username().trim();
        if (username.isEmpty()) {
            throw new InvalidOperationException("Username is required");
        }
        if (users.findByUsername(username).isPresent()) {
            throw new DuplicateResourceException("A user with username " + username + " already exists");
        }
        return users.save(new UserAccount(username, passwordEncoder.encode(request.password()),
                request.fullName().trim(), request.role()));
    }

    @Transactional
    public UserAccount changeRole(String username, UpdateRoleRequest request, UserAccount actor) {
        access.requireRole(actor, "change user roles", Role.ADMIN);
        UserAccount target = users.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("No user found with username " + username));
        if (target.getUsername().equals(actor.getUsername()) && request.role() != Role.ADMIN) {
            throw new InvalidOperationException("You cannot remove your own ADMIN role");
        }
        if (specialists.findByUserAccountUsername(target.getUsername()).isPresent()
                && request.role() != target.getRole()) {
            throw new InvalidOperationException(
                    "Cannot change the role of a user who is linked to a specialist. "
                            + "Unlink or remove the specialist first, or keep the same role.");
        }
        target.setRole(request.role());
        return users.save(target);
    }
}
