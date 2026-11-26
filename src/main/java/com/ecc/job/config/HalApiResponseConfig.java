package com.ecc.job.config;

import com.ecc.job.dto.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Configuration;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.config.WebConverters;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.json.JsonMapper;

/**
 * Renders {@link ApiResponse} with Spring HATEOAS's HAL mapper, so a {@link RepresentationModel} wrapped in its {@code data} keeps its HAL shape
 * ({@code _embedded}, {@code _links}) instead of Jackson's default ({@code content}, {@code links}). Spring HATEOAS registers its HAL mapper on the
 * JSON converter only for {@link RepresentationModel} types, and {@link ApiResponse} is a plain record, so without this every response would be
 * written with the plain JSON mapper.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Configuration
public class HalApiResponseConfig implements WebMvcConfigurer {

    private final WebConverters hypermediaConverters;

    /**
     * Creates a new configuration backed by Spring HATEOAS's hypermedia converters.
     *
     * @param hypermediaConverters registers Spring HATEOAS's hypermedia mappers on the JSON converter
     */
    public HalApiResponseConfig(WebConverters hypermediaConverters) {
        this.hypermediaConverters = hypermediaConverters;
    }

    /**
     * Registers the mappers Spring HATEOAS uses for {@link RepresentationModel} on the JSON converter for {@link ApiResponse} too. Spring HATEOAS's
     * own registration is applied first (it's idempotent), so this works regardless of the order the {@link WebMvcConfigurer}s run in.
     *
     * @param converters the converters configured so far
     * @throws IllegalStateException if no JSON converter carries Spring HATEOAS's HAL mapper, since responses would then silently lose their HAL
     *     shape
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        hypermediaConverters.augmentServer(converters);

        JacksonJsonHttpMessageConverter jsonConverter = converters
            .stream()
            .filter(JacksonJsonHttpMessageConverter.class::isInstance)
            .map(JacksonJsonHttpMessageConverter.class::cast)
            .filter(converter -> converter.getMappersForType(RepresentationModel.class).containsKey(MediaTypes.HAL_JSON))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No JSON message converter carries Spring HATEOAS's HAL mapper"));

        Map<MediaType, JsonMapper> hypermediaMappers = jsonConverter.getMappersForType(RepresentationModel.class);

        jsonConverter.registerMappersForType(ApiResponse.class, mappers -> mappers.putAll(hypermediaMappers));
    }
}
