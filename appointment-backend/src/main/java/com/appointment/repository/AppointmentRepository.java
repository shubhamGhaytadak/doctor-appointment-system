package com.appointment.repository;

import com.appointment.entity.Appointment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("select a from Appointment a where a.patient.email = :email order by a.slot.slotDate desc, a.slot.startTime desc")
    List<Appointment> findForPatient(@Param("email") String email);

    @Query("select a from Appointment a where a.slot.doctor.user.email = :email order by a.slot.slotDate desc, a.slot.startTime desc")
    List<Appointment> findForDoctor(@Param("email") String email);

    @Query("select d.user.name, count(a) from Appointment a join a.slot s join s.doctor d group by d.user.name")
    List<Object[]> countPerDoctor();
}
