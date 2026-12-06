package com.ecc.job.service.execution;

import com.ecc.job.service.JobDispatchService;

/**
 * Published when a {@link JobExecutionTrigger} finishes executing a run, so {@link JobDispatchService} can record the result without either class
 * depending on the other.
 *
 * @param runId the id of the run that finished
 * @param success whether the run succeeded
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record RunCompletedEvent(Long runId, boolean success) {}
