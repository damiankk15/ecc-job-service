package com.ecc.job.model;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.TriggerMode;
import java.time.Instant;
import java.util.List;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

/**
 * HATEOAS representation model for {@link Job}, with a summary of its latest run.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Relation(collectionRelation = "items", itemRelation = "item")
public class JobModel extends RepresentationModel<JobModel> {

    private final long id;
    private final String name;
    private final JobType jobType;
    private final List<String> scope;
    private final JobParams params;
    private final TriggerMode triggerMode;
    private final String cronExpression;
    private final String timeZone;
    private final boolean active;
    private final Instant nextRunAt;
    private final Instant createdAt;
    private final String createdBy;
    private final Instant modDate;
    private final String modUser;
    private final JobRunSummary lastRun;

    /**
     * Copies the fields of {@code job} into a new, link-less model.
     *
     * @param job the job to represent
     * @param lastRun the summary of its latest run, or {@code null} if it never ran
     */
    public JobModel(Job job, JobRunSummary lastRun) {
        this.id = job.getId();
        this.name = job.getName();
        this.jobType = job.getJobType();
        this.scope = List.copyOf(job.getScope());
        this.params = job.getParams();
        this.triggerMode = job.getTriggerMode();
        this.cronExpression = job.getCronExpression();
        this.timeZone = job.getTimeZone();
        this.active = job.isActive();
        this.nextRunAt = job.getNextRunAt();
        this.createdAt = job.getCreatedAt();
        this.createdBy = job.getCreatedBy();
        this.modDate = job.getModDate();
        this.modUser = job.getModUser();
        this.lastRun = lastRun;
    }

    /** @return the job id */
    public long getId() {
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

    /** @return the parameters of the job type */
    public JobParams getParams() {
        return params;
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

    /** @return the summary of the latest run, {@code null} if the job never ran */
    public JobRunSummary getLastRun() {
        return lastRun;
    }
}
