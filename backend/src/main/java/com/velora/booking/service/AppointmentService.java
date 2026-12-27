package com.velora.booking.service;

import com.velora.booking.entity.Appointment;
import com.velora.booking.entity.AppointmentStatus;
import com.velora.booking.entity.ServiceItem;
import com.velora.booking.entity.StaffMember;
import com.velora.booking.entity.StaffSchedule;
import com.velora.booking.repository.AppointmentRepository;
import com.velora.booking.repository.ServiceItemRepository;
import com.velora.booking.repository.StaffMemberRepository;
import com.velora.booking.repository.StaffScheduleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class AppointmentService {

    private static final Set<AppointmentStatus> NON_BLOCKING_STATUSES =
            Set.of(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW);
    private static final Set<AppointmentStatus> CUSTOMER_CANCELLABLE_STATUSES =
            Set.of(AppointmentStatus.BOOKED, AppointmentStatus.CONFIRMED);
    private static final int SLOT_STEP_MINUTES = 30;
    private static final String REFERENCE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final ServiceItemRepository services;
    private final StaffMemberRepository staffMembers;
    private final StaffScheduleRepository schedules;
    private final AppointmentRepository appointments;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    public AppointmentService(
            ServiceItemRepository services,
            StaffMemberRepository staffMembers,
            StaffScheduleRepository schedules,
            AppointmentRepository appointments,
            EmailService emailService
    ) {
        this.services = services;
        this.staffMembers = staffMembers;
        this.schedules = schedules;
        this.appointments = appointments;
        this.emailService = emailService;
    }

    /**
     * Returns available booking slots for a service on a given date.
     * Slots are calculated from staff schedules, service duration, and existing appointments.
     */
    @Transactional(readOnly = true)
    public List<Slot> availability(Long serviceId, Long staffId, LocalDate date) {
        if (date == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date is required");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose today or a future date");
        }

        ServiceItem service = services.findById(serviceId)
                .filter(ServiceItem::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));

        List<StaffMember> candidates = resolveCandidates(staffId);
        Map<String, Slot> uniqueByStartTime = new TreeMap<>();

        for (StaffMember member : candidates) {
            for (Slot slot : availabilityFor(member, service.getDurationMinutes(), date)) {
                // When "any professional" is selected, expose one option per start time.
                uniqueByStartTime.putIfAbsent(slot.startTime().toString(), slot);
            }
        }

        return new ArrayList<>(uniqueByStartTime.values());
    }

    private List<StaffMember> resolveCandidates(Long staffId) {
        if (staffId != null) {
            StaffMember member = staffMembers.findById(staffId)
                    .filter(StaffMember::isActive)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));
            return List.of(member);
        }

        List<StaffMember> activeStaff = staffMembers.findByActiveTrueOrderByNameAsc();
        if (activeStaff.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No staff members are available for booking right now");
        }
        return activeStaff;
    }

    private List<Slot> availabilityFor(StaffMember member, int durationMinutes, LocalDate date) {
        int dayOfWeek = date.getDayOfWeek().getValue();
        StaffSchedule schedule = schedules.findByStaff_IdAndDayOfWeek(member.getId(), dayOfWeek).orElse(null);
        if (schedule == null || !schedule.isWorking()) {
            return List.of();
        }

        List<Appointment> existingAppointments =
                appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                        member.getId(),
                        date,
                        NON_BLOCKING_STATUSES
                );

        List<Slot> slots = new ArrayList<>();
        LocalTime cursor = schedule.getStartTime();
        LocalTime now = LocalTime.now();

        while (!cursor.plusMinutes(durationMinutes).isAfter(schedule.getEndTime())) {
            LocalTime start = cursor;
            LocalTime end = cursor.plusMinutes(durationMinutes);
            boolean overlapsExisting = existingAppointments.stream()
                    .anyMatch(existing -> overlaps(start, end, existing.getStartTime(), existing.getEndTime()));
            boolean isPastSlot = date.equals(LocalDate.now()) && !start.isAfter(now);

            if (!overlapsExisting && !isPastSlot) {
                slots.add(new Slot(member.getId(), member.getName(), start, end));
            }

            cursor = cursor.plusMinutes(SLOT_STEP_MINUTES);
        }

        return slots;
    }

    /**
     * Creates a booking after re-validating the requested slot.
     * The staff schedule row is locked for update to prevent double-booking under concurrent requests.
     */
    @Transactional
    public Appointment create(CreateRequest request) {
        validateCreateRequest(request);

        ServiceItem service = services.findById(request.serviceId())
                .filter(ServiceItem::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        StaffMember member = staffMembers.findById(request.staffId())
                .filter(StaffMember::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));

        LocalDate date = request.appointmentDate();
        LocalTime start = request.startTime();
        LocalTime end = start.plusMinutes(service.getDurationMinutes());

        if (date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment date cannot be in the past");
        }
        if (date.equals(LocalDate.now()) && !start.isAfter(LocalTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That time has already passed. Please choose another slot.");
        }

        // Lock the schedule row so concurrent booking requests for the same staff/day are serialized.
        StaffSchedule schedule = schedules.findByStaffIdAndDayOfWeekForUpdate(member.getId(), date.getDayOfWeek().getValue())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Staff member is not scheduled that day"));

        if (!schedule.isWorking()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Staff member is not working on the selected day");
        }
        if (start.isBefore(schedule.getStartTime()) || end.isAfter(schedule.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Selected time is outside working hours");
        }

        List<Appointment> existingAppointments =
                appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                        member.getId(),
                        date,
                        NON_BLOCKING_STATUSES
                );
        boolean conflict = existingAppointments.stream()
                .anyMatch(existing -> overlaps(start, end, existing.getStartTime(), existing.getEndTime()));
        if (conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That time was just booked. Please choose another slot.");
        }

        Appointment appointment = new Appointment();
        appointment.setReferenceCode(newReference());
        appointment.setCustomerName(request.customerName().trim());
        appointment.setEmail(normalizeEmail(request.email()));
        appointment.setService(service);
        appointment.setServiceName(service.getName());
        appointment.setServicePrice(service.getPrice());
        appointment.setDurationMinutes(service.getDurationMinutes());
        appointment.setStaff(member);
        appointment.setAppointmentDate(date);
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setNotes(blankToNull(request.notes()));

        Appointment saved = appointments.save(appointment);
        emailService.sendBookingConfirmation(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public Appointment lookup(String reference, String email) {
        if (reference == null || reference.isBlank() || email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reference and email address are required");
        }
        return appointments.findByReferenceCodeIgnoreCaseAndEmailIgnoreCase(reference.trim(), normalizeEmail(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found. Check the reference and email address."));
    }

    @Transactional(readOnly = true)
    public List<Appointment> all() {
        return appointments.findAllByOrderByAppointmentDateAscStartTimeAsc();
    }

    @Transactional
    public Appointment updateStatus(Long id, AppointmentStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status is required");
        }
        Appointment appointment = appointments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
        appointment.setStatus(status);
        return appointments.save(appointment);
    }

    /**
     * Allows a customer to cancel their own booking using the reference code and email address.
     */
    @Transactional
    public Appointment cancelByCustomer(String reference, String email) {
        Appointment appointment = lookup(reference, email);

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return appointment;
        }
        if (!CUSTOMER_CANCELLABLE_STATUSES.contains(appointment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This appointment can no longer be cancelled online. Please contact the salon.");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment saved = appointments.save(appointment);
        emailService.sendBookingCancelled(saved);
        return saved;
    }

    private void validateCreateRequest(CreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking details are required");
        }
        if (request.serviceId() == null || request.staffId() == null || request.appointmentDate() == null || request.startTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service, staff, date and time are required");
        }
        if (request.customerName() == null || request.customerName().trim().length() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter your name");
        }
        String email = normalizeEmail(request.email());
        if (email.isBlank() || !email.contains("@") || email.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid email address");
        }
    }

    static boolean overlaps(LocalTime startA, LocalTime endA, LocalTime startB, LocalTime endB) {
        return startA.isBefore(endB) && endA.isAfter(startB);
    }

    private String newReference() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder builder = new StringBuilder("VEL-");
            for (int i = 0; i < 6; i++) {
                builder.append(REFERENCE_ALPHABET.charAt(random.nextInt(REFERENCE_ALPHABET.length())));
            }
            String reference = builder.toString();
            if (!appointments.existsByReferenceCodeIgnoreCase(reference)) {
                return reference;
            }
        }
        return "VEL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String normalizeEmail(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record Slot(Long staffId, String staffName, LocalTime startTime, LocalTime endTime) {
    }

    public record CreateRequest(
            Long serviceId,
            Long staffId,
            LocalDate appointmentDate,
            LocalTime startTime,
            String customerName,
            String email,
            String notes
    ) {
    }
}

