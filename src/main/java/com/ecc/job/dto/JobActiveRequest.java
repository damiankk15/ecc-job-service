package com.ecc.job.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code PATCH} on a job: turns its schedule on or off.
 *
 * @param active whether the schedule is on
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record JobActiveRequest(@NotNull Boolean active) {}
