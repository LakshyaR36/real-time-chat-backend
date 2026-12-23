package com.lakshya.chat.conversation.repository;

import com.lakshya.chat.conversation.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Page<Message> findByConversationId(
            Long conversationId,
            Pageable pageable
    );
    Page<Message> searchByConversationIdAndContentContainingIgnoreCase(
            Long conversationId,
            String query,
            Pageable pageable
    );
}