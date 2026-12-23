package com.lakshya.chat.conversation.repository;

import com.lakshya.chat.conversation.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<Attachment , Long> {

}
