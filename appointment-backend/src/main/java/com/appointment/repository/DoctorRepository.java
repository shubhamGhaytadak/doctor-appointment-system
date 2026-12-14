package com.appointment.repository;

import com.appointment.entity.Doctor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByUserEmail(String email);
    List<Doctor> findByApprovedTrue();
    List<Doctor> findByApprovedFalse();
    List<Doctor> findByApprovedTrueAndSpecializationContainingIgnoreCase(String specialization);
    List<Doctor> findBySpecializationContainingIgnoreCase(String specialization);
}
