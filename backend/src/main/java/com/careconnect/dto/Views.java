package com.careconnect.dto;

import com.careconnect.enums.AppointmentStatus;
import java.time.LocalDateTime;

public final class Views {
    private Views() {}

    public record Session(String token, Profile profile) {}
    public record Profile(Long id, String name, String email, String role, boolean active, boolean demoReadOnly) {}
    public record DoctorView(Long id, String name, String specialization, Long departmentId, String department, boolean active) {}
    public record PatientView(Long id, String name, String email) {}
    public record DepartmentView(Long id, String name) {}
    public record SlotView(Long id, LocalDateTime startsAt) {}
    public record AppointmentView(Long id, String doctor, String department, String patient,
        LocalDateTime startsAt, AppointmentStatus status) {}
}

