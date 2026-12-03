package com.moneymanager.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "categories")
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public long ownerId;
    @Column(nullable = false, length = 60)
    public String name;
    @Column(nullable = false, length = 100)
    public String normalizedName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    public Kind kind;
}
