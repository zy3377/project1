package com.zy.zyaiagent.document.rag;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 企业文档向量库配置（PgVector 持久化）
 */
@Configuration
@Slf4j
public class DocumentVectorStoreConfig {

    @Value("${document.ingest.local-dir:./data/enterprise-docs}")
    private String localDir;

    @Resource
    private DocumentLocalFileLoader documentLocalFileLoader;

    @Resource
    private DocumentTokenTextSplitter documentTokenTextSplitter;

    @Bean(name = "documentVectorStore")
    public VectorStore documentVectorStore(JdbcTemplate jdbcTemplate, EmbeddingModel dashscopeEmbeddingModel) {
        PgVectorStore vectorStore = PgVectorStore.builder(jdbcTemplate, dashscopeEmbeddingModel)
                .initializeSchema(true)
                .build();

        log.info("documentVectorStore 初始化完成，使用 PgVector 持久化存储");

        return vectorStore;
    }
}

