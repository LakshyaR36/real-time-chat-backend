package com.lakshya.chat.conversation.exception;

public class AlreadyConversationMemberException extends RuntimeException {
    public AlreadyConversationMemberException(String message) {
        super(message);
    }
}
