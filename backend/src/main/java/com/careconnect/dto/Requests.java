package com.careconnect.dto;

import com.careconnect.enums.AppointmentStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class Requests {
    private Requests() {}

    public record Registration(@NotBlank @Size(max = 255) String name,
        @NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(min = 8, max = 72) String password) {}
    public record Login(@NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 72) String password) {}
    public record DoctorInput(@NotBlank @Size(max = 255) String name, @Email @Size(max = 254) String email,
        @Size(min = 8, max = 72) String password, @NotBlank @Size(max = 255) String specialization,
        @NotNull @Positive Long departmentId) {}
    public record NameInput(@NotBlank @Size(max = 255) String name) {}
    public record SlotInput(@NotNull LocalDateTime startsAt) {}
    public record Booking(@NotNull @Positive Long slotId) {}
    public record StatusInput(@NotNull AppointmentStatus status) {}
}

