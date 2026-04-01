package com.arbeitslose.msa.lesson.domain.ai.service;


import com.arbeitslose.msa.lesson.domain.ai.dto.response.ContextChatResponse;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

@Slf4j // => log4f 라이브러리 -> 어노테이션 버전 기능 : log 구현
@Service
@RequiredArgsConstructor
public class GeminiChatService {

  private final ChatClient chatClient;

  //  context 어딘가 저장 -> 자료구조 저장
  //  ConcurrentHasMap => API 1개 Thread(Thread Pool에서) 할당 -> 실행
  //  Spring -> Multi Thread
  //  기존 HashMap은 하나의 Thread 하달되어 독자적 실행이 되지만, ConcurrentHashMap은 공유된다(전역/
  //  멀티쓰레드 환경에서 안전하게 데이터를 사용하게 해준다
  private Map<String, List<Message>> conversations = new ConcurrentHashMap<>();


  @Transactional
  // 히스토리를 기억하지 않는 단발성 채팅 메소드
  public ContextChatResponse chat(String question) {
    String response = chatClient.prompt()
        .user(question)
        .call()
        .content();

    return ContextChatResponse.builder()
        .message(response)
        .conversationId(UUID.randomUUID().toString())
        .timestamp(LocalDateTime.now())
        .build();
  }

  @Transactional
  public ContextChatResponse chatWithHistory(String question, String conversationId) {

    //  첫 요청이라면, conversationId = null => 새로운 대화
    //  conversationId != null => 기존 대화 => 기존 id 사용
    if (!StringUtils.hasText(conversationId)) {
      conversationId = UUID.randomUUID().toString();
    }

    List<Message> history = conversations.getOrDefault(conversationId, new ArrayList<>());

    UserMessage userMessage = new UserMessage(question);
    history.add(userMessage);

    try {
      //  history 반영
      ChatResponse response = chatClient.prompt()
          .messages(history)
          .call()
          .chatResponse();

      //  실제 답변
      String assistantResponse = response.getResult().getOutput().getText();

      AssistantMessage assistantMessage = new AssistantMessage(assistantResponse);

      history.add(assistantMessage);

      conversations.put(conversationId, history);

      Usage usage = response.getMetadata().getUsage();

      ContextChatResponse.TokenUsage tokenUsage = ContextChatResponse.TokenUsage.builder()
          .promptTokens(usage.getPromptTokens().intValue())
          .completionTokens(usage.getCompletionTokens().intValue())
          .totalTokens(usage.getTotalTokens().intValue())
          .build();

      return ContextChatResponse.builder()
          .message(assistantResponse)
          .timestamp(LocalDateTime.now())
          .conversationId(conversationId)
          .tokenUsage(tokenUsage)
          .build();


    } catch (Exception e) {
      log.error(e.getMessage());
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }

  }


  public Flux<String> chatStream(String question) {
    Flux<String> content = chatClient.prompt()
        .user(question)
        .stream()
        .content();

    return content;
  }

}
