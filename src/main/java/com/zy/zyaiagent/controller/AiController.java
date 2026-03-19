package com.zy.zyaiagent.controller;

import com.zy.zyaiagent.agent.YuManus;
import com.zy.zyaiagent.app.ProgrammingQaApp;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private ProgrammingQaApp programmingQaApp;

    @Resource
    private ToolCallback[] allTools;

    @Autowired(required = false)
    private ToolCallbackProvider toolCallbackProvider;

    @Resource
    private ChatModel dashscopeChatModel;

    /**
     * 流式调用 AI 编程问答助手（SSE）
     *
     * @param message
     * @param chatId
     * @return
     */
    @GetMapping("/programming_qa/chat/sse")
    public SseEmitter doChatWithProgrammingQa(String message, String chatId) {
        SseEmitter emitter = new SseEmitter(60000L);

        try {
            Flux<String> flux = programmingQaApp.doChatByStream(message, chatId);

            flux.subscribe(
                    content -> {
                        try {
                            emitter.send(content, MediaType.TEXT_PLAIN);
                        } catch (IOException e) {
                            emitter.completeWithError(e);
                        }
                    },
                    error -> {
                        emitter.completeWithError(error);
                    },
                    () -> {
                        try {
                            emitter.send("[DONE]", MediaType.TEXT_PLAIN);
                            emitter.complete();
                        } catch (IOException e) {
                            emitter.completeWithError(e);
                        }
                    }
            );
        } catch (Exception e) {
            emitter.completeWithError(e);
        }

        return emitter;
    }

    /**
     * 流式调用 Manus 超级智能体（同时使用本地工具 + MCP 工具）
     *
     * @param message
     * @return
     */
    @GetMapping("/manus/chat")
    public SseEmitter doChatWithManus(String message) {
        if (toolCallbackProvider == null) {
            YuManus yuManus = new YuManus(allTools, dashscopeChatModel);
            return yuManus.runStream(message);
        }

        ToolCallback[] localTools = allTools;
        ToolCallback[] mcpTools = toolCallbackProvider.getToolCallbacks();

        ToolCallback[] allToolsWithMcp = new ToolCallback[localTools.length + mcpTools.length];
        System.arraycopy(localTools, 0, allToolsWithMcp, 0, localTools.length);
        System.arraycopy(mcpTools, 0, allToolsWithMcp, localTools.length, mcpTools.length);

        YuManus yuManus = new YuManus(allToolsWithMcp, dashscopeChatModel);
        return yuManus.runStream(message);
    }
}
