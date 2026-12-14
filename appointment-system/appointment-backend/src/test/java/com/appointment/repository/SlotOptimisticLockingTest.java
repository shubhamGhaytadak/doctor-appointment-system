package com.appointment.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.appointment.entity.Doctor;
import com.appointment.entity.Role;
import com.appointment.entity.Slot;
import com.appointment.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceException;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proves the double-booking protection: two transactions load the same slot,
 * both try to book it, and only the first commit may succeed (@Version).
 * Runs on an in-memory H2 database, so no PostgreSQL is needed.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SlotOptimisticLockingTest {

    @Autowired EntityManagerFactory emf;

    @Test
    void twoConcurrentBookings_onlyFirstSucceeds() {
        Long slotId = createSlot();

        EntityManager em1 = emf.createEntityManager();
        EntityManager em2 = emf.createEntityManager();
        try {
            em1.getTransaction().begin();
            em2.getTransaction().begin();

            Slot seenByFirst = em1.find(Slot.class, slotId);
            Slot seenBySecond = em2.find(Slot.class, slotId);
            seenByFirst.setBooked(true);
            seenBySecond.setBooked(true);

            em1.getTransaction().commit();                                   // first patient wins
            assertThatThrownBy(() -> em2.getTransaction().commit())          // second patient loses
                    .isInstanceOf(PersistenceException.class);
        } finally {
            if (em2.getTransaction().isActive()) em2.getTransaction().rollback();
            em1.close();
            em2.close();
        }

        EntityManager check = emf.createEntityManager();
        try {
            assertThat(check.find(Slot.class, slotId).isBooked()).isTrue();
        } finally {
            check.close();
        }
    }

    private Long createSlot() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            User u = new User();
            u.setName("Doc"); u.setEmail("lock-doc@x.com"); u.setPassword("hash"); u.setRole(Role.DOCTOR);
            em.persist(u);
            Doctor d = new Doctor();
            d.setUser(u); d.setSpecialization("Test");
            em.persist(d);
            Slot s = new Slot();
            s.setDoctor(d);
            s.setSlotDate(LocalDate.now().plusDays(1));
            s.setStartTime(LocalTime.of(10, 0));
            s.setEndTime(LocalTime.of(10, 30));
            em.persist(s);
            em.getTransaction().commit();
            return s.getId();
        } finally {
            em.close();
        }
    }
}
