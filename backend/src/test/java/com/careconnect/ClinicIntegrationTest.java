package com.careconnect;

import com.careconnect.dto.Requests.*;
import com.careconnect.enums.AppointmentStatus;
import com.careconnect.service.ClinicService;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:careconnect;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "careconnect.jwt-secret=integration-test-signing-key-only-not-for-deployment"
})
@AutoConfigureMockMvc
class ClinicIntegrationTest {
    private static final String PASSWORD = "IntegrationTestPassword";
    @Autowired MockMvc mvc;
    @Autowired ClinicService clinic;

    @Test
    void registrationAndLogin() throws Exception {
        var email = randomEmail();
        var body = "{\"name\":\"Test Patient\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}";
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.profile.role").value("PATIENT"));
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(login(email, PASSWORD)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").isString());
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content(login(email, "invalid")))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void appointmentFlowEnforcesOwnershipAndValidTransitions() throws Exception {
        var fixture = fixture();
        var patient = patient();
        var stranger = patient();
        var first = slot(fixture, 1);
        var second = slot(fixture, 2);
        var booking = mvc.perform(post("/api/appointments").header("Authorization", bearer(patient.token()))
                .contentType(APPLICATION_JSON).content("{\"slotId\":" + first + "}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
            .andReturn().getResponse().getContentAsString();
        var id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(booking).get("id").asLong();
        assertThat(clinic.availability(patient.profile().id(), fixture.doctorId())).extracting("id").contains(second).doesNotContain(first);
        mvc.perform(get("/api/appointments/" + id).header("Authorization", bearer(stranger.token())))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/appointments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard/admin").header("Authorization", bearer(patient.token())))
            .andExpect(status().isForbidden());
        mvc.perform(put("/api/appointments/" + id + "/reschedule").header("Authorization", bearer(patient.token()))
                .contentType(APPLICATION_JSON).content("{\"slotId\":" + second + "}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(patch("/api/appointments/" + id + "/status").header("Authorization", bearer(fixture.doctorToken()))
                .contentType(APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
            .andExpect(status().isConflict());
        assertThat(clinic.changeStatus(fixture.doctorAccountId(), id, new StatusInput(AppointmentStatus.CONFIRMED)).status())
            .isEqualTo(AppointmentStatus.CONFIRMED);
        mvc.perform(patch("/api/appointments/" + id + "/cancel").header("Authorization", bearer(patient.token())))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(clinic.availability(patient.profile().id(), fixture.doctorId())).extracting("id").contains(first, second);
        mvc.perform(post("/api/doctors/" + fixture.doctorId() + "/availability").header("Authorization", bearer(fixture.doctorToken()))
                .contentType(APPLICATION_JSON).content("{\"startsAt\":\"2000-01-01T09:00:00\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void simultaneousRequestsReserveSlotOnce() throws Exception {
        var fixture = fixture();
        var slot = slot(fixture, 1);
        var first = patient();
        var second = patient();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var a = executor.submit(() -> attempt(first.token(), slot, ready, start));
            var b = executor.submit(() -> attempt(second.token(), slot, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(new int[] {a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS)})
                .containsExactlyInAnyOrder(201, 409);
        } finally {
            executor.shutdownNow();
        }
    }

    private int attempt(String token, Long slot, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new TimeoutException();
        return mvc.perform(post("/api/appointments").header("Authorization", bearer(token)).contentType(APPLICATION_JSON)
            .content("{\"slotId\":" + slot + "}")).andReturn().getResponse().getStatus();
    }

    private Fixture fixture() throws Exception {
        var adminEmail = randomEmail();
        clinic.bootstrapAdmin(adminEmail, PASSWORD);
        var admin = clinic.login(new Login(adminEmail, PASSWORD));
        var department = clinic.saveDepartment(admin.profile().id(), null, new NameInput(UUID.randomUUID().toString()));
        var doctorEmail = randomEmail();
        var body = """
            {"name":"Doctor Fiction","email":"%s","password":"%s","specialization":"General Medicine","departmentId":%d}
            """.formatted(doctorEmail, PASSWORD, department.id());
        var response = mvc.perform(post("/api/doctors").header("Authorization", bearer(admin.token()))
            .contentType(APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andReturn();
        var doctorId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.getResponse().getContentAsString()).get("id").asLong();
        var doctor = clinic.login(new Login(doctorEmail, PASSWORD));
        return new Fixture(doctorId, doctor.profile().id(), doctor.token());
    }

    private Long slot(Fixture fixture, int days) {
        var date = LocalDateTime.now(ZoneOffset.UTC).plusDays(days).withNano(0);
        return clinic.addSlot(fixture.doctorAccountId(), fixture.doctorId(), new SlotInput(date)).id();
    }

    private com.careconnect.dto.Views.Session patient() {
        return clinic.register(new Registration("Patient Fiction", randomEmail(), PASSWORD));
    }
    private static String randomEmail() { return UUID.randomUUID() + "@example.test"; }
    private static String bearer(String token) { return "Bearer " + token; }
    private static String login(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private record Fixture(Long doctorId, Long doctorAccountId, String doctorToken) {}
}

