package com.lakshya.chat.conversation.exception;

public class NotConversationMemberException extends RuntimeException{
    public NotConversationMemberException(String message){
        super(message);
    }
}
