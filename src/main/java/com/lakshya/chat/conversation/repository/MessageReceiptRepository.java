
package com.lakshya.chat.conversation.repository;

import com.lakshya.chat.conversation.entity.MessageReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MessageReceiptRepository
        extends JpaRepository<MessageReceipt, Long> {
    Optional<MessageReceipt> findByMessageIdAndRecipientId(Long messageId , Long recipientId);
    List<MessageReceipt> findByMessageId(Long messageId);
}
