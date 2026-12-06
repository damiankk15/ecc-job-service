package com.ecc.job.service.execution.testcase;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobDefinition;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.RunTrigger;
import com.ecc.job.entity.TriggerMode;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record DelegateTestCase(
    // input
    JobRun run
) {
    private static final Instant NOW_V = Instant.parse("2026-12-04T16:30:00Z");

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                argumentSet("Company list update run", DelegateTestCase.builder().run(run(JobType.COMPANY_LIST_UPDATE)).build()),
                argumentSet("Scoring recalculation run", DelegateTestCase.builder().run(run(JobType.SCORING_RECALC)).build())
            );
        }
    }

    private static JobRun run(JobType jobType) {
        Job job = new Job(
            new JobDefinition("Job", jobType, List.of("GPW"), JobParams.NONE, TriggerMode.MANUAL, null, "UTC", true),
            NOW_V,
            "mock-user"
        );

        return new JobRun(job, RunTrigger.MANUAL, "mock-user", NOW_V);
    }
}
