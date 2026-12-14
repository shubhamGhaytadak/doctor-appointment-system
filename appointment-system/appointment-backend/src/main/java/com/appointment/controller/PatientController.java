package com.appointment.controller;

import com.appointment.dto.Dtos.*;
import com.appointment.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientService service;
    public PatientController(PatientService service) { this.service = service; }

    @GetMapping("/me")
    @PreAuthorize("hasRole('PATIENT')")
    public PatientProfileResponse mine(Authentication auth) { return service.getMine(auth.getName()); }

    @PutMapping("/me")
    @PreAuthorize("hasRole('PATIENT')")
    public PatientProfileResponse update(@Valid @RequestBody PatientProfileRequest r, Authentication auth) {
        return service.updateMine(auth.getName(), r);
    }

    @GetMapping("/by-appointment/{appointmentId}")
    @PreAuthorize("hasRole('DOCTOR')")
    public PatientProfileResponse forDoctor(@PathVariable Long appointmentId, Authentication auth) {
        return service.viewForDoctor(auth.getName(), appointmentId);
    }
}
