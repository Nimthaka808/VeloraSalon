package com.velora.booking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.velora.booking.repository.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingApiIntegrationTest {

    private static final LocalDate BOOKING_DATE = LocalDate.now().plusDays(30);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @BeforeEach
    void resetAppointments() {
        appointmentRepository.deleteAll();
    }

    @Test
    void publicServicesAndStaffAreReturned() throws Exception {
        mockMvc.perform(get("/api/public/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").isNotEmpty());

        mockMvc.perform(get("/api/public/staff"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").isNotEmpty());
    }

    @Test
    void bookingFlowCreatesLooksUpAndCancelsAppointment() throws Exception {
        String bookingPayload = bookingJson("kasun@example.com");

        MvcResult created = mockMvc.perform(post("/api/public/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.endTime").value("10:45:00"))
                .andExpect(jsonPath("$.email").value("kasun@example.com"))
                .andReturn();

        JsonNode body = objectMapper.readTree(created.getResponse().getContentAsString());
        String reference = body.get("referenceCode").asText();
        assertThat(reference).startsWith("VEL-");

        // The booked slot must disappear from availability.
        mockMvc.perform(get("/api/public/availability")
                        .param("serviceId", "1")
                        .param("staffId", "1")
                        .param("date", BOOKING_DATE.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.startTime == '10:00:00')]").isEmpty());

        // A duplicate booking for the same staff and overlapping time is rejected.
        mockMvc.perform(post("/api/public/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson("kasun@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Lookup works with the reference and email (ignoring case/whitespace).
        mockMvc.perform(get("/api/public/appointments/lookup")
                        .param("reference", reference.toLowerCase())
                        .param("email", "  KASUN@EXAMPLE.COM  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceCode").value(reference));

        // Wrong email cannot look up the booking.
        mockMvc.perform(get("/api/public/appointments/lookup")
                        .param("reference", reference)
                        .param("email", "other@example.com"))
                .andExpect(status().isNotFound());

        // Customer cancels their own booking.
        mockMvc.perform(post("/api/public/appointments/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reference\":\"" + reference + "\",\"email\":\"kasun@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Cancelling frees the slot again.
        mockMvc.perform(get("/api/public/availability")
                        .param("serviceId", "1")
                        .param("staffId", "1")
                        .param("date", BOOKING_DATE.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.startTime == '10:00:00')]").isNotEmpty());
    }

    @Test
    void appointmentValidationRejectsInvalidPayloads() throws Exception {
        mockMvc.perform(post("/api/public/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\":1,\"staffId\":1,\"appointmentDate\":\"" + BOOKING_DATE
                                + "\",\"startTime\":\"10:00:00\",\"customerName\":\"\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/public/availability")
                        .param("serviceId", "1")
                        .param("date", LocalDate.now().minusDays(1).toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminEndpointsRequireValidSession() throws Exception {
        mockMvc.perform(get("/api/admin/appointments"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/services")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@velora.test\",\"password\":\"WrongPassword\"}"))
                .andExpect(status().isUnauthorized());

        MvcResult login = mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@velora.test\",\"password\":\"TestAdminPassword123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(login.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/appointments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/services")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/admin/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/admin/appointments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.BEFORE_METHOD)
    void loginIsRateLimitedAfterRepeatedFailures() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/api/auth/admin/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"bruteforce@velora.test\",\"password\":\"WrongPassword\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bruteforce@velora.test\",\"password\":\"WrongPassword\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private String bookingJson(String email) {
        return """
                {
                  "serviceId": 1,
                  "staffId": 1,
                  "appointmentDate": "%s",
                  "startTime": "10:00:00",
                  "customerName": "Kasun Perera",
                  "email": "%s",
                  "notes": "First visit"
                }
                """.formatted(BOOKING_DATE, email);
    }
}
