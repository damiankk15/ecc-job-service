package com.ecc.job.web;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.exception.InvalidFilterException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Parses a list endpoint's {@code filter} query parameter — a JSON array of {@link FilterCriteria} — into criteria, rejecting input that isn't
 * well-formed before it reaches the query layer.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
public class FilterCriteriaParser {

    private static final Logger log = LoggerFactory.getLogger(FilterCriteriaParser.class);

    private final ObjectMapper objectMapper;

    /**
     * Creates a new parser backed by the given mapper.
     *
     * @param objectMapper used to read the {@code filter} JSON
     */
    public FilterCriteriaParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses the {@code filter} parameter into a list of criteria.
     *
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null}/blank for no filtering
     * @return the parsed criteria, or an empty list if {@code filter} is {@code null}/blank
     * @throws InvalidFilterException if {@code filter} isn't a valid JSON array of criteria, or any criterion is {@code null} or lacks a
     *     {@code field} or {@code operator}
     */
    public List<FilterCriteria> parse(String filter) {
        if (filter == null || filter.isBlank()) {
            return List.of();
        }

        FilterCriteria[] criteria;

        try {
            criteria = objectMapper.readValue(filter, FilterCriteria[].class);
        } catch (JacksonException e) {
            log.debug("Malformed 'filter' parameter: {}", e.getOriginalMessage());

            throw new InvalidFilterException("Malformed 'filter' parameter: expected a JSON array of criteria", e);
        }

        for (FilterCriteria criterion : criteria) {
            if (criterion == null || criterion.field() == null || criterion.operator() == null) {
                throw new InvalidFilterException("Every filter criterion must have a 'field' and an 'operator'");
            }
        }

        return List.of(criteria);
    }
}
