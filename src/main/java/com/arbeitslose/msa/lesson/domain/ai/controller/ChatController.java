package com.arbeitslose.msa.lesson.domain.ai.controller;


import com.arbeitslose.msa.lesson.domain.ai.dto.request.ContextChatRequest;
import com.arbeitslose.msa.lesson.domain.ai.dto.response.ContextChatResponse;
import com.arbeitslose.msa.lesson.domain.ai.dto.response.ProductAnalysisResponse;
import com.arbeitslose.msa.lesson.domain.ai.service.ChatService;
import com.arbeitslose.msa.lesson.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat")
public class ChatController {

  private final ChatClient.Builder chatClient;
  private final ChatService chatService;

  @PostMapping
  public ApiResponse<ContextChatResponse> chat(@Valid @RequestBody ContextChatRequest request) {
    return ApiResponse.ok(chatService.chat(request.getMessage()));
  }

  @PostMapping("/context")
  public ApiResponse<ContextChatResponse> context(@Valid @RequestBody ContextChatRequest request) {
    return ApiResponse.ok(chatService.chatWithContext(request.getMessage()));
  }

//  @PostMapping("/chat")
//  public ApiResponse<String> chat(@RequestBody String message) {
//    String response = chatClient.build()
//        .prompt()
//        .user(message)  // 프롬프트 메세지를 등록 하는 메소드
//        .call() // LLM API 전송
//        .content(); //API 리턴 값을 문자열로 반환 한다.
//
//    return ApiResponse.ok(response);
//
//  }

  @GetMapping("/marketing") // 동적 파라미터 적용
  public ApiResponse<String> generateMarketing(
      @RequestParam(value = "productName") String productName,
      @RequestParam(value = "features") String features
  ) {

    String template = """
        제품명 {productName}의 마케팅 문구를 작성하세요.
        주요 특징: {features}
        조건: 감성적이고 100자 이내로 작성할 것.
        """;

    String result = chatClient.build()
        .prompt()
        .user(u -> {
          u.text(template).param("productName", productName).param("features", features);
        })
        .call()
        .content();

    return ApiResponse.ok(result);
  }


  @GetMapping("/translate")
  public ApiResponse<String>
  translate(
      @RequestParam(value = "text") String text,
      @RequestParam(value = "targetLanguage", defaultValue = "영어") String targetLanguage
  ) {
    String role = """
        당신은 전문 번역가입니다. 주어진 텍스트를 문맥에 맞게 자연스럽게 번역해주세요
        """;

    String template = """
        다음 텍스트를 {lang}로 번역해주세요: {text}
        """;

    String result = chatClient.build()
        .prompt()
        .system(s -> s.text(role))
        .user(u -> {
          u.text(template).param("text", text).param("targetLanguage", targetLanguage);
        })
        .call()
        .content();

    return ApiResponse.ok(result);
  }

  @GetMapping("/analyze")
  public ApiResponse<ProductAnalysisResponse> getReview(
      @RequestParam(value = "review") String review
  ) {

    String promptText = """
        다음 제품 리뷰를 분석해주세요:
        
        리뷰 내용: {review}
        
        요구사항:
        1. sentiment는 positive, neutral, negative 중 하나로 응답하세요.
        2. score는 점수는 1.0점에서 10.0점 사이의 수로, 소수점 첫째 자리까지 포함해 응답하세요.
        3. summary는 분석 내용을 한 문장으로 요약하세요.
        """;

    ProductAnalysisResponse result = chatClient.build()
        .prompt()
        .user(u -> {
          u.text(promptText).param("review", review);
        })
        .call()
        .entity(ProductAnalysisResponse.class);

    return ApiResponse.ok(result);
  }


  @GetMapping("/story")
  public ApiResponse<String> generateStory(
      @RequestParam(value = "topic") String topic
  ) {
    String template = """
        다음 주제로 창의적인 이야기를 작성해주세요 : {topic}
        """;
    String result = chatClient.build()
        .prompt()
        .user(u -> {
          u.text(template).param("topic", topic);
        })
        .options(
            ChatOptions.builder()
                .temperature(1.0)
                .maxTokens(500)
                .build()
        )
        .call()
        .content();

    return ApiResponse.ok(result);

  }

  @GetMapping("/summary")
  public ApiResponse<String> generateSummary(
      @RequestParam(value = "text") String text
  ) {
    String template = """
        다음 텍스트를 핵심 위주로 요약해주세요 : {text}
        """;
    String result = chatClient.build()
        .prompt()
        .user(u -> {
          u.text(template).param("text", text);
        })
        .options(ChatOptions.builder()
            .temperature(0.1)
            .maxTokens(200)
            .build())
        .call()
        .content();

    return ApiResponse.ok(result);
  }

  @PostMapping("/sentiment")
  public ApiResponse<ProductAnalysisResponse> getSentiment(
      @RequestBody ContextChatRequest request) {

    String promptText = """
        
        표현 : {message}
        
        당신은 감정 분석 전문가입니다.
        입력받은 텍스트의 감정을 분석하여 반드시
        positive, neutral, negative 중 하나로만 답변하세요.
        """;

    ProductAnalysisResponse result = chatClient.build()
        .prompt()
        .user(u -> {
          u.text(promptText).param("message", request.getMessage());
        })
        .call()
        .entity(ProductAnalysisResponse.class);

    return ApiResponse.ok(result);
  }
}
