package com.appointment.controller;

import com.appointment.dto.Dtos.*;
import com.appointment.service.AppointmentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;
    public AppointmentController(AppointmentService service) { this.service = service; }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody BookingRequest r, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.book(r.slotId(), auth.getName()));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<Void> cancel(@PathVariable Long id, Authentication auth) {
        service.cancel(id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/reschedule")
    @PreAuthorize("hasRole('PATIENT')")
    public AppointmentResponse reschedule(@PathVariable Long id, @Valid @RequestBody BookingRequest r, Authentication auth) {
        return service.reschedule(id, r.slotId(), auth.getName());
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<Void> complete(@PathVariable Long id, Authentication auth) {
        service.complete(id, auth.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR')")
    public List<AppointmentResponse> mine(Authentication auth) { return service.mine(auth.getName()); }
}
