package com.careconnect;

import com.careconnect.dto.Requests.NameInput;
import com.careconnect.entity.Account;
import com.careconnect.entity.Role;
import com.careconnect.repository.*;
import com.careconnect.service.ClinicService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ClinicAuthorizationTest {
    @Test
    void demoAdministratorCannotWriteAdministrativeData() {
        var accounts = mock(AccountRepository.class);
        var departments = mock(DepartmentRepository.class);
        var account = new Account();
        account.id = 1L;
        account.role = new Role();
        account.role.name = "ADMIN";
        account.demoReadOnly = true;
        when(accounts.findById(account.id)).thenReturn(Optional.of(account));

        var clinic = new ClinicService(accounts, mock(RoleRepository.class), mock(PatientRepository.class),
            mock(DoctorRepository.class), departments, mock(AvailabilitySlotRepository.class),
            mock(AppointmentRepository.class), mock(BCryptPasswordEncoder.class), mock(JwtEncoder.class));

        assertThatThrownBy(() -> clinic.saveDepartment(account.id, null, new NameInput("Cardiology")))
            .isInstanceOfSatisfying(ResponseStatusException.class, error ->
                org.assertj.core.api.Assertions.assertThat(error.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(departments);
    }
}

