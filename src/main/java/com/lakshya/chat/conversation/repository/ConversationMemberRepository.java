package com.lakshya.chat.conversation.repository;

import com.lakshya.chat.conversation.entity.Conversation;
import com.lakshya.chat.conversation.entity.ConversationMember;
import com.lakshya.chat.conversation.entity.ConversationMemberId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationMemberRepository
        extends JpaRepository<ConversationMember, ConversationMemberId> {

    boolean existsByUserIdAndConversationId(
            Long userId,
            Long conversationId
    );

    Optional<ConversationMember> findByUserIdAndConversationId(
            Long userId,
            Long conversationId
    );

    @Query("""
        SELECT cm1.conversation
        FROM ConversationMember cm1
        JOIN ConversationMember cm2
            ON cm1.conversation = cm2.conversation
        WHERE cm1.user.id = :user1Id
          AND cm2.user.id = :user2Id
    """)
    Optional<Conversation> findConversationBetweenUsers(
            Long user1Id,
            Long user2Id
    );
    @Query("""
    SELECT cm1.conversation
    FROM ConversationMember cm1
    JOIN ConversationMember cm2
        ON cm1.conversation = cm2.conversation
    WHERE cm1.user.id = :user1Id
      AND cm2.user.id = :user2Id
      AND cm1.conversation.type = com.lakshya.chat.conversation.entity.ConversationType.PRIVATE
""")
    Optional<Conversation> findPrivateConversationBetweenUsers(
            @Param("user1Id") Long user1Id,
            @Param("user2Id") Long user2Id
    );
    List<ConversationMember> findByConversationId(Long conversationId);
    List<ConversationMember> findByUserId(Long userId);
}