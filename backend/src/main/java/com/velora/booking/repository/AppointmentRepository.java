package com.velora.booking.repository;

import com.velora.booking.entity.Appointment;
import com.velora.booking.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
            Long staffId,
            LocalDate date,
            Collection<AppointmentStatus> statuses
    );

    Optional<Appointment> findByReferenceCodeIgnoreCaseAndEmailIgnoreCase(String referenceCode, String email);

    List<Appointment> findAllByOrderByAppointmentDateAscStartTimeAsc();

    boolean existsByReferenceCodeIgnoreCase(String referenceCode);
}
