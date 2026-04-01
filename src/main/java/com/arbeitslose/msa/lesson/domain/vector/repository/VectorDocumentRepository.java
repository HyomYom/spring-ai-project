package com.arbeitslose.msa.lesson.domain.vector.repository;

import com.arbeitslose.msa.lesson.domain.vector.entity.VectorDocument;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VectorDocumentRepository extends JpaRepository<VectorDocument, UUID> {

}
