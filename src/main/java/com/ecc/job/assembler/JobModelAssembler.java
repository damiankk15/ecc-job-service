package com.ecc.job.assembler;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import com.ecc.job.controller.JobController;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.model.JobModel;
import com.ecc.job.model.JobRunSummary;
import com.ecc.job.service.JobRunService;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.mvc.RepresentationModelAssemblerSupport;
import org.springframework.stereotype.Component;

/**
 * Assembler that converts {@link Job} to {@link JobModel} with HATEOAS links and the summary of its latest run.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
public class JobModelAssembler extends RepresentationModelAssemblerSupport<Job, JobModel> {

    private final JobRunService jobRunService;

    /**
     * Creates a new assembler that builds links relative to {@link JobController}.
     *
     * @param jobRunService finds the latest runs of the jobs
     */
    public JobModelAssembler(JobRunService jobRunService) {
        super(JobController.class, JobModel.class);
        this.jobRunService = jobRunService;
    }

    /**
     * Converts {@code job} to a {@link JobModel} with its latest run, a self link, and links to its runs and to start a run now.
     *
     * @param job the job to convert
     * @return the resulting {@link JobModel} with its HATEOAS links attached
     */
    @Override
    public JobModel toModel(Job job) {
        return toModel(job, jobRunService.latestOf(List.of(job.getId())));
    }

    /**
     * Converts a page of jobs, finding the latest runs of all of them in one query.
     *
     * @param page the page of jobs
     * @param pagedResourcesAssembler adds the paging links
     * @return the HATEOAS page
     */
    public PagedModel<JobModel> toPagedModel(Page<Job> page, PagedResourcesAssembler<Job> pagedResourcesAssembler) {
        Map<Long, JobRun> latest = jobRunService.latestOf(page.map(Job::getId).getContent());

        return pagedResourcesAssembler.toModel(page, job -> toModel(job, latest));
    }

    private JobModel toModel(Job job, Map<Long, JobRun> latest) {
        JobRun lastRun = latest.get(job.getId());
        JobModel model = new JobModel(job, lastRun == null ? null : JobRunSummary.of(lastRun));

        model.add(linkTo(methodOn(JobController.class).getJob(job.getId())).withSelfRel());
        model.add(linkTo(methodOn(JobController.class).getJobRuns(job.getId(), null, null)).withRel("runs"));
        model.add(linkTo(methodOn(JobController.class).runNow(job.getId())).withRel("run-now"));

        return model;
    }
}
