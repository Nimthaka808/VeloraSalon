package com.velora.booking.repository;

import com.velora.booking.entity.StaffSchedule;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StaffScheduleRepository extends JpaRepository<StaffSchedule, Long> {

    Optional<StaffSchedule> findByStaff_IdAndDayOfWeek(Long staffId, int dayOfWeek);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StaffSchedule s where s.staff.id = :staffId and s.dayOfWeek = :dayOfWeek")
    Optional<StaffSchedule> findByStaffIdAndDayOfWeekForUpdate(
            @Param("staffId") Long staffId,
            @Param("dayOfWeek") int dayOfWeek
    );
}
