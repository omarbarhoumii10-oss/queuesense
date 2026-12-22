package com.queuesense.repository;

import com.queuesense.domain.QueueReport;
import com.queuesense.domain.ReportSource;
import com.queuesense.prediction.OccupancySample;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface QueueReportRepository extends JpaRepository<QueueReport, Long> {

    /** The most recent report for a place: its "current" state. */
    Optional<QueueReport> findFirstByPlaceIdOrderByCreatedAtDesc(Long placeId);

    /** The most recent report of a given source, e.g. the latest real (USER) report. */
    Optional<QueueReport> findFirstByPlaceIdAndSourceOrderByCreatedAtDesc(Long placeId, ReportSource source);

    /** The 10 most recent reports for a place, newest first. */
    List<QueueReport> findTop10ByPlaceIdOrderByCreatedAtDesc(Long placeId);

    /**
     * Only the time and level of the reports since a given time: all the prediction needs,
     * without loading full entities.
     */
    @Query("""
            select new com.queuesense.prediction.OccupancySample(r.createdAt, r.occupancyLevel)
            from QueueReport r
            where r.place.id = :placeId and r.createdAt >= :since
            """)
    List<OccupancySample> findSamplesSince(@Param("placeId") Long placeId, @Param("since") Instant since);

    /** Reports for a place since a given time, newest first (e.g. the last hour). */
    List<QueueReport> findByPlaceIdAndCreatedAtAfterOrderByCreatedAtDesc(Long placeId, Instant since);
}
