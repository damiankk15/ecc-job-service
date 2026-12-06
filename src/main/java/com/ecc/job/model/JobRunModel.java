package com.ecc.job.model;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.entity.RunTrigger;
import java.time.Instant;
import java.util.List;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

/**
 * HATEOAS representation model for {@link JobRun}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Relation(collectionRelation = "items", itemRelation = "item")
public class JobRunModel extends RepresentationModel<JobRunModel> {

    private final long id;
    private final long jobId;
    private final JobType jobType;
    private final RunStatus runStatus;
    private final RunTrigger trigger;
    private final String triggeredBy;
    private final List<String> scope;
    private final RunParamsModel params;
    private final Instant queuedAt;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final int totalItems;
    private final int processedItems;
    private final int warningCount;
    private final int errorCount;

    /**
     * Copies the fields of {@code run} into a new, link-less model.
     *
     * @param run the run to represent
     * @param files the files uploaded with the run, empty when there are none
     */
    public JobRunModel(JobRun run, List<RunFileModel> files) {
        this.id = run.getId();
        this.jobId = run.getJobId();
        this.jobType = run.getJobType();
        this.runStatus = run.getRunStatus();
        this.trigger = run.getTrigger();
        this.triggeredBy = run.getTriggeredBy();
        this.scope = List.copyOf(run.getScope());
        this.params = RunParamsModel.of(run.getParams(), files);
        this.queuedAt = run.getQueuedAt();
        this.startedAt = run.getStartedAt();
        this.finishedAt = run.getFinishedAt();
        this.totalItems = run.getTotalItems();
        this.processedItems = run.getProcessedItems();
        this.warningCount = run.getWarningCount();
        this.errorCount = run.getErrorCount();
    }

    /** @return the run id */
    public long getId() {
        return id;
    }

    /** @return the id of the job the run executes */
    public long getJobId() {
        return jobId;
    }

    /** @return the job type, copied when the run was queued */
    public JobType getJobType() {
        return jobType;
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

    /** @return the scope, copied when the run was queued */
    public List<String> getScope() {
        return scope;
    }

    /** @return the parameters, copied when the run was queued, with the uploaded files */
    public RunParamsModel getParams() {
        return params;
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

    /** @return who last changed the run: the user who started it */
    public String getModUser() {
        return triggeredBy;
    }

    /** @return when the run last changed state */
    public Instant getModDate() {
        if (finishedAt != null) {
            return finishedAt;
        }

        return startedAt != null ? startedAt : queuedAt;
    }
}
