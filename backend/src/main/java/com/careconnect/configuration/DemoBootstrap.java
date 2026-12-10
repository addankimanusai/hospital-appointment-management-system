package com.careconnect.configuration;

import com.careconnect.dto.Requests.*;
import com.careconnect.repository.AccountRepository;
import com.careconnect.service.ClinicService;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class DemoBootstrap {
    public static final String ADMIN_EMAIL = "admin@careconnect.example";

    @Bean
    ApplicationRunner seedDemo(ClinicService clinic, AccountRepository accounts, TransactionTemplate transaction,
        @Value("${DEMO_PASSWORD:}") String password) {
        return args -> {
            if (password.isBlank()) return;
            transaction.executeWithoutResult(status -> {
                if (accounts.findByEmail(ADMIN_EMAIL).isPresent()) return;
                clinic.bootstrapAdmin(ADMIN_EMAIL, password);
                var admin = accounts.findByEmail(ADMIN_EMAIL).orElseThrow();
                var names = new String[] {"Cardiology", "Dermatology", "General Medicine", "Orthopedics", "Pediatrics"};
                var departments = new Long[names.length];
                for (int i = 0; i < names.length; i++) {
                    departments[i] = clinic.saveDepartment(admin.id, null, new NameInput(names[i])).id();
                }
                var firstDay = LocalDateTime.now(ZoneOffset.UTC).plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
                var slotIds = new Long[30];
                for (int i = 0; i < 10; i++) {
                    int number = i + 1;
                    String email = "doctor" + number + "@careconnect.example";
                    int department = i % names.length;
                    var doctor = clinic.saveDoctor(admin.id, null,
                        new DoctorInput("Dr. Demo " + number, email, password, names[department], departments[department]));
                    var account = accounts.findByEmail(email).orElseThrow();
                    for (int j = 0; j < 6; j++) {
                        var slot = clinic.addSlot(account.id, doctor.id(), new SlotInput(firstDay.plusDays(j)));
                        if (j < 3) slotIds[i * 3 + j] = slot.id();
                    }
                }
                var patientIds = new Long[20];
                for (int i = 0; i < patientIds.length; i++) {
                    int number = i + 1;
                    patientIds[i] = clinic.register(new Registration("Demo Patient " + number,
                        "patient" + number + "@careconnect.example", password)).profile().id();
                }
                for (int i = 0; i < slotIds.length; i++) {
                    clinic.book(patientIds[i % patientIds.length], new Booking(slotIds[i]));
                }
                admin.demoReadOnly = true;
            });
        };
    }
}

