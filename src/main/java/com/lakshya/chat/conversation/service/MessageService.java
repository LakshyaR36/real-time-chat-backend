package com.lakshya.chat.conversation.service;

import com.lakshya.chat.auth.security.CurrentUserService;
import com.lakshya.chat.conversation.entity.*;
import com.lakshya.chat.conversation.exception.ConversationNotFoundException;
import com.lakshya.chat.conversation.exception.NotConversationMemberException;
import com.lakshya.chat.conversation.repository.ConversationMemberRepository;
import com.lakshya.chat.conversation.repository.ConversationRepository;
import com.lakshya.chat.conversation.repository.MessageReceiptRepository;
import com.lakshya.chat.conversation.repository.MessageRepository;
import com.lakshya.chat.notification.event.MessageCreatedEvent;
import com.lakshya.chat.user.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MessageService {
    private static final Logger logger =
            LoggerFactory.getLogger(MessageService.class);
    private final MessageRepository messageRepository;
    private final ConversationMemberRepository conversationMemberRepository;
    private final ConversationRepository conversationRepository;
    private final CurrentUserService currentUserService;
    private final MessageReceiptRepository messageReceiptRepository;
    private final ApplicationEventPublisher applicationEventPublisher;
    public MessageService(
            MessageRepository messageRepository,
            ConversationMemberRepository conversationMemberRepository,
            ConversationRepository conversationRepository,
            CurrentUserService currentUserService,
            MessageReceiptRepository messageReceiptRepository,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        this.messageRepository = messageRepository;
        this.conversationMemberRepository = conversationMemberRepository;
        this.conversationRepository = conversationRepository;
        this.currentUserService = currentUserService;
        this.messageReceiptRepository =messageReceiptRepository;
        this.applicationEventPublisher = applicationEventPublisher;
    }
    @Transactional
    public Message sendMessage(Long conversationId, String content) {
        User requester = currentUserService.getCurrentUser();

        return sendMessage(conversationId, content, requester);
    }
    @Transactional
    public Message sendMessage(
            Long conversationId,
            String content,
            User requester
    ) {
        logger.debug(
                "Processing message request for conversation {} by user {}",
                conversationId,
                requester.getId()
        );
        Conversation conversation = conversationRepository
                .findById(conversationId)
                .orElseThrow(() ->
                        new ConversationNotFoundException(
                                "Conversation not found: " + conversationId
                        )
                );

        boolean isMember =
                conversationMemberRepository.existsByUserIdAndConversationId(
                        requester.getId(),
                        conversationId
                );

        if (!isMember) {
            throw new NotConversationMemberException(
                    "User is not a member of this conversation"
            );
        }
        Message message = new Message();
        message.setSender(requester);
        message.setConversation(conversation);
        message.setContent(content);
        Message savedMessage = messageRepository.save(message);
        logger.info(
                "Message {} successfully sent in conversation {} by user {}",
                savedMessage.getId(),
                conversationId,
                requester.getId()
        );
        List<ConversationMember> members =
                conversationMemberRepository.findByConversationId(conversationId);
        List<MessageReceipt> receipts = new ArrayList<>();
        for (ConversationMember member : members) {
            User recipient = member.getUser();
            if (recipient.getId().equals(requester.getId())) {
                continue;
            }
            MessageReceipt receipt = new MessageReceipt();
            receipt.setMessage(savedMessage);
            receipt.setRecipient(recipient);
            receipt.setStatus(MessageStatus.SENT);
            receipt.setDeliveredAt(null);
            receipts.add(receipt);
        }
        messageReceiptRepository.saveAll(receipts);
        applicationEventPublisher.publishEvent(
                new MessageCreatedEvent(savedMessage.getId())
        );
        return savedMessage;
    }
    @Transactional(readOnly = true)
    public Page<Message> getMessages(Long conversationId, Pageable page){
        conversationRepository.findById(conversationId).orElseThrow(()->
                new ConversationNotFoundException("Conversation not found: "+conversationId));
        User requester = currentUserService.getCurrentUser();
        boolean isMember = conversationMemberRepository.existsByUserIdAndConversationId(
                requester.getId(), conversationId
        );
        if(!isMember){
            throw new NotConversationMemberException("User is not a member of this conversation");
        }
        return messageRepository.findByConversationId(conversationId, page);
    }
    @Transactional
    public MessageReceipt acknowledgeDelivery(Long messageId, User requester){
        MessageReceipt receipt = messageReceiptRepository
                .findByMessageIdAndRecipientId(messageId, requester.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Receipt not found for this message and recipient"
                        )
                );
        if(receipt.getStatus()==MessageStatus.SENT){
            receipt.setStatus(MessageStatus.DELIVERED);
            receipt.setDeliveredAt(LocalDateTime.now());
            return messageReceiptRepository.save(receipt);
        }
        return receipt;
    }
    @Transactional
    public MessageReceipt acknowledgeRead(Long messageId, User requester){
        MessageReceipt receipt = messageReceiptRepository.findByMessageIdAndRecipientId(
                messageId , requester.getId()
        ).orElseThrow(()->new IllegalArgumentException(
                "Receiept not found for this message and recipient"
        ));
        if(receipt.getStatus()!=MessageStatus.READ){
            receipt.setStatus(MessageStatus.READ);
            receipt.setReadAt(LocalDateTime.now());
            return messageReceiptRepository.save(receipt);
        }
        return receipt;
    }
    @Transactional(readOnly = true)
    public Page<Message> searchMessages(
            Long conversationId,
            String query,
            Pageable pageable
    ) {
        conversationRepository.findById(conversationId).orElseThrow(()->
                new ConversationNotFoundException("Conversation not found: "+conversationId));
        User requester = currentUserService.getCurrentUser();
        boolean isMember = conversationMemberRepository.existsByUserIdAndConversationId(
                requester.getId(),
                conversationId
        );
        if(!isMember){
            throw new NotConversationMemberException(
                    "User is not a member of this conversation"
            );
        }
        return messageRepository
                .searchByConversationIdAndContentContainingIgnoreCase(
                        conversationId,
                        query,
                        pageable
                );
    }
}
