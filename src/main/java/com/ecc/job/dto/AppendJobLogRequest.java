package com.ecc.job.dto;

import com.ecc.job.entity.JobLog;
import com.ecc.job.entity.LogLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for recording a new {@link JobLog} line, posted by whichever downstream service is executing the run.
 *
 * @param logLevel the line's severity
 * @param message the line's text; must not be blank
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record AppendJobLogRequest(@NotNull LogLevel logLevel, @NotBlank String message) {}
