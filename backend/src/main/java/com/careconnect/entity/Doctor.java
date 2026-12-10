package com.careconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "doctors")
public class Doctor extends AuditedEntity {
    @OneToOne(optional = false) public Account account;
    @ManyToOne(optional = false) public Department department;
    @Column(nullable = false) public String specialization;
}

