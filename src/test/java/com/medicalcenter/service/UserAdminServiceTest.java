package com.medicalcenter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.medicalcenter.TestData;
import com.medicalcenter.dto.CreateUserRequest;
import com.medicalcenter.dto.UpdateRoleRequest;
import com.medicalcenter.exception.DuplicateResourceException;
import com.medicalcenter.exception.InvalidOperationException;
import com.medicalcenter.exception.UnauthorizedActionException;
import com.medicalcenter.model.Role;
import com.medicalcenter.model.Specialist;
import com.medicalcenter.model.SpecialtyType;
import com.medicalcenter.model.UserAccount;
import com.medicalcenter.repository.SpecialistRepository;
import com.medicalcenter.repository.UserAccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAdminServiceTest {

    @Mock UserAccountRepository users;
    @Mock SpecialistRepository specialists;
    @Mock PasswordEncoder passwordEncoder;

    UserAdminService service;

    @BeforeEach
    void setUp() {
        service = new UserAdminService(users, specialists, new AccessControlService(), passwordEncoder);
        when(passwordEncoder.encode(anyString())).thenReturn("{bcrypt}hash");
        when(users.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void create_trimsUsernameBeforeDuplicateCheck() {
        when(users.findByUsername("dr.brown")).thenReturn(Optional.of(TestData.dentist()));

        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> service.create(new CreateUserRequest(" dr.brown ", "demo123", "Dr. Brown", Role.DENTIST),
                        TestData.admin()));
        assertTrue(ex.getMessage().contains("dr.brown"));
        verify(users, never()).save(any());
    }

    @Test
    void create_savesTrimmedUsername() {
        when(users.findByUsername("dr.new")).thenReturn(Optional.empty());

        UserAccount saved = service.create(
                new CreateUserRequest("  dr.new  ", "demo123", "  Dr. New  ", Role.DENTIST), TestData.admin());

        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).save(captor.capture());
        assertEquals("dr.new", captor.getValue().getUsername());
        assertEquals("dr.new", saved.getUsername());
        assertEquals("Dr. New", saved.getFullName());
        verify(passwordEncoder).encode("demo123");
    }

    @Test
    void create_rejectsNonAdmin() {
        assertThrows(UnauthorizedActionException.class,
                () -> service.create(new CreateUserRequest("x", "demo123", "X", Role.FINANCE),
                        TestData.receptionist()));
    }

    @Test
    void changeRole_rejectsUserLinkedToSpecialist() {
        when(users.findByUsername("dr.brown")).thenReturn(Optional.of(TestData.dentist()));
        when(specialists.findByUserAccountUsername("dr.brown"))
                .thenReturn(Optional.of(new Specialist("Dr. Brown", SpecialtyType.DENTISTRY, TestData.dentist())));

        InvalidOperationException ex = assertThrows(InvalidOperationException.class,
                () -> service.changeRole("dr.brown", new UpdateRoleRequest(Role.RECEPTIONIST), TestData.admin()));
        assertTrue(ex.getMessage().toLowerCase().contains("specialist"));
        verify(users, never()).save(any());
    }

    @Test
    void changeRole_allowsSameRoleWhenLinkedToSpecialist() {
        when(users.findByUsername("dr.brown")).thenReturn(Optional.of(TestData.dentist()));
        when(specialists.findByUserAccountUsername("dr.brown"))
                .thenReturn(Optional.of(new Specialist("Dr. Brown", SpecialtyType.DENTISTRY, TestData.dentist())));

        UserAccount saved = service.changeRole("dr.brown", new UpdateRoleRequest(Role.DENTIST), TestData.admin());

        assertEquals(Role.DENTIST, saved.getRole());
        verify(users).save(any(UserAccount.class));
    }

    @Test
    void changeRole_rejectsRemovingOwnAdminRole() {
        when(users.findByUsername("admin")).thenReturn(Optional.of(TestData.admin()));

        assertThrows(InvalidOperationException.class,
                () -> service.changeRole("admin", new UpdateRoleRequest(Role.FINANCE), TestData.admin()));
    }

    @Test
    void list_returnsAllUsersForAdmin() {
        when(users.findAll()).thenReturn(List.of(TestData.admin(), TestData.receptionist()));

        assertEquals(2, service.list(TestData.admin()).size());
    }
}
