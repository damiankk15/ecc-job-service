package com.ecc.job.client;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Component
public class CompanyCatalogClient {

    private static final Logger log = LoggerFactory.getLogger(CompanyCatalogClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public CompanyCatalogClient(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${company.service.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl;
    }

    /**
     * Returns all market/company symbols that match the given scopeSearch operator and value.
     * Returns an empty set if the company catalog is unreachable or returns no results.
     */
    public Set<String> resolveScopeCodes(String operator, String value) {
        try {
            String filterJson = buildFilterJson(operator, value);
            Set<String> codes = new LinkedHashSet<>();
            codes.addAll(fetchSymbols("/api/markets", filterJson, "marketSymbol", 100));
            codes.addAll(fetchSymbols("/api/companies", filterJson, "companySymbol", 1000));
            return codes;
        } catch (Exception e) {
            log.warn("Scope code resolution failed for operator='{}' value='{}': {}", operator, value, e.getMessage());
            return Set.of();
        }
    }

    private String buildFilterJson(String operator, String value) {
        ArrayNode filterArray = objectMapper.createArrayNode();
        ObjectNode criterion = objectMapper.createObjectNode();
        criterion.put("field", "scopeSearch");
        criterion.put("operator", operator);
        criterion.put("value", value);
        filterArray.add(criterion);
        return objectMapper.writeValueAsString(filterArray);
    }

    private Set<String> fetchSymbols(String path, String filterJson, String symbolField, int pageSize) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + path)
                .queryParam("filter", filterJson)
                .queryParam("page", 0)
                .queryParam("size", pageSize)
                .build()
                .encode()
                .toUri();

        String body = restTemplate.getForObject(uri, String.class);
        if (body == null) return Set.of();

        JsonNode items = objectMapper.readTree(body).path("data").path("_embedded").path("items");
        if (!items.isArray()) return Set.of();

        Set<String> symbols = new LinkedHashSet<>();
        items.forEach(item -> {
            JsonNode symbolNode = item.get(symbolField);
            if (symbolNode != null && !symbolNode.isNull()) {
                symbols.add(symbolNode.asText());
            }
        });
        return symbols;
    }
}
