package com.careconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class Account extends AuditedEntity {
    @Column(nullable = false, unique = true, length = 254) public String email;
    @Column(nullable = false) public String name;
    @Column(nullable = false) public String passwordHash;
    @ManyToOne(optional = false) public Role role;
    @Column(nullable = false) public boolean active = true;
    @Column(nullable = false) public boolean demoReadOnly;
}

