package com.careconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "roles")
public class Role extends AuditedEntity {
    @Column(nullable = false, unique = true) public String name;
}

