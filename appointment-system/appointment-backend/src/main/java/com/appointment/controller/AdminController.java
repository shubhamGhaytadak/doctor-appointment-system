package com.appointment.controller;

import com.appointment.dto.Dtos.*;
import com.appointment.service.AppointmentService;
import com.appointment.service.DoctorService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final DoctorService doctors;
    private final AppointmentService appointments;

    public AdminController(DoctorService doctors, AppointmentService appointments) {
        this.doctors = doctors; this.appointments = appointments;
    }

    @PostMapping("/doctors")
    public ResponseEntity<DoctorResponse> addDoctor(@Valid @RequestBody DoctorRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctors.create(r));
    }

    @GetMapping("/doctors/pending")
    public List<DoctorResponse> pending() { return doctors.pending(); }

    @PutMapping("/doctors/{id}/approve")
    public ResponseEntity<Void> approve(@PathVariable Long id) {
        doctors.approve(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/doctors/{id}/reject")
    public ResponseEntity<Void> reject(@PathVariable Long id) {
        doctors.reject(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reports")
    public List<ReportRow> reports() { return appointments.report(); }
}
