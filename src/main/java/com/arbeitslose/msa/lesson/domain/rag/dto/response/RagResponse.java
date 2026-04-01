package com.arbeitslose.msa.lesson.domain.rag.dto.response;


import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RagResponse {

  String answer;

  List<DocumentSource> source;


  @Getter
  @Builder
  @FieldDefaults(level = AccessLevel.PRIVATE)
  public static class DocumentSource {

    String fieldName;

    String documentId;

    String preview;
  }
}
