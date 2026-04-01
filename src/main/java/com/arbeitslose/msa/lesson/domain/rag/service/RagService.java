package com.arbeitslose.msa.lesson.domain.rag.service;


import com.arbeitslose.msa.lesson.domain.rag.dto.response.AnswerResponse;
import com.arbeitslose.msa.lesson.domain.rag.dto.response.RagResponse;
import com.arbeitslose.msa.lesson.domain.rag.dto.response.RagResponse.DocumentSource;
import com.arbeitslose.msa.lesson.domain.rag.dto.response.SearchSummaryResponse;
import com.arbeitslose.msa.lesson.domain.rag.dto.response.SimilaritySearchResponse;
import com.arbeitslose.msa.lesson.domain.rag.dto.response.SimilaritySearchResponse.SearchResult;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter.Expression;
import org.springframework.ai.vectorstore.filter.Filter.ExpressionType;
import org.springframework.ai.vectorstore.filter.Filter.Key;
import org.springframework.ai.vectorstore.filter.Filter.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RagService {

  private final VectorStore vectorStore;
  private final ChatClient chatClient;

  private static final String RAG_PROMPT_TEMPLATE = """
            다음 문서들을 참고하여 질문에 답변해주세요.
            문서에 없는 내용은 답변하지 마세요.
            답변은 한국어로 작성해주세요.
      
            [참고 문서]
            %s
      
            [질문]
            %s
      
            [답변]
      """;

  @Transactional
  public AnswerResponse ask(String question) {
    List<Document> relevantDocs = searchDocuments(question, 5, 0.0);

    if (relevantDocs.isEmpty()) {
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }

    return AnswerResponse.builder()
        .answer(generateAnswer(question, relevantDocs))
        .build();
  }

  private String generateAnswer(String question, List<Document> relevantDocs) {
    return chatClient.prompt()
        // vectorStore에서 관련 docs 호출 및 취합 후 -> LLM -> resultAnswer(유저 전달)
        .user(String.format(RAG_PROMPT_TEMPLATE, combineDocuments(relevantDocs), question))
        .call()
        .content();
  }

  private Object combineDocuments(List<Document> relevantDocs) {
    return relevantDocs.stream()
        .map(doc -> String.format("[%s]: %s",
            doc.getMetadata().getOrDefault("filename", "Unknown"),
            doc.getText()))
        .collect(Collectors.joining("\n\n---\n\n"));
  }

  @Transactional
  public List<Document> searchDocuments(String query, Integer topK, Double threshold) {

    return vectorStore.similaritySearch(
        SearchRequest.builder()
            .query(query)
            .topK(topK)
            .similarityThreshold(threshold)
            .build()
    );
  }

  @Transactional
  public AnswerResponse askInDocument(String question, String documentId) {
    List<Document> relevantDocs = searchDocumentsWithFilter(question, documentId, 5);

    if (relevantDocs.isEmpty()) {
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }
    String answer = chatClient.prompt()
        .system("당신은 전문 문서 기반 응답 시스템입니다. 제공된 문서 내용만 사용하세요")
        .user(String.format(RAG_PROMPT_TEMPLATE, combineDocuments(relevantDocs), question))
        .call()
        .content();

    return AnswerResponse.builder()
        .answer(answer)
        .build();
  }

  private List<Document> searchDocumentsWithFilter(String query, String documentId, Integer topK) {
    return vectorStore.similaritySearch(
        SearchRequest.builder()
//            .filterExpression("document_id == '" + documentId + "'")
            .filterExpression(new Expression( //metadata(메타데이터: 문서에 붙여둔 추가 정보)
                ExpressionType.EQ,
                new Key("document_id"),
                new Value(documentId)
            ))
            .query(query)
            .topK(topK)
            .build()
    );

  }

  @Transactional
  public RagResponse askWithSource(String question) {
    List<Document> documents = searchDocuments(question, 5, 0.7);

    String answer = generateAnswer(question, documents);

    List<DocumentSource> source = documents.stream()
        .map(doc -> RagResponse.DocumentSource.builder()
            .fieldName((String) doc.getMetadata().get("filename"))
            .documentId(doc.getId())
            .preview(Objects.requireNonNull(doc.getText())
                .substring(0, Math.min(doc.getText().length(), 100)))
            .build()).toList();

    return RagResponse.builder()
        .answer(answer)
        .source(source)
        .build();
  }

  @Transactional
  public SimilaritySearchResponse toSearchResponse(String query, List<Document> documents) {
    List<SearchResult> results = documents.stream()
        .map(doc -> SearchResult.builder()
            .id(doc.getId())
            .content(doc.getText())
            .metadata(doc.getMetadata())
            .build()
        ).toList();

    return SimilaritySearchResponse.builder()
        .query(query)
        .resultCount(results.size())
        .results(results)
        .build();
  }

  @Transactional
  public SearchSummaryResponse getSearchSummary(String query) {
    List<Document> documents = searchDocuments(query, 3, 0.7);

    String template = """
        다음 검색 결과들을 한 문장으로 요약해줘 :
        {combinedDoc}
        """;
    String summary = chatClient.prompt()
        .user(u -> u.text(template).param("combinedDoc", combineDocuments(documents)))
        .call()
        .content();

    return SearchSummaryResponse.builder()
        .query(query)
        .summary(summary)
        .build();

  }
}
