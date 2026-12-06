package com.ecc.job.service.execution;

import com.ecc.job.entity.JobRun;
import com.ecc.job.service.execution.handler.JobTypeExecutionHandler;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Dispatches each run to whichever {@link JobTypeExecutionHandler} the {@link JobTypeExecutionHandlerFactory} resolves for its
 * {@link com.ecc.job.entity.JobType}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
@Profile("!test")
public class DelegatingJobExecutionTrigger implements JobExecutionTrigger {

    private final JobTypeExecutionHandlerFactory handlerFactory;

    /**
     * Creates a new trigger backed by the given handler factory.
     *
     * @param handlerFactory resolves which handler executes a given run
     */
    public DelegatingJobExecutionTrigger(JobTypeExecutionHandlerFactory handlerFactory) {
        this.handlerFactory = handlerFactory;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void trigger(JobRun run) {
        handlerFactory.forType(run.getJobType()).trigger(run);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void cancel(JobRun run) {
        handlerFactory.forType(run.getJobType()).cancel(run);
    }
}
