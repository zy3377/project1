package com.zy.zyaiagent.document.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zy.zyaiagent.document.model.DocumentEntity;
import com.zy.zyaiagent.document.model.DocumentVersionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentCacheService {

    private final ReactiveRedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String DOCUMENT_CACHE_PREFIX = "document:";
    private static final String DOCUMENT_VERSION_CACHE_PREFIX = "document_version:";
    private static final String HOT_DOCUMENTS_KEY = "hot_documents";
    private static final Duration CACHE_TTL = Duration.ofHours(1);
    private static final Duration HOT_CACHE_TTL = Duration.ofMinutes(30);

    public Mono<Void> cacheDocument(DocumentEntity document) {
        String key = DOCUMENT_CACHE_PREFIX + document.getId();
        return redisTemplate.opsForValue().set(key, document, CACHE_TTL)
                .then()
                .doOnSuccess(v -> log.debug("缓存文档：documentId={}", document.getId()))
                .doOnError(e -> log.error("缓存文档失败：documentId={}", document.getId(), e));
    }

    public Mono<DocumentEntity> getCachedDocument(Long documentId) {
        String key = DOCUMENT_CACHE_PREFIX + documentId;
        return redisTemplate.opsForValue().get(key)
                .map(obj -> {
                    if (obj instanceof DocumentEntity) {
                        return (DocumentEntity) obj;
                    } else if (obj instanceof java.util.Map) {
                        return objectMapper.convertValue(obj, DocumentEntity.class);
                    }
                    return null;
                })
                .doOnSuccess(doc -> {
                    if (doc != null) {
                        log.debug("从缓存获取文档：documentId={}", documentId);
                    }
                })
                .doOnError(e -> log.error("从缓存获取文档失败：documentId={}", documentId, e));
    }

    public Mono<Void> cacheDocumentVersion(DocumentVersionEntity version) {
        String key = DOCUMENT_VERSION_CACHE_PREFIX + version.getId();
        return redisTemplate.opsForValue().set(key, version, CACHE_TTL)
                .then()
                .doOnSuccess(v -> log.debug("缓存文档版本：versionId={}", version.getId()))
                .doOnError(e -> log.error("缓存文档版本失败：versionId={}", version.getId(), e));
    }

    public Mono<DocumentVersionEntity> getCachedDocumentVersion(Long versionId) {
        String key = DOCUMENT_VERSION_CACHE_PREFIX + versionId;
        return redisTemplate.opsForValue().get(key)
                .map(obj -> {
                    if (obj instanceof DocumentVersionEntity) {
                        return (DocumentVersionEntity) obj;
                    } else if (obj instanceof java.util.Map) {
                        return objectMapper.convertValue(obj, DocumentVersionEntity.class);
                    }
                    return null;
                })
                .doOnSuccess(version -> {
                    if (version != null) {
                        log.debug("从缓存获取文档版本：versionId={}", versionId);
                    }
                })
                .doOnError(e -> log.error("从缓存获取文档版本失败：versionId={}", versionId, e));
    }

    public Mono<Void> cacheLatestVersion(Long documentId, DocumentVersionEntity version) {
        String key = DOCUMENT_CACHE_PREFIX + documentId + ":latest_version";
        return redisTemplate.opsForValue().set(key, version, CACHE_TTL)
                .then()
                .doOnSuccess(v -> log.debug("缓存最新版本：documentId={}, versionId={}", documentId, version.getId()))
                .doOnError(e -> log.error("缓存最新版本失败：documentId={}", documentId, e));
    }

    public Mono<DocumentVersionEntity> getCachedLatestVersion(Long documentId) {
        String key = DOCUMENT_CACHE_PREFIX + documentId + ":latest_version";
        return redisTemplate.opsForValue().get(key)
                .map(obj -> {
                    if (obj instanceof DocumentVersionEntity) {
                        return (DocumentVersionEntity) obj;
                    } else if (obj instanceof java.util.Map) {
                        return objectMapper.convertValue(obj, DocumentVersionEntity.class);
                    }
                    return null;
                })
                .doOnSuccess(version -> {
                    if (version != null) {
                        log.debug("从缓存获取最新版本：documentId={}", documentId);
                    }
                })
                .doOnError(e -> log.error("从缓存获取最新版本失败：documentId={}", documentId, e));
    }

    public Mono<Void> addToHotDocuments(DocumentEntity document) {
        return redisTemplate.opsForZSet().add(HOT_DOCUMENTS_KEY, document.getId().toString(), System.currentTimeMillis())
                .flatMap(score -> redisTemplate.expire(HOT_DOCUMENTS_KEY, HOT_CACHE_TTL))
                .then()
                .doOnSuccess(v -> log.debug("添加到热文档列表：documentId={}", document.getId()))
                .doOnError(e -> log.error("添加到热文档列表失败：documentId={}", document.getId(), e));
    }

    public Flux<Long> getHotDocumentIds(int limit) {
        return redisTemplate.opsForZSet().reverseRange(HOT_DOCUMENTS_KEY, Range.unbounded())
                .take(limit)
                .map(id -> Long.parseLong(id.toString()))
                .doOnComplete(() -> log.debug("获取热文档列表：limit={}", limit))
                .doOnError(e -> log.error("获取热文档列表失败", e));
    }

    public Mono<Void> incrementDocumentAccess(Long documentId) {
        String key = DOCUMENT_CACHE_PREFIX + documentId + ":access_count";
        return redisTemplate.opsForValue().increment(key)
                .flatMap(count -> redisTemplate.expire(key, Duration.ofDays(7)))
                .then()
                .doOnSuccess(v -> log.debug("增加文档访问次数：documentId={}", documentId))
                .doOnError(e -> log.error("增加文档访问次数失败：documentId={}", documentId, e));
    }

    public Mono<Long> getDocumentAccessCount(Long documentId) {
        String key = DOCUMENT_CACHE_PREFIX + documentId + ":access_count";
        return redisTemplate.opsForValue().get(key)
                .cast(Long.class)
                .defaultIfEmpty(0L)
                .doOnError(e -> log.error("获取文档访问次数失败：documentId={}", documentId, e));
    }

    public Mono<Void> invalidateDocument(Long documentId) {
        String documentKey = DOCUMENT_CACHE_PREFIX + documentId;
        String latestVersionKey = DOCUMENT_CACHE_PREFIX + documentId + ":latest_version";
        String accessCountKey = DOCUMENT_CACHE_PREFIX + documentId + ":access_count";
        
        return redisTemplate.delete(documentKey)
                .then(redisTemplate.delete(latestVersionKey))
                .then(redisTemplate.delete(accessCountKey))
                .then()
                .doOnSuccess(v -> log.debug("清除文档缓存：documentId={}", documentId))
                .doOnError(e -> log.error("清除文档缓存失败：documentId={}", documentId, e));
    }

    public Mono<Void> invalidateDocumentVersion(Long versionId) {
        String key = DOCUMENT_VERSION_CACHE_PREFIX + versionId;
        return redisTemplate.delete(key)
                .then()
                .doOnSuccess(v -> log.debug("清除文档版本缓存：versionId={}", versionId))
                .doOnError(e -> log.error("清除文档版本缓存失败：versionId={}", versionId, e));
    }

    public Mono<Void> warmUpCache(List<DocumentEntity> documents) {
        return Flux.fromIterable(documents)
                .flatMap(this::cacheDocument)
                .then()
                .doOnSuccess(v -> log.info("预热缓存完成：文档数量={}", documents.size()))
                .doOnError(e -> log.error("预热缓存失败", e));
    }
}