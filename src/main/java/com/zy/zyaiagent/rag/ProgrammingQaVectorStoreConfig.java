package com.zy.zyaiagent.rag;

import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ProgrammingQaVectorStoreConfig {

    private static final Logger log = LoggerFactory.getLogger(ProgrammingQaVectorStoreConfig.class);

    @Resource
    private ProgrammingQaDocumentLoader programmingQaDocumentLoader;

    @Bean
    VectorStore programmingQaVectorStore(EmbeddingModel dashscopeEmbeddingModel) {
        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(dashscopeEmbeddingModel).build();
        List<Document> documentList = programmingQaDocumentLoader.loadMarkdowns();
        
        if (documentList != null && !documentList.isEmpty()) {
            simpleVectorStore.add(documentList);
            log.info("编程问答文档加载成功，共 {} 篇文档", documentList.size());
        } else {
            log.warn("未找到编程问答文档，请检查 resources/document 目录下是否有 markdown 文件");
        }
        
        return simpleVectorStore;
    }
}
