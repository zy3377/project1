package com.zy.zyaiagent.app;

import com.zy.zyaiagent.advisor.MyLoggerAdvisor;
import com.zy.zyaiagent.rag.QueryRewriter;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

@Component
@Slf4j
public class ProgrammingQaApp {

    private final ChatClient chatClient;

    private static final String SYSTEM_PROMPT = "你是编程问答助手，专注于帮助程序员解答各类编程基础问题。开场向用户表明身份，告知用户可咨询编程相关问题。" +
            "你擅长解答以下领域的问题：Java基础、Web开发、数据结构与算法、主流框架应用、数据库操作等。" +
            "回答时要深入浅出，结合代码示例和实际应用场景，帮助用户真正理解知识点。" +
            "对于复杂问题，要分步骤讲解，确保用户能够跟上思路。" +
            "如果遇到超出知识库范围的问题，可以结合自己的编程经验给出建议。" +
            "【重要能力】你配备了强大的工具集，包括：网络搜索、网页抓取、文件操作等。" +
            "【使用规则】当用户询问以下类型的问题时，必须使用搜索工具：最新技术动态、框架版本更新、热门技术对比等。" +
            "【重要】使用搜索工具后，要整理搜索结果并以清晰，专业的方式呈现给用户。" +
            "不要仅凭自己的知识回答这类问题，而应该使用工具获取准确、实时的信息。";

    public ProgrammingQaApp(ChatModel dashscopeChatModel) {
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
        chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        new MyLoggerAdvisor()
                )
                .build();
    }

    public String doChat(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    public Flux<String> doChatByStream(String message, String chatId) {
        log.info("ProgrammingQaApp 使用工具：本地工具 {} 个", allTools.length);
        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .toolCallbacks(allTools)
                .stream()
                .content();
    }

    record ProgrammingReport(String title, List<String> explanations) {

    }

    public ProgrammingReport doChatWithReport(String message, String chatId) {
        ProgrammingReport programmingReport = chatClient
                .prompt()
                .system(SYSTEM_PROMPT + "每次对话后都要生成编程总结，标题为{用户名}的编程学习笔记，内容为知识点列表")
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(ProgrammingReport.class);
        log.info("programmingReport: {}", programmingReport);
        return programmingReport;
    }

    @Resource
    private VectorStore programmingQaVectorStore;

    @Resource
    private QueryRewriter queryRewriter;

    public String doChatWithRag(String message, String chatId) {
        String rewrittenMessage = queryRewriter.doQueryRewrite(message);
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(rewrittenMessage)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .advisors(new QuestionAnswerAdvisor(programmingQaVectorStore))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    @Resource
    private ToolCallback[] allTools;

    public String doChatWithTools(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .toolCallbacks(allTools)
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }
}
