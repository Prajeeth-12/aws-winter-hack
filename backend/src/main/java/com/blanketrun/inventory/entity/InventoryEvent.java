package com.blanketrun.inventory.entity;

import com.blanketrun.user.entity.User;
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
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_events")
public class InventoryEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_stock_id", nullable = false)
    private InventoryStock inventoryStock;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private InventoryEventType eventType;

    @Column(name = "quantity_delta", nullable = false)
    private int quantityDelta;

    @Column(name = "resulting_total", nullable = false)
    private int resultingTotal;

    @Column(name = "resulting_reserved", nullable = false)
    private int resultingReserved;

    @Column(name = "resulting_available", nullable = false)
    private int resultingAvailable;

    @Column(name = "reference_type", nullable = false, length = 40)
    private String referenceType;

    @Column(name = "reference_id")
    private UUID referenceId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performed_by", nullable = false)
    private User performedBy;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public InventoryStock getInventoryStock() {
        return inventoryStock;
    }

    public void setInventoryStock(InventoryStock inventoryStock) {
        this.inventoryStock = inventoryStock;
    }

    public InventoryEventType getEventType() {
        return eventType;
    }

    public void setEventType(InventoryEventType eventType) {
        this.eventType = eventType;
    }

    public int getQuantityDelta() {
        return quantityDelta;
    }

    public void setQuantityDelta(int quantityDelta) {
        this.quantityDelta = quantityDelta;
    }

    public int getResultingTotal() {
        return resultingTotal;
    }

    public void setResultingTotal(int resultingTotal) {
        this.resultingTotal = resultingTotal;
    }

    public int getResultingReserved() {
        return resultingReserved;
    }

    public void setResultingReserved(int resultingReserved) {
        this.resultingReserved = resultingReserved;
    }

    public int getResultingAvailable() {
        return resultingAvailable;
    }

    public void setResultingAvailable(int resultingAvailable) {
        this.resultingAvailable = resultingAvailable;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public void setReferenceType(String referenceType) {
        this.referenceType = referenceType;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(UUID referenceId) {
        this.referenceId = referenceId;
    }

    public User getPerformedBy() {
        return performedBy;
    }

    public void setPerformedBy(User performedBy) {
        this.performedBy = performedBy;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
