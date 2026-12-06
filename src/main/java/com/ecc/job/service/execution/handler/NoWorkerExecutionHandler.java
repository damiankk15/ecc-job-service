package com.ecc.job.service.execution.handler;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.LogLevel;
import com.ecc.job.service.execution.RunCompletedEvent;
import com.ecc.job.service.log.JobLogService;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Handles the runs of a job type no service executes yet: the job can be created and run, and each run fails at once with an error log saying
 * so, instead of staying {@link com.ecc.job.entity.RunStatus#RUNNING} forever.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public class NoWorkerExecutionHandler implements JobTypeExecutionHandler {

    private final JobType jobType;
    private final JobLogService jobLogService;
    private final ApplicationEventPublisher events;

    /**
     * Creates the handler of a job type.
     *
     * @param jobType the job type no service executes yet
     * @param jobLogService records the error log of each run
     * @param events used to publish the failed {@link RunCompletedEvent} of each run
     */
    public NoWorkerExecutionHandler(JobType jobType, JobLogService jobLogService, ApplicationEventPublisher events) {
        this.jobType = jobType;
        this.jobLogService = jobLogService;
        this.events = events;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JobType supports() {
        return jobType;
    }

    /**
     * Fails the run with an error log.
     *
     * @param run the run, already marked running
     */
    @Override
    public void trigger(JobRun run) {
        jobLogService.append(run.getId(), LogLevel.ERROR, "No worker for " + jobType + " yet: no service executes this job type.");
        events.publishEvent(new RunCompletedEvent(run.getId(), false));
    }

    /**
     * Does nothing: no service executes the run.
     *
     * @param run the cancelled run
     */
    @Override
    public void cancel(JobRun run) {
        // nothing executes the run
    }
}
