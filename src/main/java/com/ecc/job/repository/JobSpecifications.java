package com.ecc.job.repository;

import static com.ecc.job.repository.FilterSpecifications.Field.of;
import static com.ecc.job.repository.FilterSpecifications.Field.ofEnum;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.entity.RunTrigger;
import com.ecc.job.entity.TriggerMode;
import com.ecc.job.repository.FilterSpecifications.Kind;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.jpa.domain.Specification;

/**
 * The filterable and sortable fields of the job and run lists.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class JobSpecifications {

    /**
     * Fields of the job list. Sorting by the scope is not possible: a join over a collection fans the rows out and breaks the paging.
     */
    public static final FilterSpecifications<Job> JOBS = new FilterSpecifications<>(
        Map.of(
            "id",
            of(Kind.NUMBER),
            "name",
            of(Kind.TEXT),
            "jobType",
            ofEnum(JobType.class),
            "scope",
            of(Kind.TEXT_COLLECTION),
            "triggerMode",
            ofEnum(TriggerMode.class),
            "cronExpression",
            of(Kind.TEXT),
            "active",
            of(Kind.BOOLEAN),
            "nextRunAt",
            of(Kind.INSTANT),
            "createdAt",
            of(Kind.INSTANT),
            "createdBy",
            of(Kind.TEXT)
        ),
        Set.of("id", "name", "jobType", "triggerMode", "cronExpression", "active", "nextRunAt", "createdAt", "createdBy", "modDate")
    );

    /**
     * Fields of the run lists (all runs, and the runs of one job).
     */
    public static final FilterSpecifications<JobRun> RUNS = new FilterSpecifications<>(
        Map.of(
            "id",
            of(Kind.NUMBER),
            "jobId",
            of(Kind.NUMBER),
            "jobType",
            ofEnum(JobType.class),
            "scope",
            of(Kind.TEXT_COLLECTION),
            "runStatus",
            ofEnum(RunStatus.class),
            "trigger",
            ofEnum(RunTrigger.class),
            "triggeredBy",
            of(Kind.TEXT),
            "queuedAt",
            of(Kind.INSTANT),
            "startedAt",
            of(Kind.INSTANT),
            "finishedAt",
            of(Kind.INSTANT)
        ),
        Set.of("id", "jobId", "jobType", "runStatus", "trigger", "triggeredBy", "queuedAt", "startedAt", "finishedAt", "totalItems", "processedItems")
    );

    private JobSpecifications() {}

    /**
     * The jobs whose name contains the text of the quick search, ignoring case.
     *
     * @param search the text of the quick search, or {@code null}
     * @return the specification; matches everything when {@code search} is blank
     */
    public static Specification<Job> nameContains(String search) {
        if (search == null || search.isBlank()) {
            return Specification.unrestricted();
        }

        String pattern = "%" + search.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";

        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern, '\\');
    }

    /**
     * The runs of one job.
     *
     * @param jobId the job id
     * @return the specification
     */
    public static Specification<JobRun> runsOf(long jobId) {
        return (root, query, cb) -> cb.equal(root.get("jobId"), jobId);
    }
}
