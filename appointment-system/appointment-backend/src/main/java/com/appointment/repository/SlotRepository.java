package com.appointment.repository;

import com.appointment.entity.Slot;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlotRepository extends JpaRepository<Slot, Long> {
    List<Slot> findByDoctorIdAndSlotDateAndBookedFalseOrderByStartTime(Long doctorId, LocalDate date);
    List<Slot> findByDoctorIdOrderBySlotDateAscStartTimeAsc(Long doctorId);
    boolean existsByDoctorIdAndSlotDateAndStartTime(Long doctorId, LocalDate date, LocalTime start);
}
