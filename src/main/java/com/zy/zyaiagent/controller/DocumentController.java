package com.zy.zyaiagent.controller;

import com.zy.zyaiagent.agent.DocumentAgent;
import com.zy.zyaiagent.agent.model.AgentState;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/ai/doc")
@Slf4j
public class DocumentController {

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel dashscopeChatModel;

    private final ConcurrentHashMap<String, DocumentAgent> agentSessions = new ConcurrentHashMap<>();

    @GetMapping(value = "/agent/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter doChatWithDocumentAgent(
            @RequestParam String message,
            @RequestParam(required = false) String chatId) {
        String finalChatId = (chatId == null || chatId.isEmpty()) ? UUID.randomUUID().toString() : chatId;
        
        DocumentAgent documentAgent = agentSessions.computeIfAbsent(finalChatId, 
                id -> new DocumentAgent(allTools, dashscopeChatModel));
        
        // 如果 Agent 状态不是 IDLE 或 RUNNING，重置为 IDLE
        if (documentAgent.getState() != AgentState.RUNNING && documentAgent.getState() != AgentState.IDLE) {
            documentAgent.setState(AgentState.IDLE);
            log.info("Agent 状态已从 {} 重置为 IDLE，可以处理新问题", documentAgent.getState());
        }
        
        SseEmitter emitter = documentAgent.runStream(message);
        
        emitter.onCompletion(() -> {
            // 不删除 Agent，保留会话以便下次使用
            log.info("会话 {} 完成，保留 Agent 实例", finalChatId);
        });

        emitter.onError(e -> {
            agentSessions.remove(finalChatId);
        });

        return emitter;
    }

    @PostMapping("/agent/chat/new")
    public String createNewChatSession() {
        String chatId = UUID.randomUUID().toString();
        DocumentAgent documentAgent = new DocumentAgent(allTools, dashscopeChatModel);
        agentSessions.put(chatId, documentAgent);
        return chatId;
    }

    @DeleteMapping("/agent/chat/{chatId}")
    public void endChatSession(@PathVariable String chatId) {
        agentSessions.remove(chatId);
    }

    @GetMapping("/agent/chat/{chatId}/status")
    public boolean isChatSessionActive(@PathVariable String chatId) {
        return agentSessions.containsKey(chatId);
    }
}

