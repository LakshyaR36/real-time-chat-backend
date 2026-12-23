package com.lakshya.chat.websocket;

import com.lakshya.chat.conversation.entity.ConversationMember;
import com.lakshya.chat.conversation.repository.ConversationMemberRepository;
import com.lakshya.chat.websocket.dto.PresenceResponse;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class PresenceEventListener {
    private final PresenceService presenceService;
    private final ConversationMemberRepository conversationMemberRepository;
    private final SimpMessagingTemplate messagingTemplate;
    public PresenceEventListener(PresenceService presenceService , ConversationMemberRepository conversationMemberRepository,SimpMessagingTemplate messagingTemplate){
        this.presenceService = presenceService;
        this.conversationMemberRepository = conversationMemberRepository;
        this.messagingTemplate = messagingTemplate;
    }
    private void broadcastPresence(Long userId, String status) {
        Set<Long> recipientIds = getPresenceRecipients(userId);
        PresenceResponse response =
                new PresenceResponse(userId, status);
        for (Long recipientId : recipientIds) {
            messagingTemplate.convertAndSendToUser(
                    recipientId.toString(),
                    "/queue/presence",
                    response
            );
        }
    }
    private Set<Long> getPresenceRecipients(Long userId) {
        Set<Long> recipientIds = new HashSet<>();
        List<ConversationMember> memberships =
                conversationMemberRepository.findByUserId(userId);
        for (ConversationMember membership : memberships) {
            Long conversationId =
                    membership.getConversation().getId();
            List<ConversationMember> members =
                    conversationMemberRepository
                            .findByConversationId(conversationId);
            for (ConversationMember member : members) {
                Long memberUserId =
                        member.getUser().getId();
                if (!memberUserId.equals(userId)) {
                    recipientIds.add(memberUserId);
                }
            }
        }
        return recipientIds;
    }
    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor =
                StompHeaderAccessor.wrap(event.getMessage());
        Principal principal = accessor.getUser();
        if (principal == null) {
            return;
        }
        String sessionId = accessor.getSessionId();
        Long userId = Long.parseLong(principal.getName());
        boolean becameOnline =
                presenceService.addSession(userId, sessionId);
        if (becameOnline) {
            broadcastPresence(userId, "ONLINE");
        }
    }
    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        Long userId = presenceService.getUserId(sessionId);
        if (userId == null) {
            return;
        }
        boolean becameOffline =
                presenceService.removeSession(userId, sessionId);
        if (becameOffline) {
            broadcastPresence(userId, "OFFLINE");
        }
    }
}
