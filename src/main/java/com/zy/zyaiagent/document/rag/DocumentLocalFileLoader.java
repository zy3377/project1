package com.zy.zyaiagent.document.rag;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 企业文档加载器（本地目录）
 *
 * 说明：这是最小可落地版本，后续可以扩展为：
 * - 读取 MinIO 中的对象列表并加载
 * - 基于数据库元信息（文档表）加载指定版本内容
 */
@Component
@Slf4j
public class DocumentLocalFileLoader {

    /**
     * 从本地目录加载文档，支持 .md / .txt
     */
    public List<Document> loadFromDirectory(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            log.warn("Document local dir not found: {}", dir);
            return List.of();
        }
        List<Document> documents = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(dir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.endsWith(".md") || name.endsWith(".txt");
                    })
                    .forEach(path -> {
                        try {
                            String content = Files.readString(path, StandardCharsets.UTF_8);
                            Map<String, Object> metadata = new HashMap<>();
                            metadata.put("source", "local");
                            metadata.put("path", path.toAbsolutePath().toString());
                            metadata.put("filename", path.getFileName().toString());
                            metadata.put("title", guessTitle(path, content));
                            metadata.put("lastModified", getLastModified(path));
                            documents.add(new Document(content, metadata));
                        } catch (IOException e) {
                            log.warn("Failed to load document: {}", path, e);
                        }
                    });
        } catch (IOException e) {
            log.warn("Failed to walk dir: {}", dir, e);
        }
        return documents;
    }

    private String guessTitle(Path path, String content) {
        if (content != null) {
            for (String line : content.split("\n")) {
                String trimmed = line.trim();
                if (trimmed.startsWith("#")) {
                    return trimmed.replaceFirst("^#+\\s*", "").trim();
                }
                if (!trimmed.isEmpty()) {
                    break;
                }
            }
        }
        return path.getFileName().toString();
    }

    private long getLastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toInstant().toEpochMilli();
        } catch (IOException e) {
            return Instant.now().toEpochMilli();
        }
    }
}

