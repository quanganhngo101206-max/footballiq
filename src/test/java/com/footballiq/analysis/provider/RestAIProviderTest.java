package com.footballiq.analysis.provider;

import com.footballiq.analysis.provider.AIProvider.AIProviderException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

class RestAIProviderTest {

    @Test
    void generate_shouldFailClearlyWhenProviderIsNotConfigured() {
        RestAIProvider provider = new RestAIProvider("", "", "");

        AIProviderException exception = assertThrows(AIProviderException.class, () -> provider.generate("test prompt"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
    }

    @Test
    void generate_shouldSendCorrectRequestAndReturnContent() {
        // 1. Tạo RestClient.Builder để kiểm thử HTTP.
        RestClient.Builder builder = RestClient.builder();

        // 2. Gắn HTTP mock vào builder.
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // 3. Tạo provider với cấu hình giả lập.
        RestAIProvider provider = new RestAIProvider("https://ai.example.com", "test-api-key", "test-model", builder);

        server.expect(requestTo("https://ai.example.com/v1beta/openai/chat/completions")).andExpect(method(HttpMethod.POST)).andExpect(header("Authorization", "Bearer test-api-key")).andExpect(content().json("""
                {
                  "model": "test-model",
                  "temperature": 0.2,
                  "messages": [
                    {
                      "role": "system",
                      "content": "You are a careful football analyst. Return only valid JSON."
                    },
                    {
                      "role": "user",
                      "content": "Analyze this match"
                    }
                  ]
                }
                """)).andRespond(withSuccess("""
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"summary\\":\\"Test analysis\\"}"
                      }
                    }
                  ]
                }
                """, MediaType.APPLICATION_JSON));

        // 6. Gọi provider và kiểm tra kết quả.
        String result = provider.generate("Analyze this match");

        assertEquals("{\"summary\":\"Test analysis\"}", result);

        // 7. Xác nhận các request mong đợi đã được thực hiện.
        server.verify();
    }

    @Test
    void generate_shouldThrowBadGatewayWhenResponseStructureIsInvalid() {
        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestAIProvider provider = new RestAIProvider(
                "https://ai.example.com",
                "test-api-key",
                "test-model",
                builder
        );

        server.expect(requestTo(
                        "https://ai.example.com/v1beta/openai/chat/completions"))
                .andRespond(withSuccess("""
                    {
                      "choices": []
                    }
                    """, MediaType.APPLICATION_JSON));

        AIProviderException exception = assertThrows(
                AIProviderException.class,
                () -> provider.generate("Analyze this match")
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());

        server.verify();
    }

    @Test
    void generate_shouldThrowBadGatewayWhenProviderReturnsServerError() {
        RestClient.Builder builder = RestClient.builder();

        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        RestAIProvider provider = new RestAIProvider(
                "https://ai.example.com",
                "test-api-key",
                "test-model",
                builder
        );

        server.expect(requestTo(
                        "https://ai.example.com/v1beta/openai/chat/completions"))
                .andRespond(withServerError());

        AIProviderException exception = assertThrows(
                AIProviderException.class,
                () -> provider.generate("Analyze this match")
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());

        server.verify();
    }
}
