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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A job: what to do (type, scope, parameters) and when (on a cron schedule or on demand only). Every execution of a job is a {@link JobRun}
 * with its own status, progress and logs.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Entity
@Table(name = "job")
public class Job {

    /**
     * Maximum length of {@link #name}.
     */
    public static final int NAME_MAX_LENGTH = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = NAME_MAX_LENGTH, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobType jobType;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_scope", joinColumns = @JoinColumn(name = "job_id"))
    @OrderColumn(name = "position")
    @Column(name = "scope_value", nullable = false)
    private List<String> scope;

    @Embedded
    private JobParams params;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TriggerMode triggerMode;

    private String cronExpression;

    @Column(nullable = false)
    private String timeZone;

    @Column(nullable = false)
    private boolean active;

    private Instant nextRunAt;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private String createdBy;

    @Column(nullable = false)
    private Instant modDate;

    @Column(nullable = false)
    private String modUser;

    /**
     * No-arg constructor required by Hibernate; not for application use.
     */
    protected Job() {}

    /**
     * Creates a new, not yet persisted job.
     *
     * @param definition the validated settings of the job
     * @param now when the job is created
     * @param user who creates it
     */
    public Job(JobDefinition definition, Instant now, String user) {
        apply(definition);
        this.createdAt = now;
        this.createdBy = user;
        this.modDate = now;
        this.modUser = user;
    }

    /**
     * Replaces the settings of the job; its type never changes.
     *
     * @param definition the validated new settings, of the same job type
     * @param now when the job is changed
     * @param user who changes it
     * @throws IllegalArgumentException if {@code definition} has another job type
     */
    public void update(JobDefinition definition, Instant now, String user) {
        if (definition.jobType() != jobType) {
            throw new IllegalArgumentException("Job " + id + " is a " + jobType + " and cannot become a " + definition.jobType());
        }

        apply(definition);
        touch(now, user);
    }

    /**
     * Turns the schedule of the job on or off.
     *
     * @param active whether the schedule is on
     * @param now when the job is changed
     * @param user who changes it
     */
    public void setActive(boolean active, Instant now, String user) {
        this.active = active;
        touch(now, user);
    }

    /**
     * Records when the scheduler starts the next run of the job.
     *
     * @param nextRunAt the next occurrence of the schedule, or {@code null} when the job is not scheduled
     */
    public void scheduleNext(Instant nextRunAt) {
        this.nextRunAt = nextRunAt;
    }

    /**
     * Tells whether the scheduler starts runs of this job: an active {@link TriggerMode#CRON} job.
     *
     * @return {@code true} when the job runs by its schedule
     */
    public boolean isScheduled() {
        return active && triggerMode == TriggerMode.CRON;
    }

    private void apply(JobDefinition definition) {
        this.name = definition.name();
        this.jobType = definition.jobType();
        this.scope = new ArrayList<>(definition.scope());
        this.params = definition.params();
        this.triggerMode = definition.triggerMode();
        this.cronExpression = definition.cronExpression();
        this.timeZone = definition.timeZone();
        this.active = definition.active();
    }

    private void touch(Instant now, String user) {
        this.modDate = now;
        this.modUser = user;
    }

    /** @return the job id, or {@code null} if not yet persisted */
    public Long getId() {
        return id;
    }

    /** @return the name shown in the lists */
    public String getName() {
        return name;
    }

    /** @return what the job does */
    public JobType getJobType() {
        return jobType;
    }

    /** @return market codes or company symbols, by job type */
    public List<String> getScope() {
        return scope;
    }

    /** @return the parameters of the job type, {@link JobParams#NONE} for the types without parameters */
    public JobParams getParams() {
        return params != null ? params : JobParams.NONE;
    }

    /** @return whether the job runs by its schedule or on demand only */
    public TriggerMode getTriggerMode() {
        return triggerMode;
    }

    /** @return the 5-field cron expression of a scheduled job, {@code null} for a manual one */
    public String getCronExpression() {
        return cronExpression;
    }

    /** @return the time zone the schedule is read in */
    public String getTimeZone() {
        return timeZone;
    }

    /** @return whether the schedule is on */
    public boolean isActive() {
        return active;
    }

    /** @return when the scheduler starts the next run, {@code null} when the job is not scheduled */
    public Instant getNextRunAt() {
        return nextRunAt;
    }

    /** @return when the job was created */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @return who created the job */
    public String getCreatedBy() {
        return createdBy;
    }

    /** @return when the job was last changed */
    public Instant getModDate() {
        return modDate;
    }

    /** @return who last changed the job */
    public String getModUser() {
        return modUser;
    }
}
