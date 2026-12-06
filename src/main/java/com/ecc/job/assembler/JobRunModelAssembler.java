package com.ecc.job.assembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import com.ecc.job.controller.JobController;
import com.ecc.job.controller.JobLogController;
import com.ecc.job.controller.JobRunController;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobRunFile;
import com.ecc.job.model.JobRunModel;
import com.ecc.job.model.RunFileModel;
import com.ecc.job.service.JobRunService;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.mvc.RepresentationModelAssemblerSupport;
import org.springframework.stereotype.Component;

/**
 * Assembler that converts {@link JobRun} to {@link JobRunModel} with HATEOAS links and the files uploaded with the run.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
public class JobRunModelAssembler extends RepresentationModelAssemblerSupport<JobRun, JobRunModel> {

    private final JobRunService jobRunService;

    /**
     * Creates a new assembler that builds links relative to {@link JobRunController}.
     *
     * @param jobRunService finds the files uploaded with the runs
     */
    public JobRunModelAssembler(JobRunService jobRunService) {
        super(JobRunController.class, JobRunModel.class);
        this.jobRunService = jobRunService;
    }

    /**
     * Converts {@code run} to a {@link JobRunModel} with a self link, links to its job, its log history and live log stream, and, while the run is
     * active, a link to cancel it.
     *
     * @param run the run to convert
     * @return the resulting {@link JobRunModel} with its HATEOAS links attached
     */
    @Override
    public JobRunModel toModel(JobRun run) {
        return toModel(run, jobRunService.filesOf(List.of(run.getId())));
    }

    /**
     * Converts a page of runs, finding the files of all of them in one query.
     *
     * @param page the page of runs
     * @param pagedResourcesAssembler adds the paging links
     * @return the HATEOAS page
     */
    public PagedModel<JobRunModel> toPagedModel(Page<JobRun> page, PagedResourcesAssembler<JobRun> pagedResourcesAssembler) {
        Map<Long, List<JobRunFile>> files = jobRunService.filesOf(page.map(JobRun::getId).getContent());

        return pagedResourcesAssembler.toModel(page, run -> toModel(run, files));
    }

    private JobRunModel toModel(JobRun run, Map<Long, List<JobRunFile>> files) {
        JobRunModel model = new JobRunModel(run, files.getOrDefault(run.getId(), List.of()).stream().map(RunFileModel::of).toList());

        model.add(linkTo(methodOn(JobRunController.class).getRun(run.getId())).withSelfRel());
        model.add(linkTo(methodOn(JobController.class).getJob(run.getJobId())).withRel("job"));
        model.add(linkTo(methodOn(JobLogController.class).getRunLogs(run.getId(), null)).withRel("logs"));
        model.add(linkTo(methodOn(JobLogController.class).streamRunLogs(run.getId())).withRel("logs-stream"));

        if (run.getRunStatus().isActive()) {
            model.add(linkTo(methodOn(JobRunController.class).cancelRun(run.getId())).withRel("cancel"));
        }

        return model;
    }
}
