package com.zy.zyaiagent.document.repo;

import com.zy.zyaiagent.document.model.DocumentEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentRepository extends ReactiveCrudRepository<DocumentEntity, Long> {
}

