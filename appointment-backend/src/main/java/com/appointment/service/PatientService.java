package com.appointment.service;

import com.appointment.dto.Dtos.*;
import com.appointment.entity.*;
import com.appointment.exception.ResourceNotFoundException;
import com.appointment.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PatientService {
    private final PatientRepository patients;
    private final UserRepository users;
    private final AppointmentRepository appointments;

    public PatientService(PatientRepository patients, UserRepository users, AppointmentRepository appointments) {
        this.patients = patients; this.users = users; this.appointments = appointments;
    }

    public PatientProfileResponse getMine(String email) { return toDto(findOrCreate(email)); }

    public PatientProfileResponse updateMine(String email, PatientProfileRequest r) {
        Patient p = findOrCreate(email);
        p.setAge(r.age());
        p.setGender(r.gender());
        p.setPhone(r.phone());
        p.setBloodGroup(r.bloodGroup());
        p.setAllergies(r.allergies());
        p.setMedicalHistory(r.medicalHistory());
        return toDto(p);
    }

    /** A doctor may see a patient's profile only through an appointment booked with that doctor. */
    public PatientProfileResponse viewForDoctor(String doctorEmail, Long appointmentId) {
        Appointment a = appointments.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!a.getSlot().getDoctor().getUser().getEmail().equals(doctorEmail))
            throw new AccessDeniedException("Not your patient");
        if (a.getStatus() == AppointmentStatus.CANCELLED)
            throw new IllegalArgumentException("This appointment was cancelled");
        return toDto(findOrCreate(a.getPatient().getEmail()));
    }

    private Patient findOrCreate(String email) {
        return patients.findByUserEmail(email).orElseGet(() -> {
            User u = users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Patient p = new Patient();
            p.setUser(u);
            return patients.save(p);
        });
    }

    private PatientProfileResponse toDto(Patient p) {
        return new PatientProfileResponse(p.getUser().getName(), p.getUser().getEmail(), p.getAge(), p.getGender(),
                p.getPhone(), p.getBloodGroup(), p.getAllergies(), p.getMedicalHistory());
    }
}
