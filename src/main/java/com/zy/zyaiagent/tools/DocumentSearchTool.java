package com.zy.zyaiagent.tools;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 基于向量检索的文档搜索工具
 */
public class DocumentSearchTool {

    private final VectorStore vectorStore;

    public DocumentSearchTool(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Tool(description = "搜索企业文档，支持按分类、标签过滤")
    public String searchDocuments(
            @ToolParam(description = "搜索关键词") String query,
            @ToolParam(description = "分类 ID（可选）") Long categoryId,
            @ToolParam(description = "标签列表（可选）") List<String> tags,
            @ToolParam(description = "最多返回多少篇文档，默认 10") Integer topK) {
        int k = (topK == null || topK <= 0) ? 10 : topK;
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(k)
                .build();
        List<Document> documents = vectorStore.similaritySearch(request);
        if (documents == null || documents.isEmpty()) {
            return "没有在知识库中找到与【" + query + "】相关的文档。";
        }
        // 返回完整字段，让 AI 能看到完整内容
        return documents.stream()
                .map(doc -> {
                    String title = String.valueOf(doc.getMetadata().getOrDefault("title", "未命名文档"));
                    String filename = String.valueOf(doc.getMetadata().getOrDefault("filename", ""));
                    String documentId = String.valueOf(doc.getMetadata().getOrDefault("documentId", ""));
                    String snippet = doc.getText();
                    // 不截断 snippet，让 AI 获取完整信息
                    return String.format(
                            "{\"title\":\"%s\",\"documentId\":\"%s\",\"snippet\":\"%s\",\"note\":\"这是向量数据库中的文档片段，不是本地文件，无法直接读取\"}",
                            escapeJson(title),
                            escapeJson(documentId),
                            escapeJson(snippet)
                    );
                })
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String escapeJson(String s) {
        return s == null ? "" : s.replace("\"", "\\\"").replace("\n", "\\n");
    }
}

