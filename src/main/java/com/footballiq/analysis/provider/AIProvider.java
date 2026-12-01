package com.footballiq.analysis.provider;

import org.springframework.http.HttpStatus;

public interface AIProvider {

    /** Sends a backend-built prompt and returns the provider's message content. */
    String generate(String prompt);

    class AIProviderException extends RuntimeException {
        private final HttpStatus status;

        public AIProviderException(String message, HttpStatus status) {
            super(message);
            this.status = status;
        }

        public AIProviderException(String message, HttpStatus status, Throwable cause) {
            super(message, cause);
            this.status = status;
        }

        public HttpStatus getStatus() {
            return status;
        }
    }
}
