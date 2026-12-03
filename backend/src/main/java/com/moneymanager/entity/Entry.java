package com.moneymanager.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "entries")
public class Entry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public long ownerId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    public Category category;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    public Kind kind;
    @Column(nullable = false, length = 120)
    public String title;
    @Column(precision = 15, scale = 2, nullable = false)
    public BigDecimal amount;
    public LocalDate bookedOn;
    @Column(nullable = false, length = 500)
    public String note;
}
