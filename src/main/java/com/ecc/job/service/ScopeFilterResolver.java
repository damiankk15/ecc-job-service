package com.ecc.job.service;

import com.ecc.job.client.CompanyCatalogClient;
import com.ecc.job.dto.FilterCriteria;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;

@Component
public class ScopeFilterResolver {

    private static final Set<String> POSITIVE_FUZZY = Set.of("equals", "contains", "startsWith", "endsWith");
    private static final Set<String> NEGATIVE_FUZZY = Set.of("doesNotEqual", "doesNotContain");

    private final CompanyCatalogClient companyCatalogClient;
    private final ObjectMapper objectMapper;

    public ScopeFilterResolver(CompanyCatalogClient companyCatalogClient, ObjectMapper objectMapper) {
        this.companyCatalogClient = companyCatalogClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Replaces any scope FilterCriteria that use fuzzy operators (contains, startsWith, etc.) with
     * code-based equivalents resolved via the company catalog. Non-scope criteria pass through unchanged.
     * Falls back to the original criterion if the catalog is unreachable or returns no matches.
     */
    public List<FilterCriteria> resolve(List<FilterCriteria> criteria) {
        List<FilterCriteria> result = new ArrayList<>();
        for (FilterCriteria criterion : criteria) {
            if ("scope".equals(criterion.field())) {
                result.addAll(resolveScopeCriterion(criterion));
            } else {
                result.add(criterion);
            }
        }
        return result;
    }

    private List<FilterCriteria> resolveScopeCriterion(FilterCriteria criterion) {
        String operator = criterion.operator();

        if (!POSITIVE_FUZZY.contains(operator) && !NEGATIVE_FUZZY.contains(operator)) {
            return List.of(criterion);
        }

        String value = criterion.value() != null ? criterion.value().asText() : "";
        String resolveOperator = switch (operator) {
            case "doesNotEqual" -> "equals";
            case "doesNotContain" -> "contains";
            default -> operator;
        };

        Set<String> codes = companyCatalogClient.resolveScopeCodes(resolveOperator, value);

        if (codes.isEmpty()) {
            return List.of(criterion);
        }

        if (NEGATIVE_FUZZY.contains(operator)) {
            // doesNotContain/doesNotEqual → multiple doesNotEqual with AND semantics
            return codes.stream()
                    .map(code -> new FilterCriteria("scope", "doesNotEqual", objectMapper.getNodeFactory().textNode(code)))
                    .toList();
        }

        ArrayNode codesArray = objectMapper.createArrayNode();
        codes.forEach(codesArray::add);
        return List.of(new FilterCriteria("scope", "isAnyOf", codesArray));
    }
}
