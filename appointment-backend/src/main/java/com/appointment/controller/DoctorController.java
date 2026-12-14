package com.appointment.controller;

import com.appointment.dto.Dtos.*;
import com.appointment.service.DoctorService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {
    private final DoctorService doctors;
    public DoctorController(DoctorService doctors) { this.doctors = doctors; }

    @GetMapping
    public List<DoctorResponse> search(@RequestParam(required = false) String specialization) {
        return doctors.search(specialization);
    }

    @GetMapping("/{id}/slots")
    public List<SlotResponse> slots(@PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return doctors.freeSlots(id, date);
    }
}
