package com.lakshya.chat.exception;

public class UnauthorizedConversationActionException extends RuntimeException {
    public UnauthorizedConversationActionException(String message) {
        super(message);
    }
}
