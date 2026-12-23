package com.lakshya.chat.conversation.dto;

import com.lakshya.chat.conversation.entity.Conversation;
import com.lakshya.chat.conversation.entity.ConversationType;

public record ConversationResponse(
        Long id,
        ConversationType conversationType
) {
    public static ConversationResponse from(Conversation conversation) {
        return new ConversationResponse(
                conversation.getId(),
                conversation.getType()
        );
    }
}
