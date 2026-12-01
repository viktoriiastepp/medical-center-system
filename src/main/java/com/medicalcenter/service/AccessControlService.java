package com.medicalcenter.service;

import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.MedicalCase;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.UserAccount;
import org.springframework.stereotype.Service;

/** All role and ownership rules in one place. Services call this before changing anything. */
@Service
public class AccessControlService {

    public void requireRole(UserAccount user, String action, Role... allowed) {
        if (user == null || !user.hasRole(allowed)) {
            String role = user == null ? "Anonymous user" : user.getRole().name();
            throw new UnauthorizedActionException(role + " is not allowed to " + action);
        }
    }

    /** Only the responsible specialist, with the role that matches the case's specialty, may edit a case. */
    public boolean canEditCase(UserAccount user, MedicalCase medicalCase) {
        return user != null
                && user.getRole() == medicalCase.getSpecialty().getSpecialistRole()
                && medicalCase.getSpecialist().isAccount(user);
    }

    public void requireCanEditCase(UserAccount user, MedicalCase medicalCase) {
        if (!canEditCase(user, medicalCase)) {
            throw new UnauthorizedActionException("Only the responsible "
                    + medicalCase.getSpecialty().getSpecialistRole().name().toLowerCase()
                    + " can edit case " + medicalCase.getCode());
        }
    }

    /** Clinical notes are visible to specialists only: not to reception, finance or the system admin. */
    public boolean canViewClinicalRecord(UserAccount user) {
        return user != null && user.hasRole(Role.DENTIST, Role.PODIATRIST);
    }
}
