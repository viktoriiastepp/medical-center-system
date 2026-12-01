package com.medicalcenter.service;

import com.medicalcenter.dto.SpecialistRequest;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.ResourceNotFoundException;
import com.medicalcenter.exception.SpecialistNotFoundException;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.SpecialtyType;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.SpecialistRepository;
import com.medicalcenter.repository.UserAccountRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reception maintains specialists and departments (specialty types).
 * A specialist is always linked to an existing dentist/podiatrist login.
 */
@Service
public class SpecialistAdminService {

    private final SpecialistRepository specialists;
    private final UserAccountRepository users;
    private final AccessControlService access;

    public SpecialistAdminService(SpecialistRepository specialists, UserAccountRepository users,
                                  AccessControlService access) {
        this.specialists = specialists;
        this.users = users;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<Specialist> list() {
        return specialists.findAll();
    }

    @Transactional(readOnly = true)
    public List<SpecialtyType> departments() {
        return Arrays.asList(SpecialtyType.values());
    }

    @Transactional
    public Specialist create(SpecialistRequest request, UserAccount actor) {
        access.requireRole(actor, "create specialists", Role.RECEPTIONIST, Role.ADMIN);
        UserAccount linked = users.findByUsername(request.username())
                .orElseThrow(() -> new ResourceNotFoundException("No user found with username " + request.username()));
        requireMatchingRole(linked, request.specialty());
        if (specialists.findByUserAccountUsername(linked.getUsername()).isPresent()) {
            throw new DuplicateResourceException("User " + linked.getUsername() + " is already linked to a specialist");
        }
        return specialists.save(new Specialist(request.name().trim(), request.specialty(), linked));
    }

    @Transactional
    public Specialist update(Long id, SpecialistRequest request, UserAccount actor) {
        access.requireRole(actor, "update specialists", Role.RECEPTIONIST, Role.ADMIN);
        Specialist specialist = specialists.findById(id)
                .orElseThrow(() -> new SpecialistNotFoundException(String.valueOf(id)));
        UserAccount linked = users.findByUsername(request.username())
                .orElseThrow(() -> new ResourceNotFoundException("No user found with username " + request.username()));
        requireMatchingRole(linked, request.specialty());
        specialists.findByUserAccountUsername(linked.getUsername())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("User " + linked.getUsername()
                            + " is already linked to a specialist");
                });
        specialist.setName(request.name().trim());
        specialist.setSpecialty(request.specialty());
        specialist.setUserAccount(linked);
        return specialists.save(specialist);
    }

    private void requireMatchingRole(UserAccount user, SpecialtyType specialty) {
        if (user.getRole() != specialty.getSpecialistRole()) {
            throw new InvalidOperationException("User " + user.getUsername() + " has role " + user.getRole()
                    + " but specialty " + specialty + " requires " + specialty.getSpecialistRole());
        }
    }
}
