package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.errors.ApiException;
import com.interviewiq.exception.AiProviderException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;

class AIServiceFallbackTest {
  /** An overload on the primary model must try the configured fallback with the same prompt. */
  @Test
  void usesFallbackForProviderOverload() {
    ChatClient chat = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    var request =
        chat.prompt()
            .system("Return only valid JSON. Do not include markdown fences.")
            .user("question");
    when(request.options(any()).call().content())
        .thenThrow(new ApiException(503, "UNAVAILABLE", "overloaded"))
        .thenReturn("{\"ok\":true}");
    clearInvocations(request);
    var service = new AIService(chat, new ObjectMapper(), "primary", "fallback");
    assertEquals("{\"ok\":true}", service.askForJson("question"));
    var models = ArgumentCaptor.forClass(ChatOptions.class);
    verify(request, times(2)).options(models.capture());
    assertEquals("primary", models.getAllValues().get(0).getModel());
    assertEquals("fallback", models.getAllValues().get(1).getModel());
    assertEquals(
        "application/json", ((GoogleGenAiChatOptions) models.getValue()).getResponseMimeType());
  }

  /** Model fallback must not conceal invalid credentials or spend more quota retrying them. */
  @Test
  void doesNotUseFallbackForPermissionErrors() {
    ChatClient chat = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    var request =
        chat.prompt()
            .system("Return only valid JSON. Do not include markdown fences.")
            .user("question");
    when(request.options(any()).call().content())
        .thenThrow(new ApiException(403, "PERMISSION_DENIED", "restricted"));
    clearInvocations(request);
    var service = new AIService(chat, new ObjectMapper(), "primary", "fallback");
    var error = assertThrows(AiProviderException.class, () -> service.askForJson("question"));
    assertEquals(403, error.providerStatus());
    verify(request, times(1)).options(any());
  }
}
