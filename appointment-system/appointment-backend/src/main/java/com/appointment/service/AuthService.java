package com.appointment.service;

import com.appointment.dto.Dtos.*;
import com.appointment.entity.Doctor;
import com.appointment.entity.Patient;
import com.appointment.entity.Role;
import com.appointment.entity.User;
import com.appointment.exception.AccountPendingException;
import com.appointment.repository.DoctorRepository;
import com.appointment.repository.PatientRepository;
import com.appointment.repository.UserRepository;
import com.appointment.security.JwtUtil;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;
    private final PatientRepository patients;
    private final DoctorRepository doctors;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtUtil jwt,
                       PatientRepository patients, DoctorRepository doctors) {
        this.users = users; this.encoder = encoder; this.jwt = jwt; this.patients = patients; this.doctors = doctors;
    }

    /** PATIENT: logged in immediately. DOCTOR: created as pending, admin must approve (no token returned). */
    public AuthResponse register(RegisterRequest r) {
        if (users.existsByEmail(r.email())) throw new IllegalArgumentException("Email already registered");
        String role = r.role() == null || r.role().isBlank() ? "PATIENT" : r.role().trim().toUpperCase();
        if (!role.equals("PATIENT") && !role.equals("DOCTOR"))
            throw new IllegalArgumentException("Role must be PATIENT or DOCTOR");
        if (role.equals("DOCTOR") && (r.specialization() == null || r.specialization().isBlank()))
            throw new IllegalArgumentException("Specialization is required for doctors");

        User u = new User();
        u.setName(r.name());
        u.setEmail(r.email());
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.valueOf(role));
        users.save(u);

        if (u.getRole() == Role.DOCTOR) {
            Doctor d = new Doctor();
            d.setUser(u);
            d.setSpecialization(r.specialization().trim());
            d.setExperienceYears(r.experienceYears() == null ? 0 : r.experienceYears());
            d.setFee(r.fee() == null ? 0 : r.fee());
            d.setApproved(false);
            doctors.save(d);
            return new AuthResponse(null, "DOCTOR", u.getName());
        }

        Patient p = new Patient();
        p.setUser(u);
        patients.save(p);
        return new AuthResponse(jwt.generate(u.getEmail(), u.getRole().name()), u.getRole().name(), u.getName());
    }

    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmail(r.email()).orElseThrow(() -> new BadCredentialsException("bad"));
        if (!encoder.matches(r.password(), u.getPassword())) throw new BadCredentialsException("bad");
        if (u.getRole() == Role.DOCTOR) {
            Doctor d = doctors.findByUserEmail(u.getEmail()).orElse(null);
            if (d != null && !Boolean.TRUE.equals(d.getApproved()))
                throw new AccountPendingException("Your doctor account is waiting for admin approval");
        }
        return new AuthResponse(jwt.generate(u.getEmail(), u.getRole().name()), u.getRole().name(), u.getName());
    }
}
