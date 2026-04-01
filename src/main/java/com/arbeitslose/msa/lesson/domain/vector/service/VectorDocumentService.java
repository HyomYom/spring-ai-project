package com.arbeitslose.msa.lesson.domain.vector.service;


import com.arbeitslose.msa.lesson.domain.vector.dto.response.DocumentUploadResponse;
import com.arbeitslose.msa.lesson.domain.vector.dto.response.SimilaritySearchResponse;
import com.arbeitslose.msa.lesson.domain.vector.dto.response.SimilaritySearchResponse.SearchResult;
import com.arbeitslose.msa.lesson.domain.vector.entity.VectorDocument;
import com.arbeitslose.msa.lesson.domain.vector.repository.VectorDocumentRepository;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter.Expression;
import org.springframework.ai.vectorstore.filter.Filter.ExpressionType;
import org.springframework.ai.vectorstore.filter.Filter.Key;
import org.springframework.ai.vectorstore.filter.Filter.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class VectorDocumentService {

  private final VectorDocumentRepository vectorDocumentRepository;
  private final VectorStore vectorStore;

  // 1. 문서 업로드 및 벡터화
  @Transactional
  public DocumentUploadResponse uploadDocument(MultipartFile multipartFile) throws IOException {
    String filename = multipartFile.getOriginalFilename();
    String contentType = multipartFile.getContentType();
    String content = new String(multipartFile.getBytes(), StandardCharsets.UTF_8);

    // 원본 엔티티 생성(ID 선발급)
    VectorDocument vectorDocument = VectorDocument.builder()
        .id(UUID.randomUUID())
        .fileName(filename)
        .content(content)
        .contentType(contentType)
        .build();

    // 2. db에 저장하여 id 확정
    VectorDocument savedDocument = vectorDocumentRepository.save(vectorDocument);

    // 3. 확정된 id를 전달하여 문서 분할 및 메타데이터 설정
    List<Document> chunks = createChunks(content, savedDocument);

    // 4. 청크 개수 업데이트 및 Vector Store 저장
    savedDocument.setChunkCount(chunks.size());
    vectorStore.add(chunks);

    return DocumentUploadResponse.builder()
        .documentId(savedDocument.getId().toString())
        .filename(savedDocument.getFileName())
        .chunkCount(savedDocument.getChunkCount())
        .build();

  }

  // 문서 분할 로직(추상화)
  private List<Document> createChunks(String content, VectorDocument entity) {
    // TokenTextSplitter 설정: (토큰수, 오버랩, 최소문장고정, 최대반복, 유무선 구분)
    TokenTextSplitter splitter = new TokenTextSplitter(
        500,
        100,
        5,
        10000,
        true
    );

    // 공통 메타데이터 생성
    Map<String, Object> metadata = Map.of(
        "document_id", entity.getId().toString(),
        "filename", entity.getFileName(),
        "source", "user_upload"
    );

    // Spring AI Document 객체 생성 후 분한
    Document rawVectorDocument = new Document(content, metadata);

    List<Document> splitChunks = splitter.split(rawVectorDocument);

    return splitChunks.stream().map(
        chunk -> new Document(
            UUID.randomUUID().toString(),
            chunk.getText(),
            chunk.getMetadata()
        )
    ).toList();

  }

  // 특정 문서 내 유사도 검색
  public SimilaritySearchResponse similaritySearchByDocument(
      UUID documentId,
      String query,
      Integer topK) {
    List<Document> searchResults = vectorStore.similaritySearch(
        SearchRequest.builder()
            .filterExpression(new Expression(
                ExpressionType.EQ,
                new Key("document_id"),
                new Value(documentId.toString())
            ))
            .query(query)
            .topK(topK)
            .build()
    );

    List<SimilaritySearchResponse.SearchResult> results = searchResults.stream().map(
        doc -> SearchResult.builder()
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
  public void deleteDocument(UUID documentId) {
    VectorDocument entity = vectorDocumentRepository.findById(documentId)
        // 수정 필요
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CONVERSATION));

    // DB 삭제 (Cascade 설정이 없다면 수동 삭제 혹은 외래키 정책 활용)
    vectorDocumentRepository.delete(entity);

    // Vector Store 삭제
    // Spring AIdml FILTER 기능을 활용해 해당 document_id를 가진 모든 청크 조회 후 삭제
    try {
      List<String> chunkIds = vectorStore.similaritySearch(
          SearchRequest.builder()
              .query("*")
              .filterExpression(new Expression(
                  ExpressionType.EQ,
                  new Key("document_id"),
                  new Value(documentId.toString())
              ))
              .topK(10000)
              .build()
      ).stream().map(Document::getId).toList();

      if (!chunkIds.isEmpty()) {
        vectorStore.delete(chunkIds);
        log.info("Vector Store 내 관련 청크 {}개 삭제 완료", chunkIds.size());
      }
    } catch (Exception e) {
      log.error("Vector Store 삭제 중 오류 발생 (DB는 삭제됨) : {}"
          , e.getMessage());

    }

  }


}
