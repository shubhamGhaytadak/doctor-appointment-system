package com.appointment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.appointment.dto.Dtos.AuthResponse;
import com.appointment.dto.Dtos.LoginRequest;
import com.appointment.dto.Dtos.RegisterRequest;
import com.appointment.entity.Doctor;
import com.appointment.entity.Role;
import com.appointment.entity.User;
import com.appointment.exception.AccountPendingException;
import com.appointment.repository.DoctorRepository;
import com.appointment.repository.PatientRepository;
import com.appointment.repository.UserRepository;
import com.appointment.security.JwtUtil;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock JwtUtil jwt;
    @Mock PatientRepository patients;
    @Mock DoctorRepository doctors;
    @InjectMocks AuthService service;

    private RegisterRequest req(String role, String specialization) {
        return new RegisterRequest("Sam", "sam@x.com", "password1", role, specialization, 3, 500.0);
    }

    @Test
    void registerPatient_createsProfileAndReturnsToken() {
        when(users.existsByEmail("sam@x.com")).thenReturn(false);
        when(encoder.encode("password1")).thenReturn("hash");
        when(jwt.generate("sam@x.com", "PATIENT")).thenReturn("tok");

        AuthResponse r = service.register(req("PATIENT", null));

        assertThat(r.token()).isEqualTo("tok");
        assertThat(r.role()).isEqualTo("PATIENT");
        verify(patients).save(any());
    }

    @Test
    void registerDoctor_isPendingAndGetsNoToken() {
        when(users.existsByEmail("sam@x.com")).thenReturn(false);
        when(encoder.encode("password1")).thenReturn("hash");

        AuthResponse r = service.register(req("DOCTOR", "Cardiology"));

        assertThat(r.token()).isNull();
        ArgumentCaptor<Doctor> captor = ArgumentCaptor.forClass(Doctor.class);
        verify(doctors).save(captor.capture());
        assertThat(captor.getValue().getApproved()).isFalse();
        verifyNoInteractions(jwt);
    }

    @Test
    void registerDoctor_withoutSpecialization_isRejected() {
        when(users.existsByEmail("sam@x.com")).thenReturn(false);

        assertThatThrownBy(() -> service.register(req("DOCTOR", " "))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registerAsAdmin_isRejected() {
        when(users.existsByEmail("sam@x.com")).thenReturn(false);

        assertThatThrownBy(() -> service.register(req("ADMIN", null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PATIENT or DOCTOR");
    }

    @Test
    void registerDuplicateEmail_isRejected() {
        when(users.existsByEmail("sam@x.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(req("PATIENT", null))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void login_wrongPassword_isRejected() {
        User u = new User();
        u.setEmail("sam@x.com"); u.setPassword("hash"); u.setRole(Role.PATIENT);
        when(users.findByEmail("sam@x.com")).thenReturn(Optional.of(u));
        when(encoder.matches("bad", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("sam@x.com", "bad"))).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void login_pendingDoctor_isBlocked() {
        User u = new User();
        u.setEmail("doc@x.com"); u.setPassword("hash"); u.setRole(Role.DOCTOR);
        Doctor d = new Doctor();
        d.setApproved(false);
        when(users.findByEmail("doc@x.com")).thenReturn(Optional.of(u));
        when(encoder.matches("password1", "hash")).thenReturn(true);
        when(doctors.findByUserEmail("doc@x.com")).thenReturn(Optional.of(d));

        assertThatThrownBy(() -> service.login(new LoginRequest("doc@x.com", "password1")))
                .isInstanceOf(AccountPendingException.class);
    }

    @Test
    void login_approvedDoctor_getsToken() {
        User u = new User();
        u.setName("Doc"); u.setEmail("doc@x.com"); u.setPassword("hash"); u.setRole(Role.DOCTOR);
        Doctor d = new Doctor();
        d.setApproved(true);
        when(users.findByEmail("doc@x.com")).thenReturn(Optional.of(u));
        when(encoder.matches("password1", "hash")).thenReturn(true);
        when(doctors.findByUserEmail("doc@x.com")).thenReturn(Optional.of(d));
        when(jwt.generate("doc@x.com", "DOCTOR")).thenReturn("tok");

        assertThat(service.login(new LoginRequest("doc@x.com", "password1")).token()).isEqualTo("tok");
    }
}
