package com.lakshya.chat.exception;

public record ValidationError(
        String field,
        String message
) {
}