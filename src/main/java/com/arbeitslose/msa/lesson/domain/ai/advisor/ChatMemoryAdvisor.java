package com.arbeitslose.msa.lesson.domain.ai.advisor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;

@Slf4j
public class ChatMemoryAdvisor implements BaseAdvisor {

  private static final String CONTEXT_USER_TEXT = "chat_memory_user_text";

  // 대화 저장소 (실제 서비스에선 redis나 db로 대체 가능)
  private final Map<String, List<Message>> conversations = new ConcurrentHashMap<>();
  private final String conversationId;
  private final int maxMessages;

  public ChatMemoryAdvisor(String conversationId, int maxMessages) {
    this.conversationId = conversationId;
    this.maxMessages = maxMessages;
  }

  @Override
  public ChatClientRequest before(ChatClientRequest request, AdvisorChain advisorChain) {

    // 1. 저장소에서 이전 대화 기록 호출
    //                            .orGetDafult() 경우는 일시전 반환만 하지만,
    //                            .computeIfAbsent() 실제 Map에 저장
    List<Message> history = conversations.computeIfAbsent(conversationId
        , k -> new CopyOnWriteArrayList<>());

    List<Message> fullMessage = new ArrayList<>(history);

    // 2. 이전 기록 + 현재 질문을 합쳐 새로운 메세지 리스트 생성
    fullMessage.addAll(request.prompt().getInstructions());

    // 3. 현재 질문 텍스트 추출 (나중에 after에서 저장하기 위함)
    String userText = request.prompt().getInstructions().stream()
        .filter(m -> m.getMessageType() == MessageType.USER)
        .map(Message::getText)
        .findFirst()
        .orElse("");

    // 4. 합쳐진 메세지들로 프롬프트를 재구성하여 반환
    return request.mutate().prompt(new Prompt(fullMessage))
        .context(CONTEXT_USER_TEXT, userText)
        .build();
  }

  @Override
  public ChatClientResponse after(ChatClientResponse response,
      AdvisorChain advisorChain) {
    //                            .orGetDafult() 경우는 일시전 반환만 하지만,
    //                            .computeIfAbsent() 실제 Map에 저장
    List<Message> history = conversations.computeIfAbsent(
        conversationId, k -> new CopyOnWriteArrayList<>()
    );

    // 1. 사용자 질문 저장 (context에서 꺼냄)
    Optional.ofNullable(response.context().get(CONTEXT_USER_TEXT))
        .map(Object::toString)
        .filter(text -> !text.isBlank())
        .ifPresent(text -> history.add(new UserMessage(text)));

    // 2. AI 응답 저장
    if (response.chatResponse() != null && response.chatResponse().getResult() != null) {
      AssistantMessage output = response.chatResponse().getResult().getOutput();
      history.add(output);
    }

    while (history.size() > maxMessages && !history.isEmpty()) {
      history.removeFirst();
    }

    return response;
  }

  @Override
  public int getOrder() {
    return 0;
  }

  @Override
  public String getName() {
    return BaseAdvisor.super.getName();
  }
}
