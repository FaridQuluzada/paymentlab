package com.paymentlab.merchant.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

@Entity
@Table(name = "merchants")
public class Merchant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MerchantStatus status;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "merchant_currencies", joinColumns = @JoinColumn(name = "merchant_id"))
    @Column(name = "currency", nullable = false, length = 3)
    private Set<String> supportedCurrencies = new TreeSet<>();

    @Embedded
    private MerchantLimits limits;

    @Embedded
    private MerchantRules rules;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Merchant() {
    }

    private Merchant(String name, Set<String> supportedCurrencies, MerchantLimits limits, MerchantRules rules,
            Instant now) {
        if (supportedCurrencies.isEmpty()) {
            throw new IllegalArgumentException("A merchant must support at least one currency");
        }
        this.name = name;
        this.status = MerchantStatus.ACTIVE;
        this.supportedCurrencies = new TreeSet<>(supportedCurrencies);
        this.limits = limits;
        this.rules = rules;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Merchant register(String name, Set<String> supportedCurrencies, MerchantLimits limits,
            MerchantRules rules, Instant now) {
        return new Merchant(name, supportedCurrencies, limits, rules, now);
    }

    public void changeStatus(MerchantStatus newStatus, Instant now) {
        this.status = newStatus;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return status == MerchantStatus.ACTIVE;
    }

    public boolean supportsCurrency(String currency) {
        return supportedCurrencies.contains(currency);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public MerchantStatus getStatus() {
        return status;
    }

    public Set<String> getSupportedCurrencies() {
        return Collections.unmodifiableSet(supportedCurrencies);
    }

    public MerchantLimits getLimits() {
        return limits;
    }

    public MerchantRules getRules() {
        return rules;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
