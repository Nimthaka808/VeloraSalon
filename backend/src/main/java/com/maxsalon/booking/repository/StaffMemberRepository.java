package com.maxsalon.booking.repository;
import com.maxsalon.booking.entity.StaffMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StaffMemberRepository extends JpaRepository<StaffMember, Long> { List<StaffMember> findByActiveTrueOrderByNameAsc(); }
