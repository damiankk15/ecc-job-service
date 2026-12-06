package com.ecc.job.entity.testcase;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobDefinition;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.RunTrigger;
import com.ecc.job.entity.TriggerMode;
import java.time.Instant;
import java.util.List;

final class Runs {

    static final Instant QUEUED_AT_V = Instant.parse("2026-12-04T16:30:00Z");
    static final Instant STARTED_AT_V = Instant.parse("2026-12-04T16:30:01Z");
    static final Instant FINISHED_AT_V = Instant.parse("2026-12-04T16:35:00Z");

    private Runs() {}

    static JobRun queuedRun() {
        Job job = new Job(
            new JobDefinition(
                "GPW quotes",
                JobType.COMPANY_QUOTES_UPDATE,
                List.of("CDR", "PKN"),
                JobParams.NONE,
                TriggerMode.MANUAL,
                null,
                "UTC",
                true
            ),
            QUEUED_AT_V,
            "mock-user"
        );

        return new JobRun(job, RunTrigger.MANUAL, "mock-user", QUEUED_AT_V);
    }

    static JobRun runningRun() {
        JobRun run = queuedRun();
        run.start(STARTED_AT_V);

        return run;
    }

    static JobRun succeededRun() {
        JobRun run = runningRun();
        run.finish(true, FINISHED_AT_V);

        return run;
    }
}
