package com.appointment.service;

import com.appointment.dto.Dtos.*;
import com.appointment.entity.*;
import com.appointment.exception.ResourceNotFoundException;
import com.appointment.repository.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DoctorService {
    private final DoctorRepository doctors;
    private final SlotRepository slots;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DoctorService(DoctorRepository doctors, SlotRepository slots, UserRepository users, PasswordEncoder encoder) {
        this.doctors = doctors; this.slots = slots; this.users = users; this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> search(String specialization) {
        List<Doctor> list = (specialization == null || specialization.isBlank())
                ? doctors.findByApprovedTrue() : doctors.findByApprovedTrueAndSpecializationContainingIgnoreCase(specialization.trim());
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> freeSlots(Long doctorId, LocalDate date) {
        if (!doctors.existsById(doctorId)) throw new ResourceNotFoundException("Doctor not found");
        LocalTime now = LocalTime.now();
        return slots.findByDoctorIdAndSlotDateAndBookedFalseOrderByStartTime(doctorId, date).stream()
                .filter(s -> !date.equals(LocalDate.now()) || s.getStartTime().isAfter(now))
                .map(s -> new SlotResponse(s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime(), s.isBooked()))
                .toList();
    }

    /** Admin creates a doctor account + profile. */
    public DoctorResponse create(DoctorRequest r) {
        if (users.existsByEmail(r.email())) throw new IllegalArgumentException("Email already registered");
        User u = new User();
        u.setName(r.name());
        u.setEmail(r.email());
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.DOCTOR);
        users.save(u);
        Doctor d = new Doctor();
        d.setUser(u);
        d.setSpecialization(r.specialization());
        d.setExperienceYears(r.experienceYears());
        d.setFee(r.fee());
        d.setApproved(true);
        return toDto(doctors.save(d));
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> pending() {
        return doctors.findByApprovedFalse().stream().map(this::toDto).toList();
    }

    public void approve(Long id) {
        Doctor d = doctors.findById(id).orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        d.setApproved(true);
    }

    public void reject(Long id) {
        Doctor d = doctors.findById(id).orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (Boolean.TRUE.equals(d.getApproved())) throw new IllegalArgumentException("Doctor is already approved");
        User u = d.getUser();
        doctors.delete(d);
        users.delete(u);
    }

    private DoctorResponse toDto(Doctor d) {
        return new DoctorResponse(d.getId(), d.getUser().getName(), d.getSpecialization(), d.getExperienceYears(), d.getFee());
    }
}
