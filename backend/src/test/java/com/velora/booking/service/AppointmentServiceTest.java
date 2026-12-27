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
import com.velora.booking.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final LocalDate FUTURE_DATE = LocalDate.now().plusDays(7);

    @Mock
    private ServiceItemRepository services;
    @Mock
    private StaffMemberRepository staffMembers;
    @Mock
    private StaffScheduleRepository schedules;
    @Mock
    private AppointmentRepository appointments;
    @Mock
    private EmailService emailService;

    private AppointmentService service;
    private ServiceItem haircut;
    private StaffMember stylist;
    private StaffSchedule schedule;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(services, staffMembers, schedules, appointments, emailService);

        haircut = new ServiceItem();
        haircut.setId(1L);
        haircut.setName("Haircut");
        haircut.setDurationMinutes(60);
        haircut.setPrice(new BigDecimal("3500.00"));
        haircut.setActive(true);

        stylist = new StaffMember();
        stylist.setId(10L);
        stylist.setName("Stylist 1");
        stylist.setTitle("Hair professional");
        stylist.setActive(true);

        schedule = new StaffSchedule();
        schedule.setId(100L);
        schedule.setStaff(stylist);
        schedule.setDayOfWeek(FUTURE_DATE.getDayOfWeek().getValue());
        schedule.setStartTime(LocalTime.of(9, 0));
        schedule.setEndTime(LocalTime.of(12, 0));
        schedule.setWorking(true);
    }

    @Test
    void overlapsTreatsAdjacentAppointmentsAsNonConflict() {
        assertThat(AppointmentService.overlaps(
                LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalTime.of(10, 0), LocalTime.of(11, 0)
        )).isFalse();

        assertThat(AppointmentService.overlaps(
                LocalTime.of(9, 30), LocalTime.of(10, 30),
                LocalTime.of(10, 0), LocalTime.of(11, 0)
        )).isTrue();
    }

    @Test
    void availabilityRemovesOverlappingSlotsButKeepsAdjacentOnes() {
        when(services.findById(1L)).thenReturn(Optional.of(haircut));
        when(staffMembers.findById(10L)).thenReturn(Optional.of(stylist));
        when(schedules.findByStaff_IdAndDayOfWeek(10L, schedule.getDayOfWeek())).thenReturn(Optional.of(schedule));
        when(appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                eq(10L), eq(FUTURE_DATE), any())).thenReturn(List.of(
                appointment(LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.BOOKED)
        ));

        List<AppointmentService.Slot> slots = service.availability(1L, 10L, FUTURE_DATE);

        assertThat(slots).extracting(AppointmentService.Slot::startTime)
                .containsExactly(LocalTime.of(9, 0), LocalTime.of(11, 0));
        assertThat(slots).allSatisfy(slot ->
                assertThat(slot.endTime()).isEqualTo(slot.startTime().plusMinutes(60)));
    }

    @Test
    void availabilityQueriesOnlyBlockingAppointmentStatuses() {
        when(services.findById(1L)).thenReturn(Optional.of(haircut));
        when(staffMembers.findById(10L)).thenReturn(Optional.of(stylist));
        when(schedules.findByStaff_IdAndDayOfWeek(10L, schedule.getDayOfWeek())).thenReturn(Optional.of(schedule));
        when(appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                eq(10L), eq(FUTURE_DATE), eq(Set.of(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW))
        )).thenReturn(List.of());

        List<AppointmentService.Slot> slots = service.availability(1L, 10L, FUTURE_DATE);

        assertThat(slots).hasSize(5);
        verify(appointments).findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                10L,
                FUTURE_DATE,
                Set.of(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW)
        );
    }

    @Test
    void availabilityWithAnyProfessionalDeduplicatesByStartTime() {
        StaffMember secondStylist = new StaffMember();
        secondStylist.setId(11L);
        secondStylist.setName("Stylist 2");
        secondStylist.setActive(true);

        StaffSchedule secondSchedule = new StaffSchedule();
        secondSchedule.setStaff(secondStylist);
        secondSchedule.setDayOfWeek(schedule.getDayOfWeek());
        secondSchedule.setStartTime(LocalTime.of(9, 0));
        secondSchedule.setEndTime(LocalTime.of(12, 0));
        secondSchedule.setWorking(true);

        when(services.findById(1L)).thenReturn(Optional.of(haircut));
        when(staffMembers.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(stylist, secondStylist));
        when(schedules.findByStaff_IdAndDayOfWeek(10L, schedule.getDayOfWeek())).thenReturn(Optional.of(schedule));
        when(schedules.findByStaff_IdAndDayOfWeek(11L, schedule.getDayOfWeek())).thenReturn(Optional.of(secondSchedule));
        when(appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                any(), eq(FUTURE_DATE), any())).thenReturn(List.of());

        List<AppointmentService.Slot> slots = service.availability(1L, null, FUTURE_DATE);

        assertThat(slots).extracting(AppointmentService.Slot::startTime)
                .containsExactly(
                        LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0),
                        LocalTime.of(10, 30), LocalTime.of(11, 0)
                );
    }

    @Test
    void availabilityRejectsPastDates() {
        assertThatThrownBy(() -> service.availability(1L, 10L, LocalDate.now().minusDays(1)))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Choose today or a future date");
    }

    @Test
    void createRejectsOverlappingBookingEvenWhenSlotWasStale() {
        when(services.findById(1L)).thenReturn(Optional.of(haircut));
        when(staffMembers.findById(10L)).thenReturn(Optional.of(stylist));
        when(schedules.findByStaffIdAndDayOfWeekForUpdate(10L, schedule.getDayOfWeek()))
                .thenReturn(Optional.of(schedule));
        when(appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                eq(10L), eq(FUTURE_DATE), any())).thenReturn(List.of(
                appointment(LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.CONFIRMED)
        ));

        assertThatThrownBy(() -> service.create(createRequest(LocalTime.of(9, 30))))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(appointments, never()).save(any());
    }

    @Test
    void createRejectsBookingOutsideWorkingHours() {
        when(services.findById(1L)).thenReturn(Optional.of(haircut));
        when(staffMembers.findById(10L)).thenReturn(Optional.of(stylist));
        when(schedules.findByStaffIdAndDayOfWeekForUpdate(10L, schedule.getDayOfWeek()))
                .thenReturn(Optional.of(schedule));

        assertThatThrownBy(() -> service.create(createRequest(LocalTime.of(11, 30))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("outside working hours");
    }

    @Test
    void createSavesAppointmentWithSnapshotsAndNormalizedEmail() {
        when(services.findById(1L)).thenReturn(Optional.of(haircut));
        when(staffMembers.findById(10L)).thenReturn(Optional.of(stylist));
        when(schedules.findByStaffIdAndDayOfWeekForUpdate(10L, schedule.getDayOfWeek()))
                .thenReturn(Optional.of(schedule));
        when(appointments.findByStaff_IdAndAppointmentDateAndStatusNotInOrderByStartTimeAsc(
                eq(10L), eq(FUTURE_DATE), any())).thenReturn(List.of());
        when(appointments.existsByReferenceCodeIgnoreCase(any())).thenReturn(false);
        when(appointments.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Appointment created = service.create(new AppointmentService.CreateRequest(
                1L, 10L, FUTURE_DATE, LocalTime.of(10, 0),
                "  Kasun  ", "  Kasun@Example.com  ", "  first visit  "
        ));

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointments).save(captor.capture());
        Appointment saved = captor.getValue();

        assertThat(saved.getCustomerName()).isEqualTo("Kasun");
        assertThat(saved.getEmail()).isEqualTo("kasun@example.com");
        assertThat(saved.getNotes()).isEqualTo("first visit");
        assertThat(saved.getServiceName()).isEqualTo("Haircut");
        assertThat(saved.getServicePrice()).isEqualByComparingTo("3500.00");
        assertThat(saved.getDurationMinutes()).isEqualTo(60);
        assertThat(saved.getEndTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(saved.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
        assertThat(saved.getReferenceCode()).startsWith("VEL-");
        assertThat(created).isSameAs(saved);
        verify(emailService).sendBookingConfirmation(saved);
    }

    @Test
    void lookupMatchesEmailIgnoringCaseAndWhitespace() {
        Appointment existing = appointment(LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.BOOKED);
        existing.setReferenceCode("VEL-ABC123");
        existing.setEmail("kasun@example.com");
        when(appointments.findByReferenceCodeIgnoreCaseAndEmailIgnoreCase("VEL-abc123", "kasun@example.com"))
                .thenReturn(Optional.of(existing));

        assertThat(service.lookup(" VEL-abc123 ", "  Kasun@Example.com  ")).isSameAs(existing);
    }

    @Test
    void customerCancelCancelsBookedAppointment() {
        Appointment existing = appointment(LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.BOOKED);
        existing.setReferenceCode("VEL-ABC123");
        existing.setEmail("kasun@example.com");
        when(appointments.findByReferenceCodeIgnoreCaseAndEmailIgnoreCase("VEL-ABC123", "kasun@example.com"))
                .thenReturn(Optional.of(existing));
        when(appointments.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Appointment cancelled = service.cancelByCustomer("VEL-ABC123", "Kasun@Example.com");

        assertThat(cancelled.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        verify(emailService).sendBookingCancelled(existing);
    }

    @Test
    void customerCancelRejectsCompletedAppointment() {
        Appointment existing = appointment(LocalTime.of(10, 0), LocalTime.of(11, 0), AppointmentStatus.COMPLETED);
        existing.setReferenceCode("VEL-ABC123");
        existing.setEmail("kasun@example.com");
        when(appointments.findByReferenceCodeIgnoreCaseAndEmailIgnoreCase("VEL-ABC123", "kasun@example.com"))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.cancelByCustomer("VEL-ABC123", "kasun@example.com"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
    }

    private AppointmentService.CreateRequest createRequest(LocalTime startTime) {
        return new AppointmentService.CreateRequest(
                1L, 10L, FUTURE_DATE, startTime, "Kasun", "kasun@example.com", null
        );
    }

    private Appointment appointment(LocalTime start, LocalTime end, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setStaff(stylist);
        appointment.setAppointmentDate(FUTURE_DATE);
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus(status);
        return appointment;
    }
}
