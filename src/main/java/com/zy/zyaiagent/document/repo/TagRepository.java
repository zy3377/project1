package com.zy.zyaiagent.document.repo;

import com.zy.zyaiagent.document.model.TagEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface TagRepository extends ReactiveCrudRepository<TagEntity, Long> {
    Mono<TagEntity> findByName(String name);
}