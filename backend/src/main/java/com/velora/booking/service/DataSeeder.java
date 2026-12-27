package com.velora.booking.service;

import com.velora.booking.entity.AdminUser;
import com.velora.booking.entity.ServiceItem;
import com.velora.booking.entity.StaffMember;
import com.velora.booking.entity.StaffSchedule;
import com.velora.booking.repository.AdminUserRepository;
import com.velora.booking.repository.ServiceItemRepository;
import com.velora.booking.repository.StaffMemberRepository;
import com.velora.booking.repository.StaffScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ServiceItemRepository services;
    private final StaffMemberRepository staffMembers;
    private final StaffScheduleRepository schedules;
    private final AdminUserRepository users;
    private final PasswordService passwords;

    @Value("${app.admin.name}")
    private String adminName;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    public DataSeeder(
            ServiceItemRepository services,
            StaffMemberRepository staffMembers,
            StaffScheduleRepository schedules,
            AdminUserRepository users,
            PasswordService passwords
    ) {
        this.services = services;
        this.staffMembers = staffMembers;
        this.schedules = schedules;
        this.users = users;
        this.passwords = passwords;
    }

    @Override
    public void run(String... args) {
        seedServices();
        seedStaff();
        seedAdmin();
    }

    private void seedServices() {
        if (services.count() > 0) {
            return;
        }
        addService("Haircut", "Demo haircut appointment with an estimated 45-minute duration.", 45);
        addService("Shampoo & Conditioning", "Demo hair wash and conditioning treatment.", 30);
        addService("Hair Threading", "Demo hair threading service.", 30);
        addService("Massage", "Demo relaxing massage appointment.", 60);
    }

    private void seedStaff() {
        if (staffMembers.count() > 0) {
            return;
        }
        createDemoStaff("Stylist 1", "Hair professional");
        createDemoStaff("Stylist 2", "Hair professional");
    }

    private void seedAdmin() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("Velora Salon admin account not seeded. Set VELORA_ADMIN_EMAIL and VELORA_ADMIN_PASSWORD before first run.");
            return;
        }
        if (users.findByEmailIgnoreCase(adminEmail).isPresent()) {
            return;
        }

        String salt = passwords.newSalt();
        AdminUser user = new AdminUser();
        user.setName(adminName);
        user.setEmail(adminEmail.trim().toLowerCase());
        user.setSalt(salt);
        user.setPasswordHash(passwords.hash(adminPassword, salt));
        users.save(user);
        log.info("Created Velora Salon admin account for {}", adminEmail.trim().toLowerCase());
    }

    private void addService(String name, String description, int duration) {
        ServiceItem service = new ServiceItem();
        service.setName(name);
        service.setDescription(description);
        service.setDurationMinutes(duration);
        service.setPrice(null);
        service.setActive(true);
        services.save(service);
    }

    private void createDemoStaff(String name, String title) {
        StaffMember member = new StaffMember();
        member.setName(name);
        member.setTitle(title);
        member.setActive(true);
        member = staffMembers.save(member);
        createDefaultSchedules(member);
    }

    public void createDefaultSchedules(StaffMember member) {
        for (int day = 1; day <= 7; day++) {
            StaffSchedule schedule = new StaffSchedule();
            schedule.setStaff(member);
            schedule.setDayOfWeek(day);
            schedule.setStartTime(LocalTime.of(9, 0));
            schedule.setEndTime(LocalTime.of(18, 0));
            schedule.setWorking(true);
            schedules.save(schedule);
        }
    }
}
