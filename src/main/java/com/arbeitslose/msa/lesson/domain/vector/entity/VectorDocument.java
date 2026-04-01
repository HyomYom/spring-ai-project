package com.arbeitslose.msa.lesson.domain.vector.entity;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Getter
@DynamicInsert // insert query 생성 시 null이 아닌 값들만 모아 만들어줌
@DynamicUpdate // 특정 변수가 포함되지 않는건 update 시키지 않음
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor
@Table(name = "vector_documents")
public class VectorDocument {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  UUID id;

  @Column(nullable = false)
  String fileName;

  @Column(nullable = false, columnDefinition = "TEXT")
  String content;

  @Column(nullable = false, length = 50)
  String contentType;

  @Column(columnDefinition = "TEXT")
  String metadata;

  @Setter
  @Column(nullable = false)
  Integer chunkCount;

  @Column(nullable = false, updatable = false)
  @CreationTimestamp
  LocalDateTime createdAt;

  @Column(nullable = false)
  @UpdateTimestamp
  LocalDateTime updatedAt;

  @Builder

  public VectorDocument(
      UUID id,
      String fileName,
      String content,
      String contentType,
      String metadata,
      Integer chunkCount
  ) {
    this.id = id;
    this.fileName = fileName;
    this.content = content;
    this.contentType = contentType;
    this.metadata = metadata;
    this.chunkCount = chunkCount;
  }
}


