package com.appointment.service;

import com.appointment.dto.Dtos.*;
import com.appointment.entity.*;
import com.appointment.exception.*;
import com.appointment.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final SlotRepository slots;
    private final UserRepository users;

    public AppointmentService(AppointmentRepository appointments, SlotRepository slots, UserRepository users) {
        this.appointments = appointments; this.slots = slots; this.users = users;
    }

    /** Booking. @Version on Slot makes the second of two racing requests fail (409). */
    public AppointmentResponse book(Long slotId, String patientEmail) {
        User patient = users.findByEmail(patientEmail).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Slot slot = slots.findById(slotId).orElseThrow(() -> new ResourceNotFoundException("Slot not found"));
        if (slot.isBooked()) throw new SlotAlreadyBookedException("Slot is already booked");
        if (LocalDateTime.of(slot.getSlotDate(), slot.getStartTime()).isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Slot is in the past");
        slot.setBooked(true);
        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setSlot(slot);
        a.setStatus(AppointmentStatus.BOOKED);
        a.setCreatedAt(LocalDateTime.now());
        return toDto(appointments.save(a));
    }

    /** Move a booked appointment to another free slot of the same doctor. */
    public AppointmentResponse reschedule(Long id, Long newSlotId, String email) {
        Appointment a = find(id);
        if (!a.getPatient().getEmail().equals(email)) throw new AccessDeniedException("Not your appointment");
        if (a.getStatus() != AppointmentStatus.BOOKED) throw new IllegalArgumentException("Only booked appointments can be rescheduled");
        Slot target = slots.findById(newSlotId).orElseThrow(() -> new ResourceNotFoundException("Slot not found"));
        Slot old = a.getSlot();
        if (target.getId().equals(old.getId())) throw new IllegalArgumentException("Please choose a different time");
        if (!target.getDoctor().getId().equals(old.getDoctor().getId()))
            throw new IllegalArgumentException("You can only reschedule with the same doctor");
        if (target.isBooked()) throw new SlotAlreadyBookedException("Slot is already booked");
        if (LocalDateTime.of(target.getSlotDate(), target.getStartTime()).isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Slot is in the past");
        target.setBooked(true);
        old.setBooked(false);
        a.setSlot(target);
        return toDto(a);
    }

    public void cancel(Long id, String email) {
        Appointment a = find(id);
        if (!a.getPatient().getEmail().equals(email)) throw new AccessDeniedException("Not your appointment");
        if (a.getStatus() != AppointmentStatus.BOOKED) throw new IllegalArgumentException("Only booked appointments can be cancelled");
        a.setStatus(AppointmentStatus.CANCELLED);
        a.getSlot().setBooked(false);   // slot becomes free again
    }

    public void complete(Long id, String doctorEmail) {
        Appointment a = find(id);
        if (!a.getSlot().getDoctor().getUser().getEmail().equals(doctorEmail)) throw new AccessDeniedException("Not your appointment");
        if (a.getStatus() != AppointmentStatus.BOOKED) throw new IllegalArgumentException("Only booked appointments can be completed");
        a.setStatus(AppointmentStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> mine(String email) {
        User u = users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        List<Appointment> list = u.getRole() == Role.DOCTOR ? appointments.findForDoctor(email) : appointments.findForPatient(email);
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<ReportRow> report() {
        return appointments.countPerDoctor().stream()
                .map(r -> new ReportRow((String) r[0], ((Number) r[1]).longValue())).toList();
    }

    private Appointment find(Long id) {
        return appointments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }

    private AppointmentResponse toDto(Appointment a) {
        Slot s = a.getSlot();
        return new AppointmentResponse(a.getId(), s.getDoctor().getUser().getName(), a.getPatient().getName(),
                s.getSlotDate(), s.getStartTime(), a.getStatus().name(), s.getDoctor().getId());
    }
}
