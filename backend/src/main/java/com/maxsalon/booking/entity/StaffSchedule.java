package com.maxsalon.booking.entity;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "staff_schedules", uniqueConstraints = @UniqueConstraint(columnNames = {"staff_id", "day_of_week"}))
public class StaffSchedule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "staff_id") private StaffMember staff;
    @Column(name = "day_of_week", nullable = false) private int dayOfWeek;
    @Column(nullable = false) private LocalTime startTime;
    @Column(nullable = false) private LocalTime endTime;
    @Column(nullable = false) private boolean working = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public StaffMember getStaff() { return staff; }
    public void setStaff(StaffMember staff) { this.staff = staff; }
    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public boolean isWorking() { return working; }
    public void setWorking(boolean working) { this.working = working; }
}
