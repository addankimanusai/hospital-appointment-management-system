package com.careconnect.entity;

import jakarta.persistence.*;
import com.careconnect.enums.AppointmentStatus;

@Entity
@Table(name = "appointments")
public class Appointment extends AuditedEntity {
    @ManyToOne(optional = false) public Patient patient;
    @ManyToOne(optional = false) public AvailabilitySlot slot;
    @OneToOne @JoinColumn(name = "reserved_slot_id", unique = true) public AvailabilitySlot reservedSlot;
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.VARCHAR)
    @Enumerated(EnumType.STRING) @Column(nullable = false) public AppointmentStatus status;
}

