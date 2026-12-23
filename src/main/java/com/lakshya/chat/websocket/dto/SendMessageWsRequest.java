package com.lakshya.chat.websocket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageWsRequest(
        @NotBlank(message = "Message Content cannot be blank")
                @Size(max = 5000 , message = "Message Content cannot be of more than 5000 characters")
        String content
) {
}