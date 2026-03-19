package com.zy.zyaiagent.document.repo;

import com.zy.zyaiagent.document.model.DocumentTagEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface DocumentTagRepository extends ReactiveCrudRepository<DocumentTagEntity, Long> {
    Flux<DocumentTagEntity> findByDocumentId(Long documentId);
    Flux<DocumentTagEntity> findByTagId(Long tagId);
    Mono<Void> deleteByDocumentId(Long documentId);
}