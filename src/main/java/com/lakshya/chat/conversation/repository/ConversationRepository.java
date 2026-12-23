package com.lakshya.chat.conversation.repository;

import com.lakshya.chat.conversation.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository
        extends JpaRepository<Conversation, Long>{

}