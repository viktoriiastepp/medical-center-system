package com.medicalcenter.security;

import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.UserAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Gives controllers the logged-in user, which they pass to the services. */
@Service
public class CurrentUserService {

    private final UserAccountRepository userAccountRepository;

    public CurrentUserService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public UserAccount current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new UnauthorizedActionException("You must be logged in");
        }
        return userAccountRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new UnauthorizedActionException("You must be logged in"));
    }
}
