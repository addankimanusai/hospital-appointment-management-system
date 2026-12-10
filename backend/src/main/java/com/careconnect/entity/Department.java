package com.careconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments")
public class Department extends AuditedEntity {
    @Column(nullable = false, unique = true) public String name;
}

