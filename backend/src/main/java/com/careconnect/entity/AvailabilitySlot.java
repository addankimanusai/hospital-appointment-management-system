package com.careconnect.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "availability_slots", uniqueConstraints = @UniqueConstraint(columnNames = {"doctor_id", "starts_at"}))
public class AvailabilitySlot extends AuditedEntity {
    @ManyToOne(optional = false) public Doctor doctor;
    @Column(nullable = false) public LocalDateTime startsAt;
    @Column(nullable = false) public boolean active = true;
}

