package com.maxsalon.booking.service;

import com.maxsalon.booking.entity.*;
import com.maxsalon.booking.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalTime;

@Component
public class DataSeeder implements CommandLineRunner {
    private final ServiceItemRepository services; private final StaffMemberRepository staff; private final StaffScheduleRepository schedules; private final AdminUserRepository users; private final PasswordService passwords;
    @Value("${app.admin.name}") private String adminName; @Value("${app.admin.email}") private String adminEmail; @Value("${app.admin.password}") private String adminPassword;

    public DataSeeder(ServiceItemRepository services, StaffMemberRepository staff, StaffScheduleRepository schedules, AdminUserRepository users, PasswordService passwords) {
        this.services=services; this.staff=staff; this.schedules=schedules; this.users=users; this.passwords=passwords;
    }

    @Override public void run(String... args) {
        if (services.count() == 0) {
            addService("Haircut", "Haircut appointment. Exact styles and pricing should be confirmed with the salon.", 45);
            addService("Shampoo & Conditioning", "Hair wash and conditioning service listed in the salon's public review information.", 30);
            addService("Hair Threading", "Threading service listed in the salon's public review information.", 30);
            addService("Massage", "Massage service listed in the salon's public review information.", 60);
        }
        if (staff.count() == 0) {
            createDemoStaff("Stylist 1", "Hair professional"); createDemoStaff("Stylist 2", "Hair professional");
        }
        if (!adminEmail.isBlank() && !adminPassword.isBlank() && users.findByEmailIgnoreCase(adminEmail).isEmpty()) {
            String salt = passwords.newSalt(); AdminUser user = new AdminUser(); user.setName(adminName); user.setEmail(adminEmail.trim().toLowerCase()); user.setSalt(salt); user.setPasswordHash(passwords.hash(adminPassword, salt)); users.save(user);
            System.out.println("Created Max Salon admin account for " + adminEmail);
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) System.out.println("Max Salon admin account not seeded. Set MAXSALON_ADMIN_EMAIL and MAXSALON_ADMIN_PASSWORD before first run.");
    }
    private void addService(String name, String description, int duration) { ServiceItem s = new ServiceItem(); s.setName(name); s.setDescription(description); s.setDurationMinutes(duration); s.setPrice(null); s.setActive(true); services.save(s); }
    private void createDemoStaff(String name, String title) { StaffMember member = new StaffMember(); member.setName(name); member.setTitle(title); member.setActive(true); member = staff.save(member); createDefaultSchedules(member); }
    public void createDefaultSchedules(StaffMember member) { for (int day=1; day<=7; day++) { StaffSchedule schedule = new StaffSchedule(); schedule.setStaff(member); schedule.setDayOfWeek(day); schedule.setStartTime(LocalTime.of(9,0)); schedule.setEndTime(LocalTime.of(18,0)); schedule.setWorking(true); schedules.save(schedule); } }
}
