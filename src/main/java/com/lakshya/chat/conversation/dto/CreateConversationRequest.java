package com.lakshya.chat.conversation.dto;
import jakarta.validation.constraints.NotNull;
public record CreateConversationRequest(

        @NotNull
        Long userId

) {
}
