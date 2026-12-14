package com.virtusa.dispute.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.virtusa.dispute.auth.entity.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "disputes")
public class Dispute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String referenceNo;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false, length = 128)
    private String transactionId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DisputeStatus status = DisputeStatus.OPEN;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    protected Dispute() {
    }

    public Dispute(
            String referenceNo,
            String customerName,
            String transactionId,
            BigDecimal amount,
            String reason) {
        this.referenceNo = referenceNo;
        this.customerName = customerName;
        this.transactionId = transactionId;
        this.amount = amount;
        this.reason = reason;
        this.status = DisputeStatus.OPEN;
    }

    public Dispute(
            String referenceNo,
            String customerName,
            String transactionId,
            BigDecimal amount,
            String reason,
            Customer customer) {
        this(referenceNo, customerName, transactionId, amount, reason);
        this.customer = customer;
    }

    @PrePersist
    void setCreationTimestamps() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void updateTimestamp() {
        updatedAt = Instant.now();
    }

    public void updateStatus(DisputeStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getReferenceNo() {
        return referenceNo;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public DisputeStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Customer getCustomer() {
        return customer;
    }
}
