package com.lakshya.chat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ChatBackendApplication {
	public static void main(String[] args) {
		System.out.println(
				"JVM TIMEZONE: " + java.util.TimeZone.getDefault().getID()
		);
		SpringApplication.run(ChatBackendApplication.class, args);
	}
}
