package com.careconnect.controller;

import com.careconnect.dto.Requests.*;
import com.careconnect.dto.Views.*;
import com.careconnect.enums.AppointmentStatus;
import com.careconnect.service.ClinicService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearerAuth")
public class ClinicController {
    private final ClinicService clinic;

    public ClinicController(ClinicService clinic) { this.clinic = clinic; }

    @GetMapping("/health") public Map<String, String> health() { return Map.of("status", "UP"); }
    @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED)
    public Session register(@Valid @RequestBody Registration input) { return clinic.register(input); }
    @PostMapping("/auth/login")
    public Session login(@Valid @RequestBody Login input) { return clinic.login(input); }

    @GetMapping("/profile")
    public Profile profile(@AuthenticationPrincipal Jwt jwt) { return clinic.profile(id(jwt)); }
    @PutMapping("/profile")
    public Profile updateProfile(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NameInput input) {
        return clinic.updateProfile(id(jwt), input);
    }

    @GetMapping("/doctors")
    public Page<DoctorView> doctors(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String search,
        @RequestParam(required = false) Long departmentId, @PageableDefault(sort = "id") Pageable page) {
        return clinic.doctors(id(jwt), search, departmentId, page);
    }
    @GetMapping("/doctors/{doctorId}")
    public DoctorView doctor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long doctorId) {
        return clinic.doctor(id(jwt), doctorId);
    }
    @PostMapping("/doctors") @ResponseStatus(HttpStatus.CREATED)
    public DoctorView createDoctor(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DoctorInput input) {
        return clinic.saveDoctor(id(jwt), null, input);
    }
    @PutMapping("/doctors/{doctorId}")
    public DoctorView updateDoctor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long doctorId, @Valid @RequestBody DoctorInput input) {
        return clinic.saveDoctor(id(jwt), doctorId, input);
    }
    @DeleteMapping("/doctors/{doctorId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateDoctor(@AuthenticationPrincipal Jwt jwt, @PathVariable Long doctorId) {
        clinic.deactivateDoctor(id(jwt), doctorId);
    }

    @GetMapping("/patients")
    public Page<PatientView> patients(@AuthenticationPrincipal Jwt jwt, @PageableDefault(sort = "id") Pageable page) {
        return clinic.patients(id(jwt), page);
    }
    @GetMapping("/patients/{patientId}")
    public PatientView patient(@AuthenticationPrincipal Jwt jwt, @PathVariable Long patientId) {
        return clinic.patient(id(jwt), patientId);
    }
    @PutMapping("/patients/{patientId}")
    public PatientView updatePatient(@AuthenticationPrincipal Jwt jwt, @PathVariable Long patientId,
        @Valid @RequestBody NameInput input) {
        return clinic.updatePatient(id(jwt), patientId, input);
    }

    @GetMapping("/departments")
    public List<DepartmentView> departments(@AuthenticationPrincipal Jwt jwt) { return clinic.departments(id(jwt)); }
    @PostMapping("/departments") @ResponseStatus(HttpStatus.CREATED)
    public DepartmentView createDepartment(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NameInput input) {
        return clinic.saveDepartment(id(jwt), null, input);
    }
    @PutMapping("/departments/{departmentId}")
    public DepartmentView updateDepartment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long departmentId,
        @Valid @RequestBody NameInput input) {
        return clinic.saveDepartment(id(jwt), departmentId, input);
    }

    @GetMapping("/doctors/{doctorId}/availability")
    public List<SlotView> availability(@AuthenticationPrincipal Jwt jwt, @PathVariable Long doctorId) {
        return clinic.availability(id(jwt), doctorId);
    }
    @PostMapping("/doctors/{doctorId}/availability") @ResponseStatus(HttpStatus.CREATED)
    public SlotView addSlot(@AuthenticationPrincipal Jwt jwt, @PathVariable Long doctorId, @Valid @RequestBody SlotInput input) {
        return clinic.addSlot(id(jwt), doctorId, input);
    }
    @DeleteMapping("/doctors/{doctorId}/availability/{slotId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdrawSlot(@AuthenticationPrincipal Jwt jwt, @PathVariable Long doctorId, @PathVariable Long slotId) {
        clinic.withdrawSlot(id(jwt), doctorId, slotId);
    }

    @GetMapping("/appointments")
    public Page<AppointmentView> appointments(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Long doctorId,
        @RequestParam(required = false) Long departmentId, @RequestParam(required = false) LocalDate date,
        @RequestParam(required = false) AppointmentStatus status, @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable page) {
        return clinic.appointments(id(jwt), doctorId, departmentId, date, status, page);
    }
    @GetMapping("/appointments/{appointmentId}")
    public AppointmentView appointment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long appointmentId) {
        return clinic.appointment(id(jwt), appointmentId);
    }
    @PostMapping("/appointments") @ResponseStatus(HttpStatus.CREATED)
    public AppointmentView book(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Booking input) {
        return clinic.book(id(jwt), input);
    }
    @PutMapping("/appointments/{appointmentId}/reschedule")
    public AppointmentView reschedule(@AuthenticationPrincipal Jwt jwt, @PathVariable Long appointmentId,
        @Valid @RequestBody Booking input) { return clinic.reschedule(id(jwt), appointmentId, input); }
    @PatchMapping("/appointments/{appointmentId}/cancel")
    public AppointmentView cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable Long appointmentId) {
        return clinic.cancel(id(jwt), appointmentId);
    }
    @PatchMapping("/appointments/{appointmentId}/status")
    public AppointmentView status(@AuthenticationPrincipal Jwt jwt, @PathVariable Long appointmentId,
        @Valid @RequestBody StatusInput input) { return clinic.changeStatus(id(jwt), appointmentId, input); }

    @GetMapping("/dashboard/{role:admin|doctor|patient}")
    public Map<String, Object> dashboard(@AuthenticationPrincipal Jwt jwt, @PathVariable String role) {
        return clinic.dashboard(id(jwt), role.toUpperCase(Locale.ROOT));
    }

    private static Long id(Jwt jwt) { return Long.valueOf(jwt.getSubject()); }
}

