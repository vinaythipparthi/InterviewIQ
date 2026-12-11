package com.interviewiq.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {
  @Bean
  /** Builds the shared ChatClient from Spring AI configuration. */
  ChatClient interviewIqChatClient(ChatClient.Builder builder) {
    return builder.build();
  }
}
