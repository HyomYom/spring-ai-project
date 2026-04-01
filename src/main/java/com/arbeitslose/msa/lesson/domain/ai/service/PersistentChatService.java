package com.arbeitslose.msa.lesson.domain.ai.service;


import com.arbeitslose.msa.lesson.domain.ai.dto.response.ContextChatResponse;
import com.arbeitslose.msa.lesson.domain.ai.dto.response.ContextChatResponse.TokenUsage;
import com.arbeitslose.msa.lesson.domain.ai.entity.ChatConversation;
import com.arbeitslose.msa.lesson.domain.ai.entity.ChatMessage;
import com.arbeitslose.msa.lesson.domain.ai.repository.ChatConversationRepository;
import com.arbeitslose.msa.lesson.domain.ai.repository.ChatMessageRepository;
import com.arbeitslose.msa.lesson.global.constants.enums.ChatMessageType;
import com.arbeitslose.msa.lesson.global.constants.enums.StatusType;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class PersistentChatService {

  private final ChatClient chatClient;

  private final ChatConversationRepository chatConversationRepository;

  private final ChatMessageRepository chatMessageRepository;

  private static final int MAX_HISTORY_MESSAGES = 5;

  @Transactional
  public ContextChatResponse chat(String conversationId, String userMessage) {
    ChatConversation conversation;

    if (!StringUtils.hasText(conversationId)) {
      // TODO : 새로운 채팅방을 생성 해야함
      conversation = saveConversation(userMessage);
    } else {
      conversation = chatConversationRepository.findById(UUID.fromString(conversationId))
          .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT))
      ;
    }

    // 유저 입력 메세지 저장
    saveMessage(conversation, userMessage, StatusType.ACTIVE, ChatMessageType.USER, null);

    // 저장된 메세지 호출
    List<ChatMessage> persistentMessages = chatMessageRepository.findByConversation_IdAndStatus(
        conversation.getId(),
        StatusType.ACTIVE);

    // 저장된 메세지 중 최근 메세지 호출 및 기존 대화 기록이 5개 이상이면 대화 요약본 및 이후 대화
    List<Message> recentMessages = convertToMessages(persistentMessages, conversation);

    try { // 취합 내용 agent 질문
      ChatResponse chatResponse = chatClient.prompt()
          .messages(recentMessages)
          .call()
          .chatResponse();

      String assistantResponse = chatResponse.getResult().getOutput().getText();
      Usage usage = chatResponse.getMetadata().getUsage();

      // 결과 및 사용량 에이전트 type으로 저장
      saveMessage(conversation, assistantResponse, StatusType.ACTIVE, ChatMessageType.ASSISTANT,
          usage);

      ContextChatResponse.TokenUsage tokenUsage = TokenUsage.builder()
          .promptTokens(usage.getPromptTokens())
          .completionTokens(usage.getCompletionTokens())
          .totalTokens(usage.getTotalTokens())
          .build();

      // 결과 및 사용량 사용자에게 return
      return ContextChatResponse.builder()
          .message(assistantResponse)
          .conversationId(String.valueOf(conversation.getId()))
          .timestamp(LocalDateTime.now())
          .tokenUsage(tokenUsage)
          .build();
    } catch (Exception e) {
      log.error("AI 실행 중 오류 발생 : {}", e.getMessage());
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }

  }

  private List<Message> convertToMessages(List<ChatMessage> messages,
      ChatConversation conversation) {
    if (messages == null || messages.isEmpty()) {
      return List.of();
    }

    int start = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);

    if (start > 0) {
      List<ChatMessage> limitedMessages = messages.subList(start, messages.size());
      String summary = generateSummary(messages.subList(0, start));

      messages.forEach(m -> m.setStatus(StatusType.INACTIVE));
      chatMessageRepository.saveAll(messages);

      ChatMessage summaryMessage = saveSummaryMessage(conversation, summary);

      List<ChatMessage> result = new ArrayList<>();

      //요약 및 이후 내용 List 추가
      result.add(summaryMessage);
      result.addAll(limitedMessages);

      return limitedMessages.stream()
          .map(this::mapToSpringAiMessage)
          .toList();
    }

    return messages.stream()
        .map(this::mapToSpringAiMessage)
        .toList();
  }

  private ChatMessage saveSummaryMessage(ChatConversation conversation, String summary) {
    return chatMessageRepository.save(ChatMessage.builder()
        .conversation(conversation)
        .role(ChatMessageType.SUMMARY)
        .status(StatusType.ACTIVE)
        .message(summary)
        .build()
    );
  }

  private String generateSummary(List<ChatMessage> chatMessages) {
    String conversationText = chatMessages.stream()
        .map(m -> m.getRole().name() + ": " + m.getMessage())
        .collect(Collectors.joining("\n"));

    String template = """
        다음 대화 내용을 핵심 정보 위주로 간결하게 요약해줘.
        요약은 향후 대화의 맥락으로 사용될 거야.
        
        대화 내용 : 
        %s
        """.formatted(conversationText);

    try {
      return chatClient.prompt()
          .user(template)
          .call()
          .content();
    } catch (Exception e) {
      log.error("대화 요약 생성 실패: {}", e.getMessage());
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }
  }

  private Message mapToSpringAiMessage(ChatMessage entity) {
    String content = entity.getMessage();

    return switch (entity.getRole()) {
      case USER -> new UserMessage(content);
      case ASSISTANT -> new AssistantMessage(content);
      case SYSTEM, SUMMARY -> new SystemMessage(content);

      default -> throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    };
  }


  private ChatConversation saveConversation(String userMessage) {
    String title = userMessage.length() > 50 ?
        userMessage.substring(0, 50) : userMessage;

    return chatConversationRepository.save(
        ChatConversation.builder()
            .id(UUID.randomUUID())
            .title(title)
            .build());
  }

  private ChatMessage saveMessage(ChatConversation conversation, String message,
      StatusType status, ChatMessageType role, Usage usage) {
    return chatMessageRepository.save(ChatMessage.builder()
        .conversation(conversation)
        .message(message)
        .status(status)
        .role(role)
        .promptTokens(ObjectUtils.isEmpty(usage) ? null : usage.getPromptTokens())
        .completionTokens(ObjectUtils.isEmpty(usage) ? null : usage.getCompletionTokens())
        .totalTokens(ObjectUtils.isEmpty(usage) ? null : usage.getTotalTokens())
        .build());
  }


}
