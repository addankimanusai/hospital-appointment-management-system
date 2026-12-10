package com.careconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "patients")
public class Patient extends AuditedEntity {
    @OneToOne(optional = false) public Account account;
}

