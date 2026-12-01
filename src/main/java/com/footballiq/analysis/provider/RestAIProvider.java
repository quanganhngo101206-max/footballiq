package com.footballiq.analysis.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Profile("analysis")
@Component
public class RestAIProvider implements AIProvider {

    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    private static final Logger log = LoggerFactory.getLogger(RestAIProvider.class);

    @Autowired
    public RestAIProvider(
            @Value("${ai.base-url:}") String baseUrl,
            @Value("${ai.api-key:}") String apiKey,
            @Value("${ai.model:}") String model
    ) {
        this(baseUrl, apiKey, model, createRestClientBuilder());
    }

    // Constructor phụ dành cho kiểm thử HTTP.
    RestAIProvider(
            String baseUrl,
            String apiKey,
            String model,
            RestClient.Builder builder
    ) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;

        if (baseUrl != null && !baseUrl.isBlank()) {
            builder.baseUrl(baseUrl);
        }

        this.restClient = builder.build();
    }

    private static RestClient.Builder createRestClientBuilder() {
        var requestFactory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(120));

        return RestClient.builder().requestFactory(requestFactory);
    }

    @Override
    public String generate(String prompt) {
        if (baseUrl == null || baseUrl.isBlank()
                || apiKey == null || apiKey.isBlank()
                || model == null || model.isBlank()) {
            throw new AIProviderException("AI provider is not configured", HttpStatus.SERVICE_UNAVAILABLE);
        }

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are a careful football analyst. Return only valid JSON."),
                        Map.of("role", "user", "content", prompt)
                )
        );

        try {
            Map<?, ?> response = restClient.post()
                    .uri("/v1beta/openai/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                throw new AIProviderException("AI provider returned an empty response", HttpStatus.BAD_GATEWAY);
            }

            Object choicesValue = response.get("choices");
            if (!(choicesValue instanceof List<?> choices) || choices.isEmpty()
                    || !(choices.get(0) instanceof Map<?, ?> choice)
                    || !(choice.get("message") instanceof Map<?, ?> message)
                    || !(message.get("content") instanceof String content)
                    || content.isBlank()) {
                throw new AIProviderException("AI provider returned an unexpected response structure", HttpStatus.BAD_GATEWAY);
            }

            return content;
        } catch (AIProviderException exception) {
            throw exception;
        } catch (RestClientException exception) {
            log.error("AI provider request failed: {}", exception.getMessage(), exception);
            throw new AIProviderException("AI provider request failed", HttpStatus.BAD_GATEWAY, exception);
        }
    }

}
