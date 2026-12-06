package com.ecc.job.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Body of the internal progress report of the service executing a run.
 *
 * @param processedItems how many items are done
 * @param totalItems how many items the run processes in all, or {@code null} to keep the current total
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record RunProgressRequest(@NotNull @PositiveOrZero Integer processedItems, @PositiveOrZero Integer totalItems) {}
