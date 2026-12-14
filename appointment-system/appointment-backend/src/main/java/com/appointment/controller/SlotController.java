package com.appointment.controller;

import com.appointment.dto.Dtos.*;
import com.appointment.service.SlotService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/slots")
@PreAuthorize("hasRole('DOCTOR')")
public class SlotController {
    private final SlotService slots;
    public SlotController(SlotService slots) { this.slots = slots; }

    @PostMapping
    public ResponseEntity<SlotResponse> create(@Valid @RequestBody SlotRequest r, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(slots.create(auth.getName(), r));
    }

    @GetMapping("/me")
    public List<SlotResponse> mine(Authentication auth) { return slots.mine(auth.getName()); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
        slots.delete(id, auth.getName());
        return ResponseEntity.noContent().build();
    }
}
