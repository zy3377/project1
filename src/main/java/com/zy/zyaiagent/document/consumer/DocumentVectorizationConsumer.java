package com.zy.zyaiagent.document.consumer;

import com.zy.zyaiagent.config.RabbitMQConfig;
import com.zy.zyaiagent.document.model.DocumentVectorizationMessage;
import com.zy.zyaiagent.document.model.DocumentVersionEntity;
import com.zy.zyaiagent.document.rag.DocumentTokenTextSplitter;
import com.zy.zyaiagent.document.repo.DocumentVersionRepository;
import com.zy.zyaiagent.document.service.DocumentCacheService;
import com.zy.zyaiagent.document.service.MinioObjectStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class DocumentVectorizationConsumer {

    private final MinioObjectStorageService minioObjectStorageService;
    private final EmbeddingModel embeddingModel;
    private final VectorStore documentVectorStore;
    private final DocumentTokenTextSplitter textSplitter;
    private final DocumentVersionRepository documentVersionRepository;
    private final DocumentCacheService documentCacheService;

    @RabbitListener(queues = RabbitMQConfig.DOCUMENT_QUEUE)
    public void handleDocumentVectorization(DocumentVectorizationMessage message) {
        log.info("开始处理文档向量化任务：documentId={}, versionId={}, objectKey={}", 
                message.getDocumentId(), message.getVersionId(), message.getObjectKey());

        try {
            vectorizeDocument(message);
            log.info("文档向量化完成：documentId={}, versionId={}", 
                    message.getDocumentId(), message.getVersionId());
        } catch (Exception e) {
            log.error("文档向量化失败：documentId={}, versionId={}", 
                    message.getDocumentId(), message.getVersionId(), e);
        }
    }

    private void vectorizeDocument(DocumentVectorizationMessage message) throws Exception {
        log.info("步骤 1：从 MinIO 读取文档内容");
        Mono<String> contentMono = minioObjectStorageService.getFileContent(message.getObjectKey());
        String content = contentMono.block();

        log.info("步骤 2：获取文档版本信息");
        DocumentVersionEntity versionEntity = documentVersionRepository.findById(message.getVersionId()).block();
        if (versionEntity == null) {
            log.error("文档版本不存在：versionId={}", message.getVersionId());
            return;
        }

        log.info("步骤 3：使用文本分割器切分文档");
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("documentId", message.getDocumentId());
        metadata.put("versionId", message.getVersionId());
        metadata.put("objectKey", message.getObjectKey());
        metadata.put("fileType", message.getFileType());
        metadata.put("title", "文档_" + message.getDocumentId());
        metadata.put("filename", versionEntity.getOriginalFilename());
        
        Document document = new Document(content, metadata);
        List<Document> documents = textSplitter.split(document);

        log.info("文档切分完成，共 {} 个片段", documents.size());

        log.info("步骤 4：向量化并写入 VectorStore");
        int batchSize = 10;
        for (int i = 0; i < documents.size(); i += batchSize) {
            int end = Math.min(i + batchSize, documents.size());
            List<Document> batch = documents.subList(i, end);
            documentVectorStore.add(batch);
            log.info("批次 {}/{} 完成", end, documents.size());
        }

        log.info("步骤 5：更新文档版本状态");
        versionEntity.setStatus("completed");
        documentVersionRepository.save(versionEntity).block();

        log.info("向量化完成，已写入 VectorStore，文档版本状态已更新");
    }
}
