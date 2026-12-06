package com.ecc.job.entity;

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
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * One execution of a {@link Job}, with its own status, progress and logs. The job's type, scope and parameters are copied when the run is
 * queued, so a later change of the job does not change what the run does or shows.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Entity
@Table(
    name = "job_run",
    indexes = { @Index(name = "idx_job_run_job_id", columnList = "job_id"), @Index(name = "idx_job_run_status", columnList = "run_status") }
)
public class JobRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", insertable = false, updatable = false)
    private Job job;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobType jobType;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_run_scope", joinColumns = @JoinColumn(name = "run_id"))
    @OrderColumn(name = "position")
    @Column(name = "scope_value", nullable = false)
    private List<String> scope;

    @Embedded
    private JobParams params;

    @Enumerated(EnumType.STRING)
    @Column(name = "run_status", nullable = false)
    private RunStatus runStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunTrigger trigger;

    @Column(nullable = false)
    private String triggeredBy;

    @Column(nullable = false)
    private Instant queuedAt;

    private Instant startedAt;

    private Instant finishedAt;

    @Column(nullable = false)
    private int totalItems;

    @Column(nullable = false)
    private int processedItems;

    @Column(nullable = false)
    private int warningCount;

    @Column(nullable = false)
    private int errorCount;

    /**
     * No-arg constructor required by Hibernate; not for application use.
     */
    protected JobRun() {}

    /**
     * Creates a new, not yet persisted, {@link RunStatus#QUEUED} run of a job, with a copy of its type, scope and parameters.
     *
     * @param job the job to run
     * @param trigger what started the run
     * @param triggeredBy the user who started it, or {@code scheduler}
     * @param queuedAt when the run was queued
     */
    public JobRun(Job job, RunTrigger trigger, String triggeredBy, Instant queuedAt) {
        this.jobId = job.getId();
        this.jobType = job.getJobType();
        this.scope = new ArrayList<>(job.getScope());
        this.params = job.getParams();
        this.runStatus = RunStatus.QUEUED;
        this.trigger = trigger;
        this.triggeredBy = triggeredBy;
        this.queuedAt = queuedAt;
        this.totalItems = scope.size();
    }

    /**
     * Moves the run from {@link RunStatus#QUEUED} to {@link RunStatus#RUNNING}.
     *
     * @param startedAt when the run started
     * @throws IllegalStateException if the run is not queued
     */
    public void start(Instant startedAt) {
        requireStatus(RunStatus.QUEUED, "start");

        this.runStatus = RunStatus.RUNNING;
        this.startedAt = startedAt;
    }

    /**
     * Moves the run from {@link RunStatus#RUNNING} to {@link RunStatus#SUCCEEDED} or {@link RunStatus#FAILED}.
     *
     * @param success whether the run succeeded
     * @param finishedAt when the run finished
     * @throws IllegalStateException if the run is not running
     */
    public void finish(boolean success, Instant finishedAt) {
        requireStatus(RunStatus.RUNNING, "finish");

        this.runStatus = success ? RunStatus.SUCCEEDED : RunStatus.FAILED;
        this.finishedAt = finishedAt;

        if (success) {
            this.processedItems = totalItems;
        }
    }

    /**
     * Moves an active run to {@link RunStatus#CANCELLED}.
     *
     * @param finishedAt when the run was cancelled
     * @throws IllegalStateException if the run already finished
     */
    public void cancel(Instant finishedAt) {
        if (!runStatus.isActive()) {
            throw new IllegalStateException("Run " + id + " cannot be cancelled from status " + runStatus);
        }

        this.runStatus = RunStatus.CANCELLED;
        this.finishedAt = finishedAt;
    }

    /**
     * Records the progress reported by the service executing the run.
     *
     * @param processedItems how many items are done
     * @param totalItems how many items the run processes in all, or {@code null} to keep the current total
     */
    public void progress(int processedItems, Integer totalItems) {
        if (totalItems != null) {
            this.totalItems = totalItems;
        }

        this.processedItems = Math.min(processedItems, this.totalItems);
    }

    /**
     * Sets how many items the run processes in all, e.g. all sessions of its uploaded files.
     *
     * @param totalItems the number of items
     */
    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    /**
     * Counts a log line of the run in {@link #getWarningCount()} or {@link #getErrorCount()}.
     *
     * @param level the level of the line
     */
    public void count(LogLevel level) {
        if (level == LogLevel.WARN) {
            warningCount++;
        } else if (level == LogLevel.ERROR) {
            errorCount++;
        }
    }

    private void requireStatus(RunStatus expected, String transition) {
        if (runStatus != expected) {
            throw new IllegalStateException("Run " + id + " cannot " + transition + " from status " + runStatus + " (expected " + expected + ")");
        }
    }

    /** @return the run id, or {@code null} if not yet persisted */
    public Long getId() {
        return id;
    }

    /** @return the id of the job this run executes */
    public Long getJobId() {
        return jobId;
    }

    /** @return the job type, copied when the run was queued */
    public JobType getJobType() {
        return jobType;
    }

    /** @return the scope, copied when the run was queued */
    public List<String> getScope() {
        return scope;
    }

    /** @return the parameters, copied when the run was queued */
    public JobParams getParams() {
        return params != null ? params : JobParams.NONE;
    }

    /** @return the lifecycle state of the run */
    public RunStatus getRunStatus() {
        return runStatus;
    }

    /** @return what started the run */
    public RunTrigger getTrigger() {
        return trigger;
    }

    /** @return the user who started the run, or {@code scheduler} */
    public String getTriggeredBy() {
        return triggeredBy;
    }

    /** @return when the run was queued */
    public Instant getQueuedAt() {
        return queuedAt;
    }

    /** @return when the run started, {@code null} while queued */
    public Instant getStartedAt() {
        return startedAt;
    }

    /** @return when the run finished, {@code null} while active */
    public Instant getFinishedAt() {
        return finishedAt;
    }

    /** @return how many items the run processes */
    public int getTotalItems() {
        return totalItems;
    }

    /** @return how many items are done */
    public int getProcessedItems() {
        return processedItems;
    }

    /** @return how many warnings the run logged */
    public int getWarningCount() {
        return warningCount;
    }

    /** @return how many errors the run logged */
    public int getErrorCount() {
        return errorCount;
    }
}
