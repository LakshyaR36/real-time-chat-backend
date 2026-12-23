package com.lakshya.chat.websocket;

import com.lakshya.chat.conversation.repository.ConversationMemberRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

@Component
public class StompAuthorizationInterceptor
        implements ChannelInterceptor {

    private final ConversationMemberRepository conversationMemberRepository;

    public StompAuthorizationInterceptor(
            ConversationMemberRepository conversationMemberRepository
    ) {
        this.conversationMemberRepository = conversationMemberRepository;
    }

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null) {
            return message;
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {

            System.out.println("STOMP SUBSCRIBE INTERCEPTED");

            String destination = accessor.getDestination();

            System.out.println(
                    "SUBSCRIBE DESTINATION = " + destination
            );

            if ("/user/queue/errors".equals(destination)
                    || "/user/queue/presence".equals(destination)
                    || "/user/queue/delivery".equals(destination)
                    || "/user/queue/read-receipts".equals(destination)
                    || "/user/queue/notifications".equals(destination)) {
                return message;
            }


            String prefix = "/topic/conversations/";

            if (destination == null ||
                    !destination.startsWith(prefix)) {

                throw new IllegalArgumentException(
                        "Invalid conversation subscription"
                );
            }

            String conversationIdText =
                    destination.substring(prefix.length());

            Long conversationId;

            try {
                conversationId =
                        Long.parseLong(conversationIdText);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Invalid conversation ID"
                );
            }

            System.out.println(
                    "SUBSCRIBE CONVERSATION ID = "
                            + conversationId
            );

            Principal principal = accessor.getUser();

            if (principal == null) {
                throw new IllegalArgumentException(
                        "Unauthenticated subscription"
                );
            }

            Long userId;

            try {
                userId = Long.parseLong(principal.getName());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Invalid user identity"
                );
            }

            System.out.println(
                    "SUBSCRIBE USER ID = " + userId
            );

            boolean isMember =
                    conversationMemberRepository
                            .existsByUserIdAndConversationId(
                                    userId,
                                    conversationId
                            );

            System.out.println(
                    "SUBSCRIPTION MEMBERSHIP = " + isMember
            );

            if (!isMember) {
                throw new IllegalArgumentException(
                        "User is not a member of this conversation"
                );
            }
        }

        return message;
    }
}