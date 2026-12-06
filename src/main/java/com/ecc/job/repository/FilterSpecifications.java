package com.ecc.job.repository;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.exception.InvalidFilterException;
import com.ecc.job.exception.InvalidSortException;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.JsonNode;

/**
 * Turns the {@code filter} and {@code sort} parameters of a list into a JPA {@link Specification} and checks the sort, for the fields an entity
 * declares as filterable and sortable. Each criterion of the filter is a field, an operator and a value; all criteria are combined with AND.
 * The operators depend on the kind of the field, see {@link Kind}.
 *
 * @param <T> the entity type
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class FilterSpecifications<T> {

    /**
     * The kind of a filterable field, which decides the operators it supports.
     */
    public enum Kind {
        /** Number: {@code = != > >= < <= isEmpty isNotEmpty isAnyOf}. */
        NUMBER,
        /** Text, compared ignoring case: {@code contains doesNotContain equals doesNotEqual startsWith endsWith isEmpty isNotEmpty isAnyOf}. */
        TEXT,
        /** Boolean: {@code is}. */
        BOOLEAN,
        /** Instant (ISO-8601): {@code is not after onOrAfter before onOrBefore isEmpty isNotEmpty}. */
        INSTANT,
        /** Enum constant: {@code is not isAnyOf}. */
        ENUM,
        /** Collection of texts (a scope): {@code equals doesNotEqual isAnyOf isEmpty isNotEmpty contains startsWith endsWith doesNotContain}. */
        TEXT_COLLECTION,
    }

    /**
     * A filterable field.
     *
     * @param kind the kind of the field
     * @param enumType the enum class of an {@link Kind#ENUM} field, else {@code null}
     */
    public record Field(Kind kind, Class<? extends Enum<?>> enumType) {
        /**
         * Creates a field that is not an enum.
         *
         * @param kind the kind of the field
         * @return the field
         */
        public static Field of(Kind kind) {
            return new Field(kind, null);
        }

        /**
         * Creates an enum field.
         *
         * @param enumType the enum class
         * @return the field
         */
        public static Field ofEnum(Class<? extends Enum<?>> enumType) {
            return new Field(Kind.ENUM, enumType);
        }
    }

    private static final char LIKE_ESCAPE = '\\';

    private final Map<String, Field> filterable;
    private final Set<String> sortable;

    /**
     * Creates the specifications of an entity.
     *
     * @param filterable the filterable fields by name (the entity's attribute names)
     * @param sortable the attributes a list can be sorted by; never a collection, whose join would fan rows out and break the paging
     */
    public FilterSpecifications(Map<String, Field> filterable, Set<String> sortable) {
        this.filterable = Map.copyOf(filterable);
        this.sortable = Set.copyOf(sortable);
    }

    /**
     * Rejects a sort on any attribute that is not sortable.
     *
     * @param sort the requested sort order
     * @throws InvalidSortException if {@code sort} references an attribute that is not sortable
     */
    public void requireSortable(Sort sort) {
        for (Sort.Order order : sort) {
            if (!sortable.contains(order.getProperty())) {
                throw new InvalidSortException("Cannot sort by '" + order.getProperty() + "'");
            }
        }
    }

    /**
     * Builds the specification matching every criterion.
     *
     * @param criteria the parsed criteria of the {@code filter} parameter
     * @return the conjunction of the criteria; matches everything when there are none
     * @throws InvalidFilterException if a criterion names a field that is not filterable, an operator its field does not support, or a value
     *     that does not fit the operator
     */
    public Specification<T> filter(List<FilterCriteria> criteria) {
        return Specification.allOf(criteria.stream().map(this::toSpecification).toList());
    }

    private Specification<T> toSpecification(FilterCriteria criterion) {
        Field field = filterable.get(criterion.field());

        if (field == null) {
            throw new InvalidFilterException("Cannot filter by '" + criterion.field() + "'");
        }

        return switch (field.kind()) {
            case NUMBER -> numberFilter(criterion);
            case TEXT -> textFilter(criterion);
            case BOOLEAN -> booleanFilter(criterion);
            case INSTANT -> instantFilter(criterion);
            case ENUM -> enumFilter(criterion, field.enumType());
            case TEXT_COLLECTION -> collectionFilter(criterion);
        };
    }

    private Specification<T> numberFilter(FilterCriteria criterion) {
        String operator = criterion.operator();

        return (root, query, cb) -> {
            Path<Long> path = root.get(criterion.field());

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

    private Specification<T> textFilter(FilterCriteria criterion) {
        String operator = criterion.operator();

        return (root, query, cb) -> {
            Expression<String> path = cb.lower(root.get(criterion.field()));

            return switch (operator) {
                case "contains" -> cb.like(path, "%" + escapeLike(lowerText(criterion)) + "%", LIKE_ESCAPE);
                case "doesNotContain" -> cb.notLike(path, "%" + escapeLike(lowerText(criterion)) + "%", LIKE_ESCAPE);
                case "equals" -> cb.equal(path, lowerText(criterion));
                case "doesNotEqual" -> cb.notEqual(path, lowerText(criterion));
                case "startsWith" -> cb.like(path, escapeLike(lowerText(criterion)) + "%", LIKE_ESCAPE);
                case "endsWith" -> cb.like(path, "%" + escapeLike(lowerText(criterion)), LIKE_ESCAPE);
                case "isEmpty" -> cb.or(cb.isNull(path), cb.equal(path, ""));
                case "isNotEmpty" -> cb.and(cb.isNotNull(path), cb.notEqual(path, ""));
                case "isAnyOf" -> path.in(
                    asStringList(criterion)
                        .stream()
                        .map(value -> value.toLowerCase(Locale.ROOT))
                        .toList()
                );
                default -> throw unsupportedOperator(criterion);
            };
        };
    }

    private Specification<T> booleanFilter(FilterCriteria criterion) {
        if (!"is".equals(criterion.operator())) {
            throw unsupportedOperator(criterion);
        }

        boolean value = asBoolean(criterion);

        return (root, query, cb) -> cb.equal(root.get(criterion.field()), value);
    }

    private Specification<T> instantFilter(FilterCriteria criterion) {
        String operator = criterion.operator();

        return (root, query, cb) -> {
            Path<Instant> path = root.get(criterion.field());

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

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private Specification<T> enumFilter(FilterCriteria criterion, Class<? extends Enum<?>> type) {
        String operator = criterion.operator();
        Class<Enum> enumType = (Class<Enum>) (Class) type;

        return (root, query, cb) -> {
            Path<Enum> path = root.get(criterion.field());

            return switch (operator) {
                case "is" -> cb.equal(path, asEnum(criterion, enumType));
                case "not" -> cb.notEqual(path, asEnum(criterion, enumType));
                case "isAnyOf" -> path.in(asEnumList(criterion, enumType));
                default -> throw unsupportedOperator(criterion);
            };
        };
    }

    private Specification<T> collectionFilter(FilterCriteria criterion) {
        String field = criterion.field();

        return switch (criterion.operator()) {
            case "equals" -> (root, query, cb) -> cb.isMember(asString(criterion), collectionPath(root, field));
            case "doesNotEqual" -> (root, query, cb) -> cb.isNotMember(asString(criterion), collectionPath(root, field));
            case "isAnyOf" -> (root, query, cb) ->
                cb.or(
                    asStringList(criterion)
                        .stream()
                        .map(value -> cb.isMember(value, collectionPath(root, field)))
                        .toArray(Predicate[]::new)
                );
            case "isEmpty" -> (root, query, cb) -> cb.isEmpty(collectionPath(root, field));
            case "isNotEmpty" -> (root, query, cb) -> cb.isNotEmpty(collectionPath(root, field));
            case "contains" -> collectionLike(field, "%" + escapeLike(asString(criterion)) + "%");
            case "startsWith" -> collectionLike(field, escapeLike(asString(criterion)) + "%");
            case "endsWith" -> collectionLike(field, "%" + escapeLike(asString(criterion)));
            case "doesNotContain" -> collectionNotLike(field, "%" + escapeLike(asString(criterion)) + "%");
            default -> throw unsupportedOperator(criterion);
        };
    }

    private Specification<T> collectionLike(String field, String pattern) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<T, String> join = root.join(field);

            return cb.like(join, pattern, LIKE_ESCAPE);
        };
    }

    private Specification<T> collectionNotLike(String field, String pattern) {
        return (root, query, cb) -> {
            Subquery<String> subquery = query.subquery(String.class);
            Root<T> correlatedRoot = subquery.correlate(root);
            Join<T, String> join = correlatedRoot.join(field);
            subquery.select(join).where(cb.like(join, pattern, LIKE_ESCAPE));

            return cb.not(cb.exists(subquery));
        };
    }

    private static <T> Path<List<String>> collectionPath(Root<T> root, String field) {
        return root.get(field);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String lowerText(FilterCriteria criterion) {
        return asString(criterion).toLowerCase(Locale.ROOT);
    }

    private static String asString(FilterCriteria criterion) {
        JsonNode value = criterion.value();

        if (value == null || value.isNull() || !value.isValueNode()) {
            throw new InvalidFilterException("Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires a value");
        }

        return value.asText();
    }

    private static boolean asBoolean(FilterCriteria criterion) {
        String text = asString(criterion);

        if (!"true".equalsIgnoreCase(text) && !"false".equalsIgnoreCase(text)) {
            throw new InvalidFilterException("Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires true or false");
        }

        return Boolean.parseBoolean(text);
    }

    private static long asLong(FilterCriteria criterion) {
        try {
            return Long.parseLong(asString(criterion));
        } catch (NumberFormatException e) {
            throw new InvalidFilterException("Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires a numeric value", e);
        }
    }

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

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static Enum asEnum(FilterCriteria criterion, Class<Enum> type) {
        return toEnum(criterion, type, asString(criterion));
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static Enum toEnum(FilterCriteria criterion, Class<Enum> type, String text) {
        try {
            return Enum.valueOf(type, text);
        } catch (IllegalArgumentException e) {
            throw new InvalidFilterException(
                "Operator '" + criterion.operator() + "' on '" + criterion.field() + "' has an invalid value '" + text + "'",
                e
            );
        }
    }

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

    private static List<Long> asLongList(FilterCriteria criterion) {
        List<Long> values = new ArrayList<>();

        for (String element : asStringList(criterion)) {
            try {
                values.add(Long.parseLong(element));
            } catch (NumberFormatException e) {
                throw new InvalidFilterException("Operator '" + criterion.operator() + "' on '" + criterion.field() + "' requires numeric values", e);
            }
        }

        return values;
    }

    @SuppressWarnings("rawtypes")
    private static List<Enum> asEnumList(FilterCriteria criterion, Class<Enum> type) {
        return asStringList(criterion)
            .stream()
            .map(text -> toEnum(criterion, type, text))
            .toList();
    }

    private static InvalidFilterException unsupportedOperator(FilterCriteria criterion) {
        return new InvalidFilterException("Unsupported operator '" + criterion.operator() + "' for field '" + criterion.field() + "'");
    }
}
