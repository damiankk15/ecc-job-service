package com.ecc.job.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import java.util.ArrayList;
import java.util.List;

/**
 * A persisted background job. A job is created {@link JobStatus#QUEUED} and moves through its lifecycle only via {@link #start(Instant)},
 * {@link #finish(boolean, Instant)} and {@link #cancel(Instant)}, which keep its status and timestamps consistent: {@code startedAt} is set once it
 * starts running, and {@code finishedAt} once it reaches a terminal status.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Entity
@Table(name = "job")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobType jobType;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_scope", joinColumns = @JoinColumn(name = "job_id"))
    @Column(name = "scope_value")
    private List<String> scope;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant startedAt;

    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus jobStatus;

    @Column(nullable = false)
    private String triggeredBy;

    /**
     * No-arg constructor required by Hibernate; not for application use.
     */
    protected Job() {}

    /**
     * Creates a new, not yet persisted job in status {@link JobStatus#QUEUED}.
     *
     * @param jobType the kind of work the job performs
     * @param scope the companies/tickers (or other identifiers) the job acts on; copied, so later changes to the given list don't affect the job
     * @param createdAt when the job was created
     * @param triggeredBy who or what triggered the job
     */
    public Job(JobType jobType, List<String> scope, Instant createdAt, String triggeredBy) {
        this.jobType = jobType;
        this.scope = new ArrayList<>(scope);
        this.createdAt = createdAt;
        this.jobStatus = JobStatus.QUEUED;
        this.triggeredBy = triggeredBy;
    }

    /**
     * Returns the job's id.
     *
     * @return the job id, or {@code null} if not yet persisted
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the kind of work the job performs.
     *
     * @return the job type
     */
    public JobType getJobType() {
        return jobType;
    }

    /**
     * Returns what the job acts on.
     *
     * @return the companies/tickers (or other identifiers) the job targets
     */
    public List<String> getScope() {
        return scope;
    }

    /**
     * Returns when the job was created.
     *
     * @return the creation instant
     */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns when the job started running.
     *
     * @return the start instant, or {@code null} while the job is still {@link JobStatus#QUEUED} (or was cancelled before it started)
     */
    public Instant getStartedAt() {
        return startedAt;
    }

    /**
     * Returns when the job reached a terminal state.
     *
     * @return the finish instant, or {@code null} if the job hasn't finished yet
     */
    public Instant getFinishedAt() {
        return finishedAt;
    }

    /**
     * Returns the job's current lifecycle state.
     *
     * @return the job status
     */
    public JobStatus getJobStatus() {
        return jobStatus;
    }

    /**
     * Returns who or what triggered the job.
     *
     * @return the user or system that triggered the job
     */
    public String getTriggeredBy() {
        return triggeredBy;
    }

    /**
     * Marks the job {@link JobStatus#RUNNING}.
     *
     * @param startedAt when the job started running
     * @throws IllegalStateException if the job isn't {@link JobStatus#QUEUED}
     */
    public void start(Instant startedAt) {
        requireStatus(JobStatus.QUEUED, "start");

        this.jobStatus = JobStatus.RUNNING;
        this.startedAt = startedAt;
    }

    /**
     * Marks the job {@link JobStatus#SUCCEEDED} or {@link JobStatus#FAILED}, depending on its execution's outcome.
     *
     * @param success whether the job's execution succeeded
     * @param finishedAt when the job finished
     * @throws IllegalStateException if the job isn't {@link JobStatus#RUNNING}
     */
    public void finish(boolean success, Instant finishedAt) {
        requireStatus(JobStatus.RUNNING, "finish");

        this.jobStatus = success ? JobStatus.SUCCEEDED : JobStatus.FAILED;
        this.finishedAt = finishedAt;
    }

    /**
     * Marks the job {@link JobStatus#CANCELLED}.
     *
     * @param finishedAt when the job was cancelled
     * @throws IllegalStateException if the job isn't active ({@link JobStatus#isActive()})
     */
    public void cancel(Instant finishedAt) {
        if (!jobStatus.isActive()) {
            throw new IllegalStateException("Job " + id + " cannot be cancelled from status " + jobStatus);
        }

        this.jobStatus = JobStatus.CANCELLED;
        this.finishedAt = finishedAt;
    }

    /**
     * Checks that the job is in the given status before a lifecycle transition.
     *
     * @param expected the status the transition requires
     * @param transition the transition's name, for the exception message
     * @throws IllegalStateException if the job's status isn't {@code expected}
     */
    private void requireStatus(JobStatus expected, String transition) {
        if (jobStatus != expected) {
            throw new IllegalStateException("Job " + id + " cannot " + transition + " from status " + jobStatus + " (expected " + expected + ")");
        }
    }
}
