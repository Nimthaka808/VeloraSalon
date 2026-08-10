package com.maxsalon.booking.service;

import com.maxsalon.booking.entity.*;
import com.maxsalon.booking.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Service
public class AppointmentService {
    private final ServiceItemRepository services;
    private final StaffMemberRepository staff;
    private final StaffScheduleRepository schedules;
    private final AppointmentRepository appointments;
    private final SecureRandom random = new SecureRandom();
    private static final Set<AppointmentStatus> NON_BLOCKING = Set.of(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW);

    public AppointmentService(ServiceItemRepository services, StaffMemberRepository staff, StaffScheduleRepository schedules, AppointmentRepository appointments) {
        this.services = services; this.staff = staff; this.schedules = schedules; this.appointments = appointments;
    }

    public List<Slot> availability(Long serviceId, Long staffId, LocalDate date) {
        if (date.isBefore(LocalDate.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose today or a future date");
        ServiceItem service = services.findById(serviceId).filter(ServiceItem::isActive).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        List<StaffMember> candidates;
        if (staffId != null) {
            StaffMember member = staff.findById(staffId).filter(StaffMember::isActive).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));
            candidates = List.of(member);
        } else candidates = staff.findByActiveTrueOrderByNameAsc();

        Map<String, Slot> uniqueByTime = new TreeMap<>();
        for (StaffMember member : candidates) {
            for (Slot slot : availabilityFor(member, service.getDurationMinutes(), date)) uniqueByTime.putIfAbsent(slot.startTime().toString(), slot);
        }
        return new ArrayList<>(uniqueByTime.values());
    }

    private List<Slot> availabilityFor(StaffMember member, int durationMinutes, LocalDate date) {
        int day = date.getDayOfWeek().getValue();
        StaffSchedule schedule = schedules.findByStaff_IdAndDayOfWeek(member.getId(), day).orElse(null);
        if (schedule == null || !schedule.isWorking()) return List.of();
        List<Appointment> existing = appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(member.getId(), date, NON_BLOCKING);
        List<Slot> slots = new ArrayList<>();
        LocalTime cursor = schedule.getStartTime();
        while (!cursor.plusMinutes(durationMinutes).isAfter(schedule.getEndTime())) {
            LocalTime end = cursor.plusMinutes(durationMinutes);
            LocalTime startCandidate = cursor;
            boolean overlaps = existing.stream().anyMatch(a -> overlaps(startCandidate, end, a.getStartTime(), a.getEndTime()));
            if (!overlaps && !(date.equals(LocalDate.now()) && startCandidate.isBefore(LocalTime.now()))) slots.add(new Slot(member.getId(), member.getName(), startCandidate, end));
            cursor = cursor.plusMinutes(30);
        }
        return slots;
    }

    @Transactional
    public Appointment create(CreateRequest request) {
        ServiceItem service = services.findById(request.serviceId()).filter(ServiceItem::isActive).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        StaffMember member = staff.findById(request.staffId()).filter(StaffMember::isActive).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));
        if (request.appointmentDate().isBefore(LocalDate.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment date cannot be in the past");
        LocalTime end = request.startTime().plusMinutes(service.getDurationMinutes());
        StaffSchedule schedule = schedules.findByStaff_IdAndDayOfWeek(member.getId(), request.appointmentDate().getDayOfWeek().getValue()).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Staff member is not scheduled that day"));
        if (!schedule.isWorking() || request.startTime().isBefore(schedule.getStartTime()) || end.isAfter(schedule.getEndTime())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Selected time is outside working hours");
        List<Appointment> existing = appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(member.getId(), request.appointmentDate(), NON_BLOCKING);
        boolean conflict = existing.stream().anyMatch(a -> overlaps(request.startTime(), end, a.getStartTime(), a.getEndTime()));
        if (conflict) throw new ResponseStatusException(HttpStatus.CONFLICT, "That time was just booked. Please choose another slot.");

        Appointment appointment = new Appointment();
        appointment.setReferenceCode(newReference()); appointment.setCustomerName(request.customerName().trim()); appointment.setPhone(request.phone().trim()); appointment.setEmail(blankToNull(request.email()));
        appointment.setService(service); appointment.setServiceName(service.getName()); appointment.setServicePrice(service.getPrice()); appointment.setDurationMinutes(service.getDurationMinutes());
        appointment.setStaff(member); appointment.setAppointmentDate(request.appointmentDate()); appointment.setStartTime(request.startTime()); appointment.setEndTime(end); appointment.setStatus(AppointmentStatus.BOOKED); appointment.setNotes(blankToNull(request.notes()));
        return appointments.save(appointment);
    }

    public Appointment lookup(String reference, String phone) { return appointments.findByReferenceCodeIgnoreCaseAndPhone(reference.trim(), phone.trim()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found")); }
    public List<Appointment> all() { return appointments.findAllByOrderByAppointmentDateAscStartTimeAsc(); }
    public Appointment updateStatus(Long id, AppointmentStatus status) { Appointment a = appointments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found")); a.setStatus(status); return appointments.save(a); }

    private boolean overlaps(LocalTime startA, LocalTime endA, LocalTime startB, LocalTime endB) { return startA.isBefore(endB) && endA.isAfter(startB); }
    private String newReference() { String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; for (int tries = 0; tries < 10; tries++) { StringBuilder b = new StringBuilder("MAX-"); for (int i=0;i<6;i++) b.append(alphabet.charAt(random.nextInt(alphabet.length()))); String ref=b.toString(); if (!appointments.existsByReferenceCodeIgnoreCase(ref)) return ref; } return "MAX-" + UUID.randomUUID().toString().substring(0,6).toUpperCase(); }
    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public record Slot(Long staffId, String staffName, LocalTime startTime, LocalTime endTime) {}
    public record CreateRequest(Long serviceId, Long staffId, LocalDate appointmentDate, LocalTime startTime, String customerName, String phone, String email, String notes) {}
}
