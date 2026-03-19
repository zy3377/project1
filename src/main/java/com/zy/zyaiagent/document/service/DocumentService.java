package com.zy.zyaiagent.document.service;

import com.zy.zyaiagent.config.RabbitMQConfig;
import com.zy.zyaiagent.document.model.*;
import com.zy.zyaiagent.document.repo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final DocumentTagRepository documentTagRepository;
    private final MinioObjectStorageService objectStorageService;
    private final RabbitTemplate rabbitTemplate;
    private final DocumentCacheService documentCacheService;

    public Mono<DocumentEntity> createDocument(String title, String description, Long categoryId) {
        DocumentEntity entity = new DocumentEntity();
        entity.setTitle(title);
        entity.setDescription(description);
        entity.setCategoryId(categoryId);
        entity.setLatestVersion(0);
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return documentRepository.save(entity);
    }

    public Mono<DocumentEntity> getDocument(Long id) {
        return documentCacheService.getCachedDocument(id)
                .switchIfEmpty(
                        documentRepository.findById(id)
                                .flatMap(document -> documentCacheService.cacheDocument(document).thenReturn(document))
                )
                .flatMap(document -> documentCacheService.incrementDocumentAccess(id).thenReturn(document));
    }

    public Flux<DocumentEntity> listDocuments() {
        return documentRepository.findAll();
    }

    public Mono<Void> deleteDocument(Long id) {
        return documentRepository.deleteById(id);
    }

    public Mono<DocumentVersionEntity> uploadNewVersion(Long documentId, MultipartFile file) {
        return documentRepository.findById(documentId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Document not found: " + documentId)))
                .flatMap(doc ->
                        documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId)
                                .next()
                                .defaultIfEmpty(defaultVersion(documentId))
                                .map(latest -> (latest.getVersionNumber() == null ? 0 : latest.getVersionNumber()) + 1)
                                .flatMap(newVersion ->
                                        Mono.fromCallable(file::getBytes)
                                                .flatMap(bytes -> saveVersionWithBytes(
                                                        doc,
                                                        newVersion,
                                                        bytes,
                                                        file.getOriginalFilename(),
                                                        file.getContentType() != null ? file.getContentType() : "application/octet-stream"
                                                ))
                                )
                );
    }

    public Mono<DocumentVersionEntity> uploadNewVersionFromStream(Long documentId, Flux<DataBuffer> body,
                                                                  String filename, String contentType) {
        String safeFilename = (filename == null || filename.isBlank()) ? "file" : filename.trim();
        String safeContentType = (contentType == null || contentType.isBlank()) ? "application/octet-stream" : contentType;
        return documentRepository.findById(documentId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Document not found: " + documentId)))
                .flatMap(doc ->
                        documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId)
                                .next()
                                .defaultIfEmpty(defaultVersion(documentId))
                                .map(latest -> (latest.getVersionNumber() == null ? 0 : latest.getVersionNumber()) + 1)
                                .flatMap(newVersion ->
                                        DataBufferUtils.join(body)
                                                .map(dataBuffer -> {
                                                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                                                    dataBuffer.read(bytes);
                                                    DataBufferUtils.release(dataBuffer);
                                                    return bytes;
                                                })
                                                .flatMap(bytes -> saveVersionWithBytes(doc, newVersion, bytes, safeFilename, safeContentType))
                                )
                );
    }

    private Mono<DocumentVersionEntity> saveVersionWithBytes(DocumentEntity doc, int newVersion, byte[] bytes,
                                                            String originalFilename, String contentType) {
        String safeName = originalFilename == null ? "file" : originalFilename.replaceAll("[\\\\/]+", "_");
        String objectKey = "doc/" + doc.getId() + "/v" + newVersion + "/" + UUID.randomUUID() + "_" + safeName;
        return Mono.fromCallable(() -> {
                    objectStorageService.putObject(objectKey, new ByteArrayInputStream(bytes), bytes.length, contentType);
                    return bytes.length;
                })
                .flatMap(size -> {
                    DocumentVersionEntity versionEntity = new DocumentVersionEntity();
                    versionEntity.setDocumentId(doc.getId());
                    versionEntity.setVersionNumber(newVersion);
                    versionEntity.setOriginalFilename(originalFilename);
                    versionEntity.setFileType(contentType);
                    versionEntity.setSizeBytes((long) size);
                    versionEntity.setObjectKey(objectKey);
                    versionEntity.setFilePath(objectKey);
                    versionEntity.setCreatedAt(Instant.now());
                    return documentVersionRepository.save(versionEntity)
                            .flatMap(saved -> {
                                doc.setLatestVersion(newVersion);
                                doc.setUpdatedAt(Instant.now());
                                return documentRepository.save(doc).thenReturn(saved);
                            })
                            .doOnSuccess(saved -> {
                                log.info("文档版本上传成功，发送向量化消息：documentId={}, versionId={}", doc.getId(), saved.getId());
                                DocumentVectorizationMessage message = new DocumentVectorizationMessage(
                                        doc.getId(), saved.getId(), objectKey, getFileType(originalFilename));
                                rabbitTemplate.convertAndSend(
                                        RabbitMQConfig.DOCUMENT_EXCHANGE,
                                        RabbitMQConfig.DOCUMENT_ROUTING_KEY,
                                        message);
                            });
                });
    }

    public Flux<DocumentVersionEntity> listVersions(Long documentId) {
        return documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId);
    }

    public Mono<DocumentVersionEntity> getVersion(Long documentId, Integer version) {
        return documentVersionRepository.findByDocumentIdAndVersionNumber(documentId, version)
                .flatMap(versionEntity -> 
                        documentCacheService.cacheDocumentVersion(versionEntity).thenReturn(versionEntity)
                );
    }

    public Mono<DocumentVersionEntity> getLatestVersion(Long documentId) {
        return documentCacheService.getCachedLatestVersion(documentId)
                .switchIfEmpty(
                        documentVersionRepository.findByDocumentIdOrderByVersionNumberDesc(documentId)
                                .next()
                                .flatMap(version -> documentCacheService.cacheLatestVersion(documentId, version).thenReturn(version))
                );
    }

    public Flux<DocumentEntity> getHotDocuments(int limit) {
        return documentCacheService.getHotDocumentIds(limit)
                .flatMap(this::getDocument);
    }

    private DocumentVersionEntity defaultVersion(Long documentId) {
        DocumentVersionEntity v = new DocumentVersionEntity();
        v.setDocumentId(documentId);
        v.setVersionNumber(0);
        return v;
    }

    private String getFileType(String fileName) {
        if (fileName == null) return "unknown";
        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        return switch (extension) {
            case "pdf" -> "pdf";
            case "doc", "docx" -> "word";
            case "md" -> "markdown";
            case "txt" -> "text";
            default -> "unknown";
        };
    }

    public Flux<DataBuffer> downloadVersion(Long documentId, Integer version) {
        return documentVersionRepository.findByDocumentIdAndVersionNumber(documentId, version)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Document version not found: documentId=" + documentId + ", version=" + version)))
                .flatMapMany(versionEntity -> {
                    try {
                        String objectKey = versionEntity.getObjectKey();
                        InputStream inputStream = objectStorageService.getObject(objectKey);
                        DataBufferFactory bufferFactory = new DefaultDataBufferFactory();
                        return DataBufferUtils.readInputStream(
                                () -> inputStream,
                                bufferFactory,
                                4096
                        );
                    } catch (Exception e) {
                        log.error("下载文档版本失败：documentId={}, version={}", documentId, version, e);
                        return Flux.error(new RuntimeException("Failed to download document version", e));
                    }
                });
    }

    public InputStream downloadVersionStream(Long documentId, Integer version) {
        return documentVersionRepository.findByDocumentIdAndVersionNumber(documentId, version)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Document version not found: documentId=" + documentId + ", version=" + version)))
                .map(versionEntity -> {
                    try {
                        String objectKey = versionEntity.getObjectKey();
                        return objectStorageService.getObject(objectKey);
                    } catch (Exception e) {
                        log.error("下载文档版本失败：documentId={}, version={}", documentId, version, e);
                        throw new RuntimeException("Failed to download document version", e);
                    }
                })
                .block();
    }

    public Flux<CategoryEntity> listCategories() {
        return categoryRepository.findAll();
    }

    public Mono<CategoryEntity> getCategory(Long id) {
        return categoryRepository.findById(id);
    }

    public Mono<CategoryEntity> createCategory(String name, String description, Long parentId) {
        CategoryEntity entity = new CategoryEntity();
        entity.setName(name);
        entity.setDescription(description);
        entity.setParentId(parentId);
        entity.setCreatedAt(Instant.now());
        return categoryRepository.save(entity);
    }

    public Mono<Void> deleteCategory(Long id) {
        return categoryRepository.deleteById(id);
    }

    public Flux<TagEntity> listTags() {
        return tagRepository.findAll();
    }

    public Mono<TagEntity> getTag(Long id) {
        return tagRepository.findById(id);
    }

    public Mono<TagEntity> getTagByName(String name) {
        return tagRepository.findByName(name);
    }

    public Mono<TagEntity> createTag(String name) {
        return tagRepository.findByName(name)
                .switchIfEmpty(
                        Mono.defer(() -> {
                            TagEntity entity = new TagEntity();
                            entity.setName(name);
                            return tagRepository.save(entity);
                        })
                );
    }

    public Mono<Void> deleteTag(Long id) {
        return tagRepository.deleteById(id);
    }

    public Flux<TagEntity> getDocumentTags(Long documentId) {
        return documentTagRepository.findByDocumentId(documentId)
                .flatMap(documentTag -> tagRepository.findById(documentTag.getTagId()));
    }

    public Mono<Void> addTagToDocument(Long documentId, String tagName) {
        return createTag(tagName)
                .flatMap(tag -> {
                    DocumentTagEntity documentTag = new DocumentTagEntity();
                    documentTag.setDocumentId(documentId);
                    documentTag.setTagId(tag.getId());
                    return documentTagRepository.save(documentTag);
                })
                .then();
    }

    public Mono<Void> removeTagFromDocument(Long documentId, Long tagId) {
        return documentTagRepository.findByDocumentId(documentId)
                .filter(documentTag -> documentTag.getTagId().equals(tagId))
                .next()
                .flatMap(documentTagRepository::delete);
    }

    public Mono<Void> setDocumentTags(Long documentId, List<String> tagNames) {
        return documentTagRepository.deleteByDocumentId(documentId)
                .then(Flux.fromIterable(tagNames)
                        .flatMap(tagName -> addTagToDocument(documentId, tagName))
                        .then());
    }

    public Flux<DocumentEntity> searchDocuments(String keyword, Long categoryId, List<String> tagNames) {
        Flux<DocumentEntity> result = documentRepository.findAll();

        if (categoryId != null) {
            result = result.filter(doc -> doc.getCategoryId().equals(categoryId));
        }

        if (keyword != null && !keyword.isEmpty()) {
            result = result.filter(doc -> 
                    (doc.getTitle() != null && doc.getTitle().contains(keyword)) ||
                    (doc.getDescription() != null && doc.getDescription().contains(keyword))
            );
        }

        if (tagNames != null && !tagNames.isEmpty()) {
            result = result.filterWhen(doc -> {
                Flux<Long> documentTagIds = documentTagRepository.findByDocumentId(doc.getId())
                        .map(DocumentTagEntity::getTagId);
                return Flux.fromIterable(tagNames)
                        .flatMap(tagName -> tagRepository.findByName(tagName))
                        .collectList()
                        .flatMap(tags -> documentTagIds.collectList()
                                .map(tagIds -> tags.stream().allMatch(tag -> tagIds.contains(tag.getId()))));
            });
        }

        return result;
    }
}

