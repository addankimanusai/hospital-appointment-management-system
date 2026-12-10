package com.careconnect.service;

import com.careconnect.dto.Requests.*;
import com.careconnect.dto.Views.*;
import com.careconnect.entity.*;
import com.careconnect.enums.AppointmentStatus;
import com.careconnect.mapper.ViewMapper;
import com.careconnect.repository.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ClinicService {
    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final DepartmentRepository departments;
    private final AvailabilitySlotRepository slots;
    private final AppointmentRepository appointments;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder tokens;

    public ClinicService(AccountRepository accounts, RoleRepository roles, PatientRepository patients,
        DoctorRepository doctors, DepartmentRepository departments, AvailabilitySlotRepository slots,
        AppointmentRepository appointments, BCryptPasswordEncoder passwords, JwtEncoder tokens) {
        this.accounts = accounts;
        this.roles = roles;
        this.patients = patients;
        this.doctors = doctors;
        this.departments = departments;
        this.slots = slots;
        this.appointments = appointments;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public Session register(Registration input) {
        var patient = new Patient();
        patient.account = createAccount(input.name(), input.email(), input.password(), "PATIENT");
        patients.save(patient);
        return session(patient.account);
    }

    public Session login(Login input) {
        var account = accounts.findByEmail(email(input.email())).orElse(null);
        if (account == null || !account.active || input.password().getBytes(StandardCharsets.UTF_8).length > 72 ||
            !passwords.matches(input.password(), account.passwordHash)) {
            throw error(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        return session(account);
    }

    @Transactional
    public void bootstrapAdmin(String email, String password) {
        if (accounts.findByEmail(email(email)).isEmpty()) createAccount("CareConnect Administrator", email, password, "ADMIN");
    }

    private Account createAccount(String name, String email, String password, String role) {
        if (email == null || email.isBlank() || password == null || password.length() < 8 ||
            password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw error(HttpStatus.BAD_REQUEST, "Provide an email and a password from 8 to 72 bytes.");
        }
        var normalized = email(email);
        if (accounts.findByEmail(normalized).isPresent()) throw error(HttpStatus.CONFLICT, "Email already registered.");
        var account = new Account();
        account.name = name.strip();
        account.email = normalized;
        account.passwordHash = passwords.encode(password);
        account.role = roles.findByName(role).orElseThrow();
        return accounts.saveAndFlush(account);
    }

    private Session session(Account account) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("careconnect").subject(account.id.toString())
            .issuedAt(now).expiresAt(now.plus(Duration.ofHours(2))).build();
        var token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new Session(token.getTokenValue(), ViewMapper.profile(account));
    }

    public Profile profile(Long caller) { return ViewMapper.profile(actor(caller)); }

    @Transactional
    public Profile updateProfile(Long caller, NameInput input) {
        var account = actor(caller);
        if (account.demoReadOnly) throw forbidden();
        account.name = input.name().strip();
        return ViewMapper.profile(account);
    }

    public Page<DoctorView> doctors(Long caller, String search, Long departmentId, Pageable page) {
        var account = actor(caller);
        Specification<Doctor> criteria = (root, query, cb) -> cb.conjunction();
        if (!is(account, "ADMIN")) criteria = criteria.and((root, query, cb) -> cb.isTrue(root.get("account").get("active")));
        if (departmentId != null) criteria = criteria.and((root, query, cb) -> cb.equal(root.get("department").get("id"), departmentId));
        if (search != null && !search.isBlank()) {
            var pattern = "%" + search.strip().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            criteria = criteria.and((root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("account").get("name")), pattern, '!'),
                cb.like(cb.lower(root.get("specialization")), pattern, '!'),
                cb.like(cb.lower(root.get("department").get("name")), pattern, '!')));
        }
        return doctors.findAll(criteria, page).map(ViewMapper::doctor);
    }

    public DoctorView doctor(Long caller, Long id) {
        var account = actor(caller);
        var doctor = findDoctor(id);
        if (!doctor.account.active && !is(account, "ADMIN")) throw missing("Doctor");
        return ViewMapper.doctor(doctor);
    }

    @Transactional
    public DoctorView saveDoctor(Long caller, Long id, DoctorInput input) {
        requireWriteAdmin(actor(caller));
        var department = departments.findById(input.departmentId()).orElseThrow(() -> missing("Department"));
        var doctor = id == null ? new Doctor() : findDoctor(id);
        if (id == null) doctor.account = createAccount(input.name(), input.email(), input.password(), "DOCTOR");
        doctor.account.name = input.name().strip();
        doctor.department = department;
        doctor.specialization = input.specialization().strip();
        return ViewMapper.doctor(doctors.save(doctor));
    }

    @Transactional
    public void deactivateDoctor(Long caller, Long id) {
        requireWriteAdmin(actor(caller));
        findDoctor(id).account.active = false;
    }

    public Page<PatientView> patients(Long caller, Pageable page) {
        require(actor(caller), "ADMIN");
        return patients.findAll(page).map(ViewMapper::patient);
    }

    public PatientView patient(Long caller, Long id) {
        var account = actor(caller);
        var patient = findPatient(id);
        if (!is(account, "ADMIN") && !patient.account.id.equals(account.id)) throw missing("Patient");
        return ViewMapper.patient(patient);
    }

    @Transactional
    public PatientView updatePatient(Long caller, Long id, NameInput input) {
        var account = actor(caller);
        if (is(account, "ADMIN")) requireWriteAdmin(account);
        patient(caller, id);
        var patient = findPatient(id);
        patient.account.name = input.name().strip();
        return ViewMapper.patient(patient);
    }

    public List<DepartmentView> departments(Long caller) {
        actor(caller);
        return departments.findAll(Sort.by("name")).stream().map(ViewMapper::department).toList();
    }

    @Transactional
    public DepartmentView saveDepartment(Long caller, Long id, NameInput input) {
        requireWriteAdmin(actor(caller));
        var department = id == null ? new Department() : departments.findById(id).orElseThrow(() -> missing("Department"));
        department.name = input.name().strip();
        return ViewMapper.department(departments.save(department));
    }

    public List<SlotView> availability(Long caller, Long doctorId) {
        doctor(caller, doctorId);
        return slots.available(doctorId, now()).stream().map(ViewMapper::slot).toList();
    }

    @Transactional
    public SlotView addSlot(Long caller, Long doctorId, SlotInput input) {
        var account = actor(caller);
        require(account, "DOCTOR");
        var doctor = findDoctor(doctorId);
        if (!doctor.account.id.equals(account.id)) throw forbidden();
        if (!input.startsAt().isAfter(now())) throw error(HttpStatus.BAD_REQUEST, "Choose a future slot.");
        var slot = slots.findByDoctorIdAndStartsAt(doctorId, input.startsAt()).orElse(null);
        if (slot != null) {
            if (slot.active) throw error(HttpStatus.CONFLICT, "This time slot already exists.");
            slot.active = true;
            return ViewMapper.slot(slot);
        }
        slot = new AvailabilitySlot();
        slot.doctor = doctor;
        slot.startsAt = input.startsAt();
        return ViewMapper.slot(slots.saveAndFlush(slot));
    }

    @Transactional
    public void withdrawSlot(Long caller, Long doctorId, Long slotId) {
        var account = actor(caller);
        require(account, "DOCTOR");
        var slot = slots.lockById(slotId).orElseThrow(() -> missing("Slot"));
        if (!slot.doctor.id.equals(doctorId) || !slot.doctor.account.id.equals(account.id)) throw missing("Slot");
        if (appointments.existsByReservedSlotId(slotId)) {
            throw error(HttpStatus.CONFLICT, "A booked slot cannot be withdrawn.");
        }
        slot.active = false;
    }

    @Transactional
    public AppointmentView book(Long caller, Booking input) {
        var account = actor(caller);
        require(account, "PATIENT");
        var appointment = new Appointment();
        appointment.patient = patients.findByAccountId(account.id).orElseThrow(() -> missing("Patient"));
        reserve(appointment, input.slotId());
        return ViewMapper.appointment(appointments.saveAndFlush(appointment));
    }

    private void reserve(Appointment appointment, Long slotId) {
        var slot = slots.lockById(slotId).orElseThrow(() -> missing("Slot"));
        if (!slot.active || !slot.doctor.account.active || !slot.startsAt.isAfter(now())) {
            throw error(HttpStatus.CONFLICT, "Slot is no longer available.");
        }
        if (appointments.existsByReservedSlotId(slotId)) throw error(HttpStatus.CONFLICT, "Slot is already booked.");
        appointment.slot = slot;
        appointment.reservedSlot = slot;
        appointment.status = AppointmentStatus.PENDING;
    }

    public Page<AppointmentView> appointments(Long caller, Long doctorId, Long departmentId, LocalDate date,
        AppointmentStatus status, Pageable page) {
        var account = actor(caller);
        Specification<Appointment> criteria = scope(account);
        if (doctorId != null) criteria = criteria.and((root, query, cb) -> cb.equal(root.get("slot").get("doctor").get("id"), doctorId));
        if (departmentId != null) criteria = criteria.and((root, query, cb) -> cb.equal(root.get("slot").get("doctor").get("department").get("id"), departmentId));
        if (date != null) criteria = criteria.and((root, query, cb) -> cb.and(
            cb.greaterThanOrEqualTo(root.get("slot").get("startsAt"), date.atStartOfDay()),
            cb.lessThan(root.get("slot").get("startsAt"), date.plusDays(1).atStartOfDay())));
        if (status != null) criteria = criteria.and((root, query, cb) -> cb.equal(root.get("status"), status));
        return appointments.findAll(criteria, page).map(ViewMapper::appointment);
    }

    public AppointmentView appointment(Long caller, Long id) {
        var account = actor(caller);
        var appointment = appointments.findById(id).orElseThrow(() -> missing("Appointment"));
        checkAccess(account, appointment);
        return ViewMapper.appointment(appointment);
    }

    @Transactional
    public AppointmentView reschedule(Long caller, Long id, Booking input) {
        var appointment = patientChange(caller, id);
        if (!appointment.slot.id.equals(input.slotId())) reserve(appointment, input.slotId());
        return ViewMapper.appointment(appointments.saveAndFlush(appointment));
    }

    @Transactional
    public AppointmentView cancel(Long caller, Long id) {
        var appointment = patientChange(caller, id);
        appointment.status = AppointmentStatus.CANCELLED;
        appointment.reservedSlot = null;
        return ViewMapper.appointment(appointment);
    }

    @Transactional
    public AppointmentView changeStatus(Long caller, Long id, StatusInput input) {
        var account = actor(caller);
        require(account, "DOCTOR");
        var appointment = lockAppointment(id);
        checkAccess(account, appointment);
        var previous = appointment.status;
        var next = input.status();
        boolean valid = switch (next) {
            case CONFIRMED -> previous == AppointmentStatus.PENDING && appointment.slot.startsAt.isAfter(now());
            case REJECTED -> previous == AppointmentStatus.PENDING;
            case COMPLETED -> previous == AppointmentStatus.CONFIRMED && !appointment.slot.startsAt.isAfter(now());
            default -> false;
        };
        if (!valid) throw error(HttpStatus.CONFLICT, "Invalid appointment status transition.");
        appointment.status = next;
        if (next == AppointmentStatus.REJECTED) appointment.reservedSlot = null;
        return ViewMapper.appointment(appointment);
    }

    public Map<String, Object> dashboard(Long caller, String role) {
        var account = actor(caller);
        require(account, role);
        Map<String, Object> result = new LinkedHashMap<>();
        var scope = scope(account);
        var statuses = new LinkedHashMap<String, Long>();
        for (var status : AppointmentStatus.values()) {
            statuses.put(status.name(), appointments.count(scope.and((root, query, cb) -> cb.equal(root.get("status"), status))));
        }
        result.put("appointments", statuses.values().stream().mapToLong(Long::longValue).sum());
        result.put("statuses", statuses);
        if (is(account, "ADMIN")) {
            result.put("doctors", doctors.count());
            result.put("patients", patients.count());
        }
        if (is(account, "DOCTOR")) result.put("doctorId", doctors.findByAccountId(account.id).orElseThrow().id);
        return result;
    }

    private Specification<Appointment> scope(Account account) {
        return (root, query, cb) -> switch (account.role.name) {
            case "ADMIN" -> cb.conjunction();
            case "DOCTOR" -> cb.equal(root.get("slot").get("doctor").get("account").get("id"), account.id);
            default -> cb.equal(root.get("patient").get("account").get("id"), account.id);
        };
    }

    private Appointment patientChange(Long caller, Long id) {
        var account = actor(caller);
        require(account, "PATIENT");
        var appointment = lockAppointment(id);
        checkAccess(account, appointment);
        if ((appointment.status != AppointmentStatus.PENDING && appointment.status != AppointmentStatus.CONFIRMED)
            || !appointment.slot.startsAt.isAfter(now())) throw error(HttpStatus.CONFLICT, "This appointment can no longer be changed.");
        return appointment;
    }

    private void checkAccess(Account account, Appointment appointment) {
        if (is(account, "ADMIN")) return;
        var owner = is(account, "DOCTOR") ? appointment.slot.doctor.account : appointment.patient.account;
        if (!owner.id.equals(account.id)) throw missing("Appointment");
    }

    private Account actor(Long id) {
        return accounts.findById(id).filter(account -> account.active).orElseThrow(ClinicService::forbidden);
    }

    private Appointment lockAppointment(Long id) { return appointments.lockById(id).orElseThrow(() -> missing("Appointment")); }
    private Doctor findDoctor(Long id) { return doctors.findById(id).orElseThrow(() -> missing("Doctor")); }
    private Patient findPatient(Long id) { return patients.findById(id).orElseThrow(() -> missing("Patient")); }
    private static LocalDateTime now() { return LocalDateTime.now(ZoneOffset.UTC); }
    private static String email(String value) { return value.strip().toLowerCase(Locale.ROOT); }
    private static boolean is(Account account, String role) { return account.role.name.equals(role); }
    private static void require(Account account, String role) { if (!is(account, role)) throw forbidden(); }
    private static void requireWriteAdmin(Account account) {
        require(account, "ADMIN");
        if (account.demoReadOnly) throw forbidden();
    }
    private static ResponseStatusException forbidden() { return error(HttpStatus.FORBIDDEN, "Access denied."); }
    private static ResponseStatusException missing(String resource) { return error(HttpStatus.NOT_FOUND, resource + " not found."); }
    private static ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }
}

