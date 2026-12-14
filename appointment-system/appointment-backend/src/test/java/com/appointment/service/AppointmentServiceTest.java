package com.appointment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.appointment.dto.Dtos.AppointmentResponse;
import com.appointment.entity.*;
import com.appointment.exception.ResourceNotFoundException;
import com.appointment.exception.SlotAlreadyBookedException;
import com.appointment.repository.AppointmentRepository;
import com.appointment.repository.SlotRepository;
import com.appointment.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock AppointmentRepository appointments;
    @Mock SlotRepository slots;
    @Mock UserRepository users;
    @InjectMocks AppointmentService service;

    User patient, docUser;
    Doctor doctor;
    LocalDateTime tomorrow;

    @BeforeEach
    void setUp() {
        patient = user(1L, "Pat", "pat@x.com", Role.PATIENT);
        docUser = user(2L, "Doc", "doc@x.com", Role.DOCTOR);
        doctor = new Doctor();
        doctor.setId(10L);
        doctor.setUser(docUser);
        tomorrow = LocalDateTime.now().plusDays(1);
    }

    // ---------- helpers ----------
    private User user(Long id, String name, String email, Role role) {
        User u = new User();
        u.setId(id); u.setName(name); u.setEmail(email); u.setRole(role);
        return u;
    }

    private Slot slot(Long id, Doctor d, boolean booked, LocalDateTime at) {
        Slot s = new Slot();
        s.setId(id); s.setDoctor(d); s.setBooked(booked);
        s.setSlotDate(at.toLocalDate());
        s.setStartTime(at.toLocalTime());
        s.setEndTime(at.toLocalTime().plusMinutes(30));
        return s;
    }

    private Appointment appointment(Long id, Slot s, AppointmentStatus status) {
        Appointment a = new Appointment();
        a.setId(id); a.setPatient(patient); a.setSlot(s); a.setStatus(status);
        return a;
    }

    // ---------- book ----------
    @Test
    void book_freeSlot_marksSlotBookedAndReturnsBooking() {
        Slot s = slot(100L, doctor, false, tomorrow);
        when(users.findByEmail("pat@x.com")).thenReturn(Optional.of(patient));
        when(slots.findById(100L)).thenReturn(Optional.of(s));
        when(appointments.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        AppointmentResponse r = service.book(100L, "pat@x.com");

        assertThat(s.isBooked()).isTrue();
        assertThat(r.status()).isEqualTo("BOOKED");
        assertThat(r.doctorName()).isEqualTo("Doc");
        assertThat(r.doctorId()).isEqualTo(10L);
    }

    @Test
    void book_alreadyBookedSlot_throwsConflictAndSavesNothing() {
        Slot s = slot(100L, doctor, true, tomorrow);
        when(users.findByEmail("pat@x.com")).thenReturn(Optional.of(patient));
        when(slots.findById(100L)).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service.book(100L, "pat@x.com")).isInstanceOf(SlotAlreadyBookedException.class);
        verify(appointments, never()).save(any());
    }

    @Test
    void book_slotInThePast_isRejected() {
        Slot s = slot(100L, doctor, false, LocalDateTime.now().minusDays(1));
        when(users.findByEmail("pat@x.com")).thenReturn(Optional.of(patient));
        when(slots.findById(100L)).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service.book(100L, "pat@x.com"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("past");
        assertThat(s.isBooked()).isFalse();
    }

    @Test
    void book_unknownSlot_throwsNotFound() {
        when(users.findByEmail("pat@x.com")).thenReturn(Optional.of(patient));
        when(slots.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(999L, "pat@x.com")).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- cancel ----------
    @Test
    void cancel_ownBookedAppointment_freesTheSlot() {
        Slot s = slot(100L, doctor, true, tomorrow);
        Appointment a = appointment(5L, s, AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));

        service.cancel(5L, "pat@x.com");

        assertThat(a.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(s.isBooked()).isFalse();
    }

    @Test
    void cancel_someoneElsesAppointment_isDenied() {
        Appointment a = appointment(5L, slot(100L, doctor, true, tomorrow), AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> service.cancel(5L, "other@x.com")).isInstanceOf(AccessDeniedException.class);
        assertThat(a.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void cancel_completedAppointment_isRejected() {
        Appointment a = appointment(5L, slot(100L, doctor, true, tomorrow), AppointmentStatus.COMPLETED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> service.cancel(5L, "pat@x.com")).isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- reschedule ----------
    @Test
    void reschedule_toFreeSlotOfSameDoctor_swapsSlots() {
        Slot oldSlot = slot(100L, doctor, true, tomorrow);
        Slot newSlot = slot(101L, doctor, false, tomorrow.plusHours(2));
        Appointment a = appointment(5L, oldSlot, AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));
        when(slots.findById(101L)).thenReturn(Optional.of(newSlot));

        service.reschedule(5L, 101L, "pat@x.com");

        assertThat(a.getSlot()).isSameAs(newSlot);
        assertThat(newSlot.isBooked()).isTrue();
        assertThat(oldSlot.isBooked()).isFalse();
    }

    @Test
    void reschedule_toDifferentDoctor_isRejected() {
        Doctor other = new Doctor();
        other.setId(11L);
        other.setUser(docUser);
        Slot oldSlot = slot(100L, doctor, true, tomorrow);
        Slot newSlot = slot(101L, other, false, tomorrow.plusHours(2));
        Appointment a = appointment(5L, oldSlot, AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));
        when(slots.findById(101L)).thenReturn(Optional.of(newSlot));

        assertThatThrownBy(() -> service.reschedule(5L, 101L, "pat@x.com"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("same doctor");
        assertThat(oldSlot.isBooked()).isTrue();
    }

    @Test
    void reschedule_toTakenSlot_throwsConflict() {
        Slot oldSlot = slot(100L, doctor, true, tomorrow);
        Slot taken = slot(101L, doctor, true, tomorrow.plusHours(2));
        Appointment a = appointment(5L, oldSlot, AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));
        when(slots.findById(101L)).thenReturn(Optional.of(taken));

        assertThatThrownBy(() -> service.reschedule(5L, 101L, "pat@x.com")).isInstanceOf(SlotAlreadyBookedException.class);
    }

    // ---------- complete ----------
    @Test
    void complete_byTheAppointmentsDoctor_works() {
        Appointment a = appointment(5L, slot(100L, doctor, true, tomorrow), AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));

        service.complete(5L, "doc@x.com");

        assertThat(a.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
    }

    @Test
    void complete_byAnotherDoctor_isDenied() {
        Appointment a = appointment(5L, slot(100L, doctor, true, tomorrow), AppointmentStatus.BOOKED);
        when(appointments.findById(5L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> service.complete(5L, "someone@x.com")).isInstanceOf(AccessDeniedException.class);
    }
}
