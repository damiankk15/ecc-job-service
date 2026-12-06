package com.ecc.job.repository;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobStatus;
import com.ecc.job.entity.JobType;
import com.ecc.job.exception.InvalidFilterException;
import com.ecc.job.exception.InvalidSortException;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.JsonNode;

/**
 * Builds the {@link Specification} used by {@link JobRepository} to filter jobs from a {@code getJobs} request's {@code filter} parameter: a list
 * of {@link FilterCriteria}, each matching one {@link Job} property with one operator. Which operators are valid depends on the property's type —
 * see the {@code *Filter} methods below for the operator set each type supports. Also decides which properties a job list can be sorted by.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class JobSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    // Every Job field except scope — a one-to-many collection, which sorting can't meaningfully order by and which would silently corrupt
    // pagination (a multi-value job's row fans out across a join, so a page can end up missing jobs or reporting a wrong totalElements).
    private static final Set<String> SORTABLE_PROPERTIES = Set.of(
        "id",
        "jobType",
        "createdAt",
        "startedAt",
        "finishedAt",
        "jobStatus",
        "triggeredBy"
    );

    /**
     * Not instantiable — every member is static.
     */
    private JobSpecifications() {}

    /**
     * Rejects a sort on any property other than one of {@link #SORTABLE_PROPERTIES}.
     *
     * @param sort the requested sort order
     * @throws InvalidSortException if {@code sort} references a property outside {@link #SORTABLE_PROPERTIES}
     */
    public static void requireSortable(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                throw new InvalidSortException("Cannot sort by '" + order.getProperty() + "'");
            }
        }
    }

    /**
     * Combines one condition per criterion with {@code AND} into a single {@link Specification}. An empty list means "don't filter at all".
     *
     * @param criteria the filter conditions to apply
     * @return a specification restricted to every given criterion
     * @throws InvalidFilterException if any criterion names a field that isn't filterable, pairs a field with an operator it doesn't support, or
     *     gives a value that doesn't match what the operator expects
     */
    public static Specification<Job> filter(List<FilterCriteria> criteria) {
        return Specification.allOf(criteria.stream().map(JobSpecifications::toSpecification).toList());
    }

    /**
     * Dispatches a single criterion to the predicate builder for its field.
     *
     * @param criterion the criterion to build a specification for
     * @return the resulting specification
     * @throws InvalidFilterException if {@code criterion.field()} isn't filterable
     */
    private static Specification<Job> toSpecification(FilterCriteria criterion) {
        return switch (criterion.field()) {
            case "id" -> idFilter(criterion);
            case "jobType" -> enumFilter("jobType", JobType.class, criterion);
            case "jobStatus" -> enumFilter("jobStatus", JobStatus.class, criterion);
            case "createdAt" -> instantFilter("createdAt", criterion);
            case "startedAt" -> instantFilter("startedAt", criterion);
            case "finishedAt" -> instantFilter("finishedAt", criterion);
            case "scope" -> scopeFilter(criterion);
            default -> throw new InvalidFilterException("Cannot filter by '" + criterion.field() + "'");
        };
    }

    /**
     * Builds a predicate on {@code id}, supporting {@code =}, {@code !=}, {@code >}, {@code >=}, {@code <}, {@code <=}, {@code isEmpty},
     * {@code isNotEmpty}, and {@code isAnyOf}.
     *
     * @param criterion the criterion to build a predicate for
     * @return the resulting specification
     */
    private static Specification<Job> idFilter(FilterCriteria criterion) {
        String operator = criterion.operator();

        return (root, query, cb) -> {
            Path<Long> path = root.get("id");

            return switch (operator) {
                case "=" -> cb.equal(path, asLong(criterion));
                case "!=" -> cb.notEqual(path, asLong(criterion));
                case ">" -> cb.greaterThan(path, asLong(criterion));
                case ">=" -> cb.greaterThanOrEqualTo(path, asLong(criterion));
                case "<" -> cb.lessThan(path, asLong(criterion));
                case "<=" -> cb.lessThanOrEqualTo(path, asLong(criterion));
                case "isEmpty" -> cb.isNull(path);
                case "isNotEmpty" -> cb.isNotNull(path);
                case "isAnyOf" -> path.in(asLongList(criterion));
                default -> throw unsupportedOperator(criterion);
            };
        };
    }

    /**
     * Builds a predicate on an enum-valued single column ({@code jobType} or {@code jobStatus}), supporting {@code is}, {@code not}, and
     * {@code isAnyOf}.
     *
     * @param field the attribute name
     * @param type the enum type
     * @param criterion the criterion to build a predicate for
     * @param <E> the enum type
     * @return the resulting specification
     */
    private static <E extends Enum<E>> Specification<Job> enumFilter(String field, Class<E> type, FilterCriteria criterion) {
        String operator = criterion.operator();

        return (root, query, cb) -> {
            Path<E> path = root.get(field);

            return switch (operator) {
                case "is" -> cb.equal(path, asEnum(criterion, type));
                case "not" -> cb.notEqual(path, asEnum(criterion, type));
                case "isAnyOf" -> path.in(asEnumList(criterion, type));
                default -> throw unsupportedOperator(criterion);
            };
        };
    }

    /**
     * Builds a predicate on an {@link Instant} column, supporting {@code is}, {@code not}, {@code after}, {@code onOrAfter}, {@code before},
     * {@code onOrBefore}, {@code isEmpty}, and {@code isNotEmpty}.
     *
     * @param field the attribute name
     * @param criterion the criterion to build a predicate for
     * @return the resulting specification
     */
    private static Specification<Job> instantFilter(String field, FilterCriteria criterion) {
        String operator = criterion.operator();

        return (root, query, cb) -> {
            Path<Instant> path = root.get(field);

            return switch (operator) {
                case "is" -> cb.equal(path, asInstant(criterion));
                case "not" -> cb.notEqual(path, asInstant(criterion));
                case "after" -> cb.greaterThan(path, asInstant(criterion));
                case "onOrAfter" -> cb.greaterThanOrEqualTo(path, asInstant(criterion));
                case "before" -> cb.lessThan(path, asInstant(criterion));
                case "onOrBefore" -> cb.lessThanOrEqualTo(path, asInstant(criterion));
                case "isEmpty" -> cb.isNull(path);
                case "isNotEmpty" -> cb.isNotNull(path);
                default -> throw unsupportedOperator(criterion);
            };
        };
    }

    /**
     * Builds a predicate on {@code scope}, a one-to-many collection, supporting {@code equals}, {@code doesNotEqual}, {@code contains},
     * {@code doesNotContain}, {@code startsWith}, {@code endsWith}, {@code isEmpty}, {@code isNotEmpty}, and {@code isAnyOf}. Exact-match operators
     * use {@link jakarta.persistence.criteria.CriteriaBuilder#isMember} rather than a join, since joining the collection table fans a multi-value
     * job's row out across the result set — the same pagination-corrupting problem that sorting by {@code scope} has.
     *
     * @param criterion the criterion to build a predicate for
     * @return the resulting specification
     */
    private static Specification<Job> scopeFilter(FilterCriteria criterion) {
        String operator = criterion.operator();

        return switch (operator) {
            case "equals" -> (root, query, cb) -> cb.isMember(asString(criterion), scopePath(root));
            case "doesNotEqual" -> (root, query, cb) -> cb.isNotMember(asString(criterion), scopePath(root));
            case "isAnyOf" -> (root, query, cb) ->
                cb.or(asStringList(criterion).stream().map(value -> cb.isMember(value, scopePath(root))).toArray(Predicate[]::new));
            case "isEmpty" -> (root, query, cb) -> cb.isEmpty(scopePath(root));
            case "isNotEmpty" -> (root, query, cb) -> cb.isNotEmpty(scopePath(root));
            case "contains" -> scopeLike("%" + escapeLike(asString(criterion)) + "%");
            case "startsWith" -> scopeLike(escapeLike(asString(criterion)) + "%");
            case "endsWith" -> scopeLike("%" + escapeLike(asString(criterion)));
            case "doesNotContain" -> scopeNotLike("%" + escapeLike(asString(criterion)) + "%");
            default -> throw unsupportedOperator(criterion);
        };
    }

    /**
     * Matches jobs with at least one {@code scope} element matching {@code pattern}, joining the collection table and marking the query distinct
     * so a job can't appear more than once if several of its scope values match.
     *
     * @param pattern a SQL {@code LIKE} pattern, with {@code %}, {@code _}, and {@code \} already escaped where they appear literally
     * @return the resulting specification
     */
    private static Specification<Job> scopeLike(String pattern) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<Job, String> scopeJoin = root.join("scope");

            return cb.like(scopeJoin, pattern, LIKE_ESCAPE);
        };
    }

    /**
     * Matches jobs with no {@code scope} element matching {@code pattern}, via a correlated {@code NOT EXISTS} subquery rather than a join — a
     * join plus a negated {@code LIKE} would wrongly keep a job as soon as it has any element that doesn't match, even one that does.
     *
     * @param pattern a SQL {@code LIKE} pattern, with {@code %}, {@code _}, and {@code \} already escaped where they appear literally
     * @return the resulting specification
     */
    private static Specification<Job> scopeNotLike(String pattern) {
        return (root, query, cb) -> {
            Subquery<String> subquery = query.subquery(String.class);
            Root<Job> correlatedRoot = subquery.correlate(root);
            Join<Job, String> scopeJoin = correlatedRoot.join("scope");
            subquery.select(scopeJoin).where(cb.like(scopeJoin, pattern, LIKE_ESCAPE));

            return cb.not(cb.exists(subquery));
        };
    }

    /**
     * Returns a typed path to the {@code scope} collection attribute.
     *
     * @param root the query root
     * @return the resulting path
     */
    private static Path<List<String>> scopePath(Root<Job> root) {
        return root.get("scope");
    }

    /**
     * Escapes {@code %}, {@code _}, and {@code \} so a value containing them is matched literally rather than as SQL {@code LIKE} wildcards.
     *
     * @param value the raw value to escape
     * @return the escaped value, safe to embed in a {@code LIKE} pattern
     */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /**
     * Extracts {@code criterion.value()} as a string.
     *
     * @param criterion the criterion whose value to read
     * @return the value as a string
     * @throws InvalidFilterException if the criterion has no value
     */
    private static String asString(FilterCriteria criterion) {
        JsonNode value = criterion.value();

        if (value == null || value.isNull() || !value.isValueNode()) {
            throw new InvalidFilterException("Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires a value");
        }

        return value.asText();
    }

    /**
     * Extracts {@code criterion.value()} as a {@code long}.
     *
     * @param criterion the criterion whose value to read
     * @return the value as a {@code long}
     * @throws InvalidFilterException if the criterion has no value, or it isn't a valid number
     */
    private static long asLong(FilterCriteria criterion) {
        try {
            return Long.parseLong(asString(criterion));
        } catch (NumberFormatException e) {
            throw new InvalidFilterException(
                "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires a numeric value",
                e
            );
        }
    }

    /**
     * Extracts {@code criterion.value()} as an {@link Instant}.
     *
     * @param criterion the criterion whose value to read
     * @return the value as an {@link Instant}
     * @throws InvalidFilterException if the criterion has no value, or it isn't a valid ISO-8601 instant
     */
    private static Instant asInstant(FilterCriteria criterion) {
        try {
            return Instant.parse(asString(criterion));
        } catch (DateTimeParseException e) {
            throw new InvalidFilterException(
                "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires an ISO-8601 instant value",
                e
            );
        }
    }

    /**
     * Extracts {@code criterion.value()} as a value of enum type {@code type}.
     *
     * @param criterion the criterion whose value to read
     * @param type the enum type
     * @param <E> the enum type
     * @return the value as an {@code E}
     * @throws InvalidFilterException if the criterion has no value, or it isn't one of {@code type}'s constants
     */
    private static <E extends Enum<E>> E asEnum(FilterCriteria criterion, Class<E> type) {
        String text = asString(criterion);

        try {
            return Enum.valueOf(type, text);
        } catch (IllegalArgumentException e) {
            throw new InvalidFilterException(
                "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' has an invalid value '" + text + "'",
                e
            );
        }
    }

    /**
     * Extracts {@code criterion.value()} as a non-empty list of strings.
     *
     * @param criterion the criterion whose value to read
     * @return the value as a list of strings
     * @throws InvalidFilterException if the criterion's value isn't a non-empty JSON array
     */
    private static List<String> asStringList(FilterCriteria criterion) {
        JsonNode value = criterion.value();

        if (value == null || !value.isArray() || value.isEmpty()) {
            throw new InvalidFilterException(
                "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires a non-empty array value"
            );
        }

        List<String> values = new ArrayList<>();
        value.forEach(element -> values.add(element.asText()));

        return values;
    }

    /**
     * Extracts {@code criterion.value()} as a non-empty list of longs.
     *
     * @param criterion the criterion whose value to read
     * @return the value as a list of longs
     * @throws InvalidFilterException if the criterion's value isn't a non-empty JSON array, or any element isn't a valid number
     */
    private static List<Long> asLongList(FilterCriteria criterion) {
        List<Long> values = new ArrayList<>();

        for (String element : asStringList(criterion)) {
            try {
                values.add(Long.parseLong(element));
            } catch (NumberFormatException e) {
                throw new InvalidFilterException(
                    "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires numeric values",
                    e
                );
            }
        }

        return values;
    }

    /**
     * Extracts {@code criterion.value()} as a non-empty list of values of enum type {@code type}.
     *
     * @param criterion the criterion whose value to read
     * @param type the enum type
     * @param <E> the enum type
     * @return the value as a list of {@code E}
     * @throws InvalidFilterException if the criterion's value isn't a non-empty JSON array, or any element isn't one of {@code type}'s constants
     */
    private static <E extends Enum<E>> List<E> asEnumList(FilterCriteria criterion, Class<E> type) {
        List<E> values = new ArrayList<>();

        for (String element : asStringList(criterion)) {
            try {
                values.add(Enum.valueOf(type, element));
            } catch (IllegalArgumentException e) {
                throw new InvalidFilterException(
                    "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' has an invalid value '" + element + "'",
                    e
                );
            }
        }

        return values;
    }

    /**
     * Builds the exception thrown when a criterion's operator isn't one its field supports.
     *
     * @param criterion the rejected criterion
     * @return the resulting exception
     */
    private static InvalidFilterException unsupportedOperator(FilterCriteria criterion) {
        return new InvalidFilterException("Unsupported operator '" + criterion.operator() + "' for field '" + criterion.field() + "'");
    }
}
