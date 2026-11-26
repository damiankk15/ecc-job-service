package com.ecc.job.entity;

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
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * A single log line recorded during a {@link Job}'s execution.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Entity
@Table(name = "job_log", indexes = @Index(name = "idx_job_log_job_id", columnList = "job_id"))
public class JobLog {

    /**
     * Maximum length of {@link #message}; longer lines are truncated to this when recorded.
     */
    public static final int MESSAGE_MAX_LENGTH = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", insertable = false, updatable = false)
    private Job job;

    @Column(nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LogLevel logLevel;

    @Column(length = MESSAGE_MAX_LENGTH, nullable = false)
    private String message;

    /**
     * No-arg constructor required by Hibernate; not for application use.
     */
    protected JobLog() {}

    /**
     * Creates a new, not yet persisted log line. A message longer than {@link #MESSAGE_MAX_LENGTH} is truncated to fit rather than rejected, so an
     * oversized line (e.g. one carrying a stack trace) is still kept.
     *
     * @param jobId the id of the {@link Job} this line was recorded for
     * @param createdAt when this line was recorded
     * @param logLevel the line's severity
     * @param message the line's text
     */
    public JobLog(Long jobId, Instant createdAt, LogLevel logLevel, String message) {
        this.jobId = jobId;
        this.createdAt = createdAt;
        this.logLevel = logLevel;
        this.message = message.length() > MESSAGE_MAX_LENGTH ? message.substring(0, MESSAGE_MAX_LENGTH) : message;
    }

    /**
     * Returns the log entry's id.
     *
     * @return the log entry id, or {@code null} if not yet persisted
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the id of the job this line was recorded for.
     *
     * @return the job id
     */
    public Long getJobId() {
        return jobId;
    }

    /**
     * Returns when this line was recorded.
     *
     * @return the creation instant
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns this line's severity.
     *
     * @return the log level
     */
    public LogLevel getLogLevel() {
        return logLevel;
    }

    /**
     * Returns this line's text.
     *
     * @return the message, at most {@link #MESSAGE_MAX_LENGTH} characters long
     */
    public String getMessage() {
        return message;
    }
}
