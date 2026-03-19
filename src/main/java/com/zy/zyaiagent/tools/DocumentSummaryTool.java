package com.zy.zyaiagent.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * 文档内容自动摘要工具
 */
@Slf4j
public class DocumentSummaryTool {

    private final ChatModel chatModel;

    public DocumentSummaryTool(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Tool(description = "对一段较长的文档内容进行自动摘要，提炼关键步骤和要点")
    public String summarizeDocument(
            @ToolParam(description = "需要被总结的文档内容，建议是若干篇文档的合并文本") String content,
            @ToolParam(description = "期望的摘要风格，例如：步骤化/要点式，可为空") String style) {
        if (content == null || content.isEmpty()) {
            return "没有可供总结的文档内容。";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("请阅读以下文档内容，并给出**详细、完整的中文摘要**。\n\n");
        sb.append("输出要求：\n");
        sb.append("1. **必须包含所有关键信息**：文档 ID、标题、核心技术点、重要参数、版本要求等元数据\n");
        sb.append("2. **结构化输出**：使用清晰的标题、列表、代码块等格式\n");
        sb.append("3. **详细而非简洁**：不要省略重要细节，确保用户能通过你的总结了解文档全貌\n");
        sb.append("4. **引用原文**：关键信息尽量引用原文的具体表述\n\n");
        
        if (style != null && !style.isEmpty()) {
            sb.append("摘要风格：").append(style).append("\n\n");
        } else {
            sb.append("请按以下结构输出：\n");
            sb.append("- 【文档概览】：列出所有文档的基本信息（ID、标题、核心主题）\n");
            sb.append("- 【技术要点】：详细列出每个文档的技术细节、版本要求、配置参数等\n");
            sb.append("- 【关键步骤】：如果文档包含操作流程，详细列出每个步骤\n");
            sb.append("- 【注意事项】：重要的使用限制、兼容性说明、最佳实践等\n");
            sb.append("- 【对比分析】：如果有多篇文档，对比它们的异同点\n\n");
        }
        sb.append("文档内容如下：\n").append(content);

        UserMessage userMessage = new UserMessage(sb.toString());
        Prompt prompt = new Prompt(userMessage);
        String summary = chatModel.call(prompt).getResult().getOutput().getText();
        log.info("文档总结完成，长度：{} 字符", summary.length());
        return summary;
    }
}

