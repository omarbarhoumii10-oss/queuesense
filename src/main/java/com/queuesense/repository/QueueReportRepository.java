package com.queuesense.repository;

import com.queuesense.domain.QueueReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface QueueReportRepository extends JpaRepository<QueueReport, Long> {

    /** The most recent report for a place: its "current" state. */
    Optional<QueueReport> findFirstByPlaceIdOrderByCreatedAtDesc(Long placeId);

    /** The 10 most recent reports for a place, newest first. */
    List<QueueReport> findTop10ByPlaceIdOrderByCreatedAtDesc(Long placeId);

    /** Reports for a place since a given time, newest first (e.g. the last hour). */
    List<QueueReport> findByPlaceIdAndCreatedAtAfterOrderByCreatedAtDesc(Long placeId, Instant since);
}
