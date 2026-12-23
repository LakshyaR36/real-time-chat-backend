package com.lakshya.chat.conversation.entity;

import jakarta.persistence.*;

@Entity
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Message message;

    private String filename;

    private String fileUrl;
    private String fileType;
    private Long fileSize;

}
