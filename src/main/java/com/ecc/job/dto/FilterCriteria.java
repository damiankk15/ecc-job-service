package com.ecc.job.dto;

import tools.jackson.databind.JsonNode;

/**
 * One filter condition from a {@code getJobs} request's {@code filter} query parameter: match {@code field} using {@code operator} against
 * {@code value}. Mirrors the frontend grid's filter model item one-to-one so the UI can forward it with no translation beyond serializing the
 * array to JSON.
 *
 * @param field the {@link com.ecc.job.entity.Job} property to filter on
 * @param operator the comparison to apply; which operators are valid depends on {@code field}'s type
 * @param value the value to compare against, or {@code null} for an operator that doesn't need one (e.g. {@code isEmpty})
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record FilterCriteria(String field, String operator, JsonNode value) {}
