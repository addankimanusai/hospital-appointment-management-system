package com.careconnect.configuration;

import com.careconnect.service.ClinicService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner initializeAdmin(ClinicService clinic, @Value("${careconnect.admin-email}") String email,
        @Value("${careconnect.admin-password}") String password) {
        return args -> {
            if (!email.isBlank() && !password.isBlank()) {
                if (email.strip().equalsIgnoreCase(DemoBootstrap.ADMIN_EMAIL)) {
                    throw new IllegalStateException("ADMIN_EMAIL must differ from the demo administrator email");
                }
                clinic.bootstrapAdmin(email, password);
            }
        };
    }
}

