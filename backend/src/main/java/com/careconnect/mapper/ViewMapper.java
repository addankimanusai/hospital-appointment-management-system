package com.careconnect.mapper;

import com.careconnect.dto.Views.*;
import com.careconnect.entity.*;

public final class ViewMapper {
    private ViewMapper() {}

    public static Profile profile(Account account) {
        return new Profile(account.id, account.name, account.email, account.role.name, account.active, account.demoReadOnly);
    }

    public static DoctorView doctor(Doctor doctor) {
        return new DoctorView(doctor.id, doctor.account.name, doctor.specialization, doctor.department.id, doctor.department.name, doctor.account.active);
    }

    public static PatientView patient(Patient patient) {
        return new PatientView(patient.id, patient.account.name, patient.account.email);
    }

    public static DepartmentView department(Department department) {
        return new DepartmentView(department.id, department.name);
    }

    public static SlotView slot(AvailabilitySlot slot) {
        return new SlotView(slot.id, slot.startsAt);
    }

    public static AppointmentView appointment(Appointment appointment) {
        var slot = appointment.slot;
        return new AppointmentView(appointment.id, slot.doctor.account.name, slot.doctor.department.name,
            appointment.patient.account.name, slot.startsAt, appointment.status);
    }
}

