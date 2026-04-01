package com.arbeitslose.msa.lesson.domain.ai.controller;


import com.arbeitslose.msa.lesson.domain.ai.dto.request.ContextChatRequest;
import com.arbeitslose.msa.lesson.domain.ai.dto.response.ContextChatResponse;
import com.arbeitslose.msa.lesson.domain.ai.service.GeminiChatService;
import com.arbeitslose.msa.lesson.domain.ai.service.PersistentChatService;
import com.arbeitslose.msa.lesson.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat/gemini")
public class GeminiChatController {

  private final GeminiChatService chatService;
  private final PersistentChatService persistentChatService;

  @PostMapping("/simple")
  public ApiResponse<ContextChatResponse> simpleChat(@RequestBody ContextChatRequest request) {
    return ApiResponse.ok(chatService.chat(request.getMessage()));
  }


  @PostMapping("/hitory")
  public ApiResponse<ContextChatResponse> chatWithHistory(@RequestBody ContextChatRequest request) {
    return ApiResponse.ok(
        chatService.chatWithHistory(request.getMessage(), request.getConversationId()));
  }

  @PostMapping("/real-hitory")
  public ApiResponse<ContextChatResponse> chat(@RequestBody ContextChatRequest request) {
    return ApiResponse.ok(
        persistentChatService.chat(request.getConversationId(), request.getMessage()));
  }

  // 스트리밍 채팅 (Server-Sent Events) 답변이 생성되는 대로 실시간으로 클라이언트에 전송합니다.
  @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<String> streamChat(@RequestBody ContextChatRequest request) {
    return chatService.chatStream(request.getMessage());
  }


}
