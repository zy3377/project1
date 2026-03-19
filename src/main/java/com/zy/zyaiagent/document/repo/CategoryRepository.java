package com.zy.zyaiagent.document.repo;

import com.zy.zyaiagent.document.model.CategoryEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public interface CategoryRepository extends ReactiveCrudRepository<CategoryEntity, Long> {
    Flux<CategoryEntity> findByParentId(Long parentId);
}