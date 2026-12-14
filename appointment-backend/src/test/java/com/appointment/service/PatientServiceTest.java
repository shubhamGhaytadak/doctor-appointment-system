package com.appointment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.appointment.dto.Dtos.PatientProfileResponse;
import com.appointment.entity.*;
import com.appointment.repository.AppointmentRepository;
import com.appointment.repository.PatientRepository;
import com.appointment.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock PatientRepository patients;
    @Mock UserRepository users;
    @Mock AppointmentRepository appointments;
    @InjectMocks PatientService service;

    User patientUser;
    Appointment appointment;

    @BeforeEach
    void setUp() {
        patientUser = new User();
        patientUser.setName("Pat"); patientUser.setEmail("pat@x.com");
        User docUser = new User();
        docUser.setEmail("doc@x.com");
        Doctor doctor = new Doctor();
        doctor.setUser(docUser);
        Slot slot = new Slot();
        slot.setDoctor(doctor);
        appointment = new Appointment();
        appointment.setPatient(patientUser);
        appointment.setSlot(slot);
        appointment.setStatus(AppointmentStatus.BOOKED);
    }

    @Test
    void doctor_canViewPatientOfOwnAppointment() {
        Patient p = new Patient();
        p.setUser(patientUser); p.setAllergies("Penicillin");
        when(appointments.findById(1L)).thenReturn(Optional.of(appointment));
        when(patients.findByUserEmail("pat@x.com")).thenReturn(Optional.of(p));

        PatientProfileResponse r = service.viewForDoctor("doc@x.com", 1L);

        assertThat(r.name()).isEqualTo("Pat");
        assertThat(r.allergies()).isEqualTo("Penicillin");
    }

    @Test
    void doctor_cannotViewPatientOfAnotherDoctorsAppointment() {
        when(appointments.findById(1L)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.viewForDoctor("other@x.com", 1L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void doctor_cannotViewPatientOfCancelledAppointment() {
        appointment.setStatus(AppointmentStatus.CANCELLED);
        when(appointments.findById(1L)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.viewForDoctor("doc@x.com", 1L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getMine_createsEmptyProfileWhenMissing() {
        when(patients.findByUserEmail("pat@x.com")).thenReturn(Optional.empty());
        when(users.findByEmail("pat@x.com")).thenReturn(Optional.of(patientUser));
        when(patients.save(any(Patient.class))).thenAnswer(i -> i.getArgument(0));

        PatientProfileResponse r = service.getMine("pat@x.com");

        assertThat(r.email()).isEqualTo("pat@x.com");
        verify(patients).save(any(Patient.class));
    }
}
