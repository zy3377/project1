package com.zy.zyaiagent.tools;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 基于文档内容的智能问答工具
 */
public class DocumentQueryTool {

    private final VectorStore vectorStore;
    private final ChatModel chatModel;

    public DocumentQueryTool(VectorStore vectorStore, ChatModel chatModel) {
        this.vectorStore = vectorStore;
        this.chatModel = chatModel;
    }

    @Tool(description = "基于企业文档知识库进行智能问答，例如：根据现有部署文档回答具体操作问题")
    public String queryDocuments(
            @ToolParam(description = "用户的问题，例如：Spring Boot 部署到生产环境需要哪些步骤？") String question,
            @ToolParam(description = "最多检索多少篇相关文档，默认 5") Integer topK) {
        int k = (topK == null || topK <= 0) ? 5 : topK;
        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(k)
                .build();
        List<Document> documents = vectorStore.similaritySearch(request);
        if (documents == null || documents.isEmpty()) {
            return "当前知识库中没有找到足够的参考文档，无法回答该问题：" + question;
        }
        String context = documents.stream()
                .map(doc -> {
                    String title = String.valueOf(doc.getMetadata().getOrDefault("title", "未命名文档"));
                    String filename = String.valueOf(doc.getMetadata().getOrDefault("filename", ""));
                    return "【文档标题】" + title + "（" + filename + "）\n" + doc.getText();
                })
                .collect(Collectors.joining("\n\n-----------------------------\n\n"));

        String promptText = """
                你是企业内部文档助手。下面是若干篇与问题相关的文档内容，请严格基于这些内容进行回答。
                如果文档中没有提到的内容，请如实说明"文档中未明确给出"。
                
                用户问题：
                """ + question + """
                
                相关文档内容：
                """ + context + """
                
                请用结构化的方式回答，优先使用步骤列表或要点列表。
                """;

        UserMessage userMessage = new UserMessage(promptText);
        Prompt prompt = new Prompt(userMessage);
        return chatModel.call(prompt).getResult().getOutput().getText();
    }
}

