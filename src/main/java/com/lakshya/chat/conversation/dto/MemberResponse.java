package com.lakshya.chat.conversation.dto;

import com.lakshya.chat.conversation.entity.ConversationMember;
import com.lakshya.chat.conversation.entity.ConversationMemberRole;

public record MemberResponse(
        Long userId,
        Long conversationId,
        ConversationMemberRole role
) {
    public static MemberResponse from(ConversationMember conversationMember){
        return new MemberResponse(
                conversationMember.getUser().getId(),
                conversationMember.getId().getConversationId(),
                conversationMember.getRole()
        );
    }
}
