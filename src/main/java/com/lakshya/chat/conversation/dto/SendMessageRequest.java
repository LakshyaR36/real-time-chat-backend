package com.lakshya.chat.conversation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotBlank(message = "Message Content cannot be Blank")
                @Size(max = 5000 , message = "Message Cannot exceed 5000 characters")
        String content
) {
}