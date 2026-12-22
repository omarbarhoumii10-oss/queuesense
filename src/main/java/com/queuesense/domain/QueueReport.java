package com.queuesense.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * One observation of how crowded a place was at a given moment.
 * Reports are never edited: a new observation is a new report.
 */
@Entity
@Table(name = "queue_reports",
        indexes = @Index(name = "idx_queue_reports_place_created", columnList = "place_id, created_at"))
public class QueueReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    @Enumerated(EnumType.STRING)
    @Column(name = "occupancy_level", nullable = false, length = 16)
    private OccupancyLevel occupancyLevel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16, updatable = false)
    private ReportSource source;

    /** Required by JPA. Not meant to be used in application code. */
    protected QueueReport() {
    }

    /** A report made now. createdAt is filled in when it is saved. */
    public QueueReport(Place place, OccupancyLevel occupancyLevel) {
        this(place, occupancyLevel, null);
    }

    /** A user report with an explicit time, e.g. when importing historical data. */
    public QueueReport(Place place, OccupancyLevel occupancyLevel, Instant createdAt) {
        this(place, occupancyLevel, createdAt, ReportSource.USER);
    }

    public QueueReport(Place place, OccupancyLevel occupancyLevel, Instant createdAt, ReportSource source) {
        this.place = place;
        this.occupancyLevel = occupancyLevel;
        this.createdAt = createdAt;
        this.source = source;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            // PostgreSQL stores microseconds: truncate so the value returned
            // right after saving is the same as the one read back later.
            createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
    }

    public Long getId() {
        return id;
    }

    public Place getPlace() {
        return place;
    }

    public OccupancyLevel getOccupancyLevel() {
        return occupancyLevel;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public ReportSource getSource() {
        return source;
    }
}
