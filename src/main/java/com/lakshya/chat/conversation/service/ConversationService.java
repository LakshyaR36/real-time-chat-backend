package com.lakshya.chat.conversation.service;

import com.lakshya.chat.auth.security.CurrentUserService;
import com.lakshya.chat.conversation.entity.Conversation;
import com.lakshya.chat.conversation.entity.ConversationMember;
import com.lakshya.chat.conversation.entity.ConversationMemberRole;
import com.lakshya.chat.conversation.entity.ConversationType;
import com.lakshya.chat.conversation.exception.AlreadyConversationMemberException;
import com.lakshya.chat.conversation.exception.ConversationNotFoundException;
import com.lakshya.chat.conversation.exception.NotConversationMemberException;
import com.lakshya.chat.conversation.repository.ConversationMemberRepository;
import com.lakshya.chat.conversation.repository.ConversationRepository;
import com.lakshya.chat.exception.UnauthorizedConversationActionException;
import com.lakshya.chat.user.entity.User;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ConversationService {

    private final ConversationMemberRepository conversationMemberRepository;
    private final ConversationRepository conversationRepository;
    private final CurrentUserService currentUserService;

    public ConversationService(
            ConversationMemberRepository conversationMemberRepository,
            ConversationRepository conversationRepository,
            CurrentUserService currentUserService
    ) {
        this.conversationRepository = conversationRepository;
        this.conversationMemberRepository = conversationMemberRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public Conversation createConversation(User user2) {

        User requester = currentUserService.getCurrentUser();

        // Check if a private conversation already exists
        Optional<Conversation> existingConversation =
                conversationMemberRepository
                        .findPrivateConversationBetweenUsers(
                                requester.getId(),
                                user2.getId()
                        );

        if (existingConversation.isPresent()) {
            return existingConversation.get();
        }

        // Create conversation
        Conversation conversation = new Conversation();
        conversation.setType(ConversationType.PRIVATE);

        conversation = conversationRepository.save(conversation);

        // Add requester as ADMIN
        ConversationMember member1 = new ConversationMember();

        member1.setUser(requester);
        member1.setConversation(conversation);
        member1.setRole(ConversationMemberRole.ADMIN);
        member1.setJoinedAt(LocalDateTime.now());

        // Add second user as MEMBER
        ConversationMember member2 = new ConversationMember();

        member2.setUser(user2);
        member2.setConversation(conversation);
        member2.setRole(ConversationMemberRole.MEMBER);
        member2.setJoinedAt(LocalDateTime.now());

        conversationMemberRepository.save(member1);
        conversationMemberRepository.save(member2);

        return conversation;
    }

    @Transactional
    public void addMember(User userToAdd, Long conversationId) {

        User requester = currentUserService.getCurrentUser();

        // Check conversation exists
        Conversation conversation =
                conversationRepository
                        .findById(conversationId)
                        .orElseThrow(() ->
                                new ConversationNotFoundException(
                                        "Conversation Not Found: " + conversationId
                                )
                        );

        // Check requester is a member
        ConversationMember requesterMember =
                conversationMemberRepository
                        .findByUserIdAndConversationId(
                                requester.getId(),
                                conversationId
                        )
                        .orElseThrow(() ->
                                new NotConversationMemberException(
                                        "User is not a member of this conversation"
                                )
                        );

        // Only admins can add members
        if (requesterMember.getRole() != ConversationMemberRole.ADMIN) {
            throw new UnauthorizedConversationActionException(
                    "Only admins can add members"
            );
        }

        // Check target isn't already a member
        boolean isMember =
                conversationMemberRepository
                        .existsByUserIdAndConversationId(
                                userToAdd.getId(),
                                conversationId
                        );

        if (isMember) {
            throw new AlreadyConversationMemberException(
                    "User is already a part of this conversation"
            );
        }

        // Create membership
        ConversationMember member = new ConversationMember();

        member.setUser(userToAdd);
        member.setConversation(conversation);
        member.setRole(ConversationMemberRole.MEMBER);
        member.setJoinedAt(LocalDateTime.now());

        conversationMemberRepository.save(member);
    }

    @Transactional
    public void removeMember(User target, Long conversationId) {

        User requester = currentUserService.getCurrentUser();

        // Check conversation exists
        conversationRepository
                .findById(conversationId)
                .orElseThrow(() ->
                        new ConversationNotFoundException(
                                "Conversation Not Found: " + conversationId
                        )
                );

        // Check requester is a member
        ConversationMember requesterMember =
                conversationMemberRepository
                        .findByUserIdAndConversationId(
                                requester.getId(),
                                conversationId
                        )
                        .orElseThrow(() ->
                                new NotConversationMemberException(
                                        "Requester is not a member of this conversation"
                                )
                        );

        // Only admins can remove members
        if (requesterMember.getRole() != ConversationMemberRole.ADMIN) {
            throw new UnauthorizedConversationActionException(
                    "Only admins can remove members"
            );
        }

        // Find target membership
        ConversationMember targetMember =
                conversationMemberRepository
                        .findByUserIdAndConversationId(
                                target.getId(),
                                conversationId
                        )
                        .orElseThrow(() ->
                                new NotConversationMemberException(
                                        "Target member is not a member of this conversation"
                                )
                        );

        conversationMemberRepository.delete(targetMember);
    }

    public List<ConversationMember> getMembers(Long conversationId) {

        // Check conversation exists
        conversationRepository
                .findById(conversationId)
                .orElseThrow(() ->
                        new ConversationNotFoundException(
                                "Conversation Not Found: " + conversationId
                        )
                );

        // Check requester is a member
        verifyMembership(conversationId);

        return conversationMemberRepository
                .findByConversationId(conversationId);
    }

    public Conversation getConversation(Long conversationId) {

        Conversation conversation =
                conversationRepository
                        .findById(conversationId)
                        .orElseThrow(() ->
                                new ConversationNotFoundException(
                                        "Conversation Not Found: " + conversationId
                                )
                        );

        // Check requester is a member
        verifyMembership(conversationId);

        return conversation;
    }

    private void verifyMembership(Long conversationId) {

        User requester = currentUserService.getCurrentUser();

        conversationMemberRepository
                .findByUserIdAndConversationId(
                        requester.getId(),
                        conversationId
                )
                .orElseThrow(() ->
                        new NotConversationMemberException(
                                "User is not a member of this conversation"
                        )
                );
    }
}