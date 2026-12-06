package com.ecc.job.entity.testcase;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.RunStatus;
import java.time.Instant;

public record RunState(
    RunStatus runStatus,
    Instant startedAt,
    Instant finishedAt,
    int totalItems,
    int processedItems,
    int warningCount,
    int errorCount
) {
    public static RunState of(JobRun run) {
        return new RunState(
            run.getRunStatus(),
            run.getStartedAt(),
            run.getFinishedAt(),
            run.getTotalItems(),
            run.getProcessedItems(),
            run.getWarningCount(),
            run.getErrorCount()
        );
    }
}
