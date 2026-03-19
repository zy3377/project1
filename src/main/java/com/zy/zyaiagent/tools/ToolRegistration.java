package com.zy.zyaiagent.tools;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolRegistration {

    @Value("${search-api.api-key}")
    private String searchApiKey;

    private final VectorStore documentVectorStore;
    private final ChatModel dashscopeChatModel;

    public ToolRegistration(VectorStore documentVectorStore, ChatModel dashscopeChatModel) {
        this.documentVectorStore = documentVectorStore;
        this.dashscopeChatModel = dashscopeChatModel;
    }

    @Bean
    public ToolCallback[] allTools() {
        FileOperationTool fileOperationTool = new FileOperationTool();
        WebSearchTool webSearchTool = new WebSearchTool(searchApiKey);
        WebScrapingTool webScrapingTool = new WebScrapingTool();
        ResourceDownloadTool resourceDownloadTool = new ResourceDownloadTool();
        TerminalOperationTool terminalOperationTool = new TerminalOperationTool();
        PDFGenerationTool pdfGenerationTool = new PDFGenerationTool();
        TerminateTool terminateTool = new TerminateTool();
        
        DocumentSearchTool documentSearchTool = new DocumentSearchTool(documentVectorStore);
        DocumentQueryTool documentQueryTool = new DocumentQueryTool(documentVectorStore, dashscopeChatModel);
        DocumentSummaryTool documentSummaryTool = new DocumentSummaryTool(dashscopeChatModel);
        
        return ToolCallbacks.from(
                fileOperationTool,
                webSearchTool,
                webScrapingTool,
                resourceDownloadTool,
                terminalOperationTool,
                pdfGenerationTool,
                terminateTool,
                documentSearchTool,
                documentQueryTool,
                documentSummaryTool
        );
    }
}
