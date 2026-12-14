package com.appointment.service;

import com.appointment.dto.Dtos.*;
import com.appointment.entity.*;
import com.appointment.exception.ResourceNotFoundException;
import com.appointment.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SlotService {
    private final SlotRepository slots;
    private final DoctorRepository doctors;

    public SlotService(SlotRepository slots, DoctorRepository doctors) {
        this.slots = slots; this.doctors = doctors;
    }

    private Doctor doctorOf(String email) {
        return doctors.findByUserEmail(email).orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }

    public SlotResponse create(String email, SlotRequest r) {
        Doctor d = doctorOf(email);
        if (!r.start().isBefore(r.end())) throw new IllegalArgumentException("Start time must be before end time");
        if (LocalDateTime.of(r.date(), r.start()).isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Cannot create a slot in the past");
        if (slots.existsByDoctorIdAndSlotDateAndStartTime(d.getId(), r.date(), r.start()))
            throw new IllegalArgumentException("A slot already exists at this time");
        Slot s = new Slot();
        s.setDoctor(d);
        s.setSlotDate(r.date());
        s.setStartTime(r.start());
        s.setEndTime(r.end());
        return toDto(slots.save(s));
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> mine(String email) {
        return slots.findByDoctorIdOrderBySlotDateAscStartTimeAsc(doctorOf(email).getId()).stream().map(this::toDto).toList();
    }

    public void delete(Long id, String email) {
        Slot s = slots.findById(id).orElseThrow(() -> new ResourceNotFoundException("Slot not found"));
        if (!s.getDoctor().getUser().getEmail().equals(email)) throw new AccessDeniedException("Not your slot");
        if (s.isBooked()) throw new IllegalArgumentException("A booked slot cannot be deleted");
        slots.delete(s);
    }

    private SlotResponse toDto(Slot s) {
        return new SlotResponse(s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime(), s.isBooked());
    }
}
