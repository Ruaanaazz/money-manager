package com.moneymanager.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false, length = 100)
    public String name;
    @Column(nullable = false, unique = true, length = 254)
    public String email;
    @Column(nullable = false, length = 100)
    public String passwordHash;
    public boolean active;
    @Column(unique = true, length = 64)
    public String activationHash;
    public Instant activationExpiry;
    @Column(columnDefinition = "text")
    public String avatar;
}
