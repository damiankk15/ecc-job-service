package com.ecc.job.service;

import com.ecc.job.service.execution.RunCompletedEvent;
import com.ecc.job.service.log.JobLogStreamRegistry;

/**
 * Published whenever a run reaches an end state — completed, failed, cancelled, or deleted — so {@link JobLogStreamRegistry} knows to close any open
 * log streams for it. Deliberately separate from {@link RunCompletedEvent}: that event drives dispatch-completion handling in
 * {@link JobDispatchService}, which shouldn't re-run for a cancellation or deletion.
 *
 * @param runId the id of the run that reached an end state
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record RunTerminatedEvent(Long runId) {}
