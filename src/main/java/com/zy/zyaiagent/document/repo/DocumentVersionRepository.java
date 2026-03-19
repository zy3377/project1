package com.zy.zyaiagent.document.repo;

import com.zy.zyaiagent.document.model.DocumentVersionEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface DocumentVersionRepository extends ReactiveCrudRepository<DocumentVersionEntity, Long> {
    Flux<DocumentVersionEntity> findByDocumentIdOrderByVersionNumberDesc(Long documentId);
    Mono<DocumentVersionEntity> findByDocumentIdAndVersionNumber(Long documentId, Integer versionNumber);
}

