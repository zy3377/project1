package com.zy.zyaiagent.agent;

import cn.hutool.core.util.StrUtil;
import com.zy.zyaiagent.agent.model.AgentState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 抽象基础代理类，用于管理代理状态和执行流程。
 * <p>
 * 提供状态转换、内存管理和基于步骤的执行循环的基础功能。
 * 子类必须实现 step 方法。
 */
@Slf4j
public abstract class BaseAgent {

    // 核心属性
    private String name;

    // 提示词
    private String systemPrompt;
    private String nextStepPrompt;

    // 代理状态
    private AgentState state = AgentState.IDLE;

    // 执行步骤控制
    private int currentStep = 0;
    private int maxSteps = 10;

    // LLM 大模型
    private ChatClient chatClient;

    // Memory 记忆（需要自主维护会话上下文）
    private List<Message> messageList = new ArrayList<>();

    /**
     * 获取 ChatClient
     */
    protected ChatClient getChatClient() {
        return this.chatClient;
    }

    /**
     * 设置 ChatClient
     */
    public void setChatClient(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /**
     * 获取系统提示词
     */
    protected String getSystemPrompt() {
        return this.systemPrompt;
    }

    /**
     * 设置系统提示词
     */
    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    /**
     * 获取下一步提示词
     */
    protected String getNextStepPrompt() {
        return this.nextStepPrompt;
    }

    /**
     * 设置下一步提示词
     */
    public void setNextStepPrompt(String nextStepPrompt) {
        this.nextStepPrompt = nextStepPrompt;
    }

    /**
     * 获取代理名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 设置代理名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取代理状态
     */
    public AgentState getState() {
        return this.state;
    }

    /**
     * 设置代理状态
     */
    public void setState(AgentState state) {
        this.state = state;
    }

    /**
     * 获取当前步骤
     */
    public int getCurrentStep() {
        return this.currentStep;
    }

    /**
     * 获取消息列表
     */
    public List<Message> getMessageList() {
        return this.messageList;
    }

    /**
     * 运行代理
     *
     * @param userPrompt 用户提示词
     * @return 执行结果
     */
    public String run(String userPrompt) {
        // 1、基础校验
        if (this.state != AgentState.IDLE) {
            throw new RuntimeException("Cannot run agent from state: " + this.state);
        }
        if (StrUtil.isBlank(userPrompt)) {
            throw new RuntimeException("Cannot run agent with empty user prompt");
        }
        // 2、执行，更改状态
        this.state = AgentState.RUNNING;
        // 记录消息上下文
        messageList.add(new UserMessage(userPrompt));
        // 保存结果列表
        List<String> results = new ArrayList<>();
        try {
            // 执行循环
            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                int stepNumber = i + 1;
                currentStep = stepNumber;
                log.info("Executing step {}/{}", stepNumber, maxSteps);
                // 单步执行
                String stepResult = step();
                String result = "Step " + stepNumber + ": " + stepResult;
                results.add(result);
            }
            // 检查是否超出步骤限制
            if (currentStep >= maxSteps) {
                state = AgentState.FINISHED;
                results.add("Terminated: Reached max steps (" + maxSteps + ")");
            }
            return String.join("\n", results);
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("error executing agent", e);
            return "执行错误" + e.getMessage();
        } finally {
            // 3、清理资源
            this.cleanup();
        }
    }

    /**
     * 运行代理（流式输出）
     *
     * @param userPrompt 用户提示词
     * @return 执行结果
     */
    public SseEmitter runStream(String userPrompt) {
        // 创建一个超时时间较长的 SseEmitter
        SseEmitter sseEmitter = new SseEmitter(300000L); // 5 分钟超时
        // 使用线程异步处理，避免阻塞主线程
        CompletableFuture.runAsync(() -> {
            // 1、基础校验
            try {
                if (this.state != AgentState.IDLE) {
                    sseEmitter.send("错误：无法从状态运行代理：" + this.state);
                    sseEmitter.complete();
                    return;
                }
                if (StrUtil.isBlank(userPrompt)) {
                    sseEmitter.send("错误：不能使用空提示词运行代理");
                    sseEmitter.complete();
                    return;
                }
            } catch (Exception e) {
                sseEmitter.completeWithError(e);
            }
            // 2、执行，更改状态
            this.state = AgentState.RUNNING;
            // 记录消息上下文
            messageList.add(new UserMessage(userPrompt));
            // 保存结果列表
            List<String> results = new ArrayList<>();
            try {
                // 执行循环
                for (int i = 0; i < maxSteps && state != AgentState.FINISHED && state != AgentState.ERROR; i++) {
                    int stepNumber = i + 1;
                    currentStep = stepNumber;
                    log.info("Executing step {}/{}", stepNumber, maxSteps);
                    // 单步执行
                    String stepResult = step();
                    String result = "Step " + stepNumber + ": " + stepResult;
                    results.add(result);
                    // 不发送中间步骤到前端，只记录日志
                    // sseEmitter.send(result);  // 注释掉，不发送 Step 信息
                    
                    // 关键：如果状态变为 FINISHED，立即退出循环
                    if (state == AgentState.FINISHED) {
                        log.info("任务已完成，退出循环");
                        break;
                    }
                }
                // 检查是否超出步骤限制
                if (currentStep >= maxSteps && state != AgentState.FINISHED) {
                    state = AgentState.FINISHED;
                    results.add("Terminated: Reached max steps (" + maxSteps + ")");
                    // sseEmitter.send("执行结束：达到最大步骤（" + maxSteps + "）");  // 不发送
                }
                
                // 如果状态是 FINISHED，需要从消息历史中提取最终回答
                if (state == AgentState.FINISHED) {
                    // 获取最后一条助手消息作为最终回答
                    List<Message> messages = getMessageList();
                    String finalAnswer = extractFinalAnswer(messages);
                    if (StrUtil.isNotBlank(finalAnswer)) {
                        log.info("=== 最终回答（长度：{} 字符）===", finalAnswer.length());
                        
                        // 使用 Flux 流式输出
                        Flux<String> flux = Flux.fromArray(finalAnswer.split("(?<=\n)"))
                                .filter(chunk -> !chunk.trim().isEmpty())
                                .delayElements(Duration.ofMillis(50));
                        
                        // 订阅 Flux 并发送到 SSE
                        flux.subscribe(
                            chunk -> {
                                try {
                                    sseEmitter.send(chunk);
                                } catch (IOException e) {
                                    log.error("发送流式数据失败：{}", e.getMessage());
                                }
                            },
                            error -> {
                                log.error("流式输出错误：{}", error.getMessage());
                            },
                            () -> {
                                log.info("最终回答已流式发送到前端");
                                // 重置状态为 IDLE，等待下一个任务
                                this.state = AgentState.IDLE;
                                log.info("状态已重置为 IDLE，等待下一个任务");
                                sseEmitter.complete();
                            }
                        );
                        
                        // 等待 Flux 完成（防止方法提前返回）
                        try {
                            Thread.sleep(finalAnswer.length() * 50L + 1000);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return; // 直接返回，不执行后面的 complete()
                    } else {
                        log.warn("未能提取到最终回答");
                        sseEmitter.send("未找到相关信息");
                    }
                }
                
                // 正常完成（这会触发前端的 onerror，但我们会在前端忽略）
                sseEmitter.complete();
                log.info("SSE 连接已关闭");

            } catch (Exception e) {
                state = AgentState.ERROR;
                log.error("error executing agent", e);
                try {
                    sseEmitter.send("执行错误：" + e.getMessage());
                    sseEmitter.complete();
                } catch (IOException ex) {
                    sseEmitter.completeWithError(ex);
                }
            } finally {
                // 3、清理资源
                this.cleanup();
            }
        });

        // 设置超时回调
        sseEmitter.onTimeout(() -> {
            this.state = AgentState.ERROR;
            this.cleanup();
            log.warn("SSE connection timeout");
        });
        // 设置完成回调
        sseEmitter.onCompletion(() -> {
            // 直接重置为 IDLE，允许处理下一个问题
            this.state = AgentState.IDLE;
            this.cleanup();
            log.info("SSE 连接已完成，状态已重置为 IDLE，可以处理下一个问题");
        });
        return sseEmitter;
    }

    /**
     * 定义单个步骤
     *
     * @return
     */
    public abstract String step();

    /**
     * 清理资源
     */
    protected void cleanup() {
        // 子类可以重写此方法来清理资源
    }

    /**
     * 从消息历史中提取最终回答
     * 
     * @param messages 消息列表
     * @return 最终回答内容
     */
    private String extractFinalAnswer(List<Message> messages) {
        // 倒序遍历，找到最后一条 AssistantMessage（应该包含结构化回答）
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message msg = messages.get(i);
            if (msg instanceof org.springframework.ai.chat.messages.AssistantMessage assistantMsg) {
                String text = assistantMsg.getText();
                // 跳过包含终止工具的消息，返回最后一条有效回答
                if (StrUtil.isNotBlank(text) && !text.contains("doTerminate")) {
                    return text.trim();
                }
            }
        }
        return null;
    }
}
