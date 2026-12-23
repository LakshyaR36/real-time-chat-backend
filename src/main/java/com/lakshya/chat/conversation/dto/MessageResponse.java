package com.lakshya.chat.conversation.dto;

import com.lakshya.chat.conversation.entity.Message;

import java.time.LocalDateTime;

public record MessageResponse(
        Long id,
        Long senderId,
        String content,
        Long conversationId,
        LocalDateTime createdAt
) {
    public static MessageResponse from(Message message){
        return new MessageResponse(
          message.getId(),
          message.getSender().getId(),
                message.getContent(),
                message.getConversation().getId(),
                message.getCreatedAt()

        );
    }
}