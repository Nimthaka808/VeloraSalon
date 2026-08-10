package com.maxsalon.booking.repository;
import com.maxsalon.booking.entity.StaffSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface StaffScheduleRepository extends JpaRepository<StaffSchedule, Long> { Optional<StaffSchedule> findByStaff_IdAndDayOfWeek(Long staffId, int dayOfWeek); }
