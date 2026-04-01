package com.arbeitslose.msa.lesson.domain.ai.dto.request;


import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.wildfly.common.annotation.NotNull;

@Getter
@NoArgsConstructor // 생성자가 없으면 json 파싱을 못한다.
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ContextChatRequest {

  @NotNull
  String message; // 사용자가 AI에게 보내는 질문 또는 명령 텍스트

  // 대화의 연속성을 유지하기 위한 고유 세션 ID
  // (기존 대화를 이어갈 경우 필수, 처음 시작할 경우 null 가능)
  String conversationId;

}
