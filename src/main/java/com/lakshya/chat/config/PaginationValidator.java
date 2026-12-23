package com.lakshya.chat.config;

import org.springframework.stereotype.Component;

@Component
public class PaginationValidator {
    public void validate(Integer page, Integer size) {

        if (page != null && page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size != null && (size < 1 || size > 100)) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }
    }
}