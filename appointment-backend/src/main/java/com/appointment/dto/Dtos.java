package com.appointment.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

public class Dtos {
    public record RegisterRequest(@NotBlank String name, @NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, message = "Password must be at least 8 characters") String password,
                                  String role, @Size(max = 100) String specialization,
                                  @Min(0) Integer experienceYears, @Min(0) Double fee) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, String role, String name) {}

    public record DoctorRequest(@NotBlank String name, @NotBlank @Email String email,
                                @NotBlank @Size(min = 8) String password,
                                @NotBlank String specialization, @Min(0) int experienceYears, @Min(0) double fee) {}
    public record DoctorResponse(Long id, String name, String specialization, int experienceYears, double fee) {}

    public record SlotRequest(@NotNull LocalDate date, @NotNull LocalTime start, @NotNull LocalTime end) {}
    public record SlotResponse(Long id, LocalDate date, LocalTime start, LocalTime end, boolean booked) {}

    public record BookingRequest(@NotNull Long slotId) {}
    public record AppointmentResponse(Long id, String doctorName, String patientName,
                                      LocalDate date, LocalTime start, String status, Long doctorId) {}
    public record ReportRow(String doctorName, long appointments) {}

    public record PatientProfileRequest(@Min(0) @Max(120) Integer age, @Size(max = 20) String gender,
                                        @Size(max = 20) String phone, @Size(max = 10) String bloodGroup,
                                        @Size(max = 1000) String allergies, @Size(max = 2000) String medicalHistory) {}
    public record PatientProfileResponse(String name, String email, Integer age, String gender, String phone,
                                         String bloodGroup, String allergies, String medicalHistory) {}
}
