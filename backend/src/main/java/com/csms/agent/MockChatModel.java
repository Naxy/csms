package com.csms.agent;

import io.agentscope.core.message.ContentBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.model.ChatResponse;
import io.agentscope.core.model.ChatUsage;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.ToolSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * dev 联调用的本地模拟模型。
 *
 * <p>实现 AgentScope 的 Model 接口，因此 ReActAgent 会像调用真实大模型一样
 * 发起 function-calling；工具由 AgentScope Toolkit 真正执行（订单/物流/退款/工单）。
 * 第二轮把工具执行结果包装成最终文本回复，结束 ReAct 循环。
 */
public class MockChatModel implements Model {

    private static final Logger log = LoggerFactory.getLogger(MockChatModel.class);
    private static final Pattern ORDER_NO = Pattern.compile("ORD-[0-9A-Za-z]+(?:-[0-9A-Za-z]+)+");

    private static final String DEFAULT_REFUND_ORDER = "ORD-20240602-00002";
    private static final String DEFAULT_LOGISTICS_ORDER = "ORD-20240601-00001";

    @Override
    public String getModelName() {
        return "csms-mock";
    }

    @Override
    public Flux<ChatResponse> stream(List<Msg> messages, List<ToolSchema> tools, GenerateOptions options) {
        String lastToolResult = findLastToolResult(messages);
        if (lastToolResult != null) {
            return Flux.just(textResponse("小智（模拟模型）：\n" + lastToolResult));
        }

        String userText = findLastUserText(messages);
        ToolCall call = decideTool(userText);
        boolean toolAvailable = call != null && tools != null && tools.stream()
                .anyMatch(t -> call.name().equals(t.getName()));
        if (!toolAvailable) {
            return Flux.just(textResponse(genericReply(userText)));
        }

        log.debug("[mock-llm] user={} -> tool={} input={}", userText, call.name(), call.input());
        return Flux.just(ChatResponse.builder()
                .id(UUID.randomUUID().toString())
                .content(List.of(ToolUseBlock.builder()
                        .id(UUID.randomUUID().toString())
                        .name(call.name())
                        .input(call.input())
                        .build()))
                .finishReason("tool_calls")
                .usage(usage(userText))
                .build());
    }

    /** 关键词路由：投诉/人工 -> 工单，退款 -> 退款，物流 -> 物流，订单号 -> 查订单。 */
    private ToolCall decideTool(String text) {
        if (text == null || text.isBlank()) return null;
        String orderNo = extractOrderNo(text);

        if (text.contains("人工") || text.contains("投诉")) {
            String title = text.contains("投诉") ? "用户投诉处理" : "转人工客服请求";
            return new ToolCall("create_ticket", Map.of(
                    "title", title,
                    "description", text,
                    "type", text.contains("投诉") ? "QUALITY" : "OTHER",
                    "order_no", orderNo == null ? "" : orderNo));
        }
        if (text.contains("退款")) {
            return new ToolCall("apply_refund", Map.of(
                    "order_no", orderNo == null ? DEFAULT_REFUND_ORDER : orderNo,
                    "reason", text));
        }
        if (text.contains("物流")) {
            return new ToolCall("query_logistics", Map.of(
                    "order_no", orderNo == null ? DEFAULT_LOGISTICS_ORDER : orderNo));
        }
        if ((text.contains("订单") || text.contains("查询")) && orderNo != null) {
            return new ToolCall("query_order_by_no", Map.of("order_no", orderNo));
        }
        return null;
    }

    private String genericReply(String text) {
        if (text == null || text.isBlank()) {
            return "您好，我是小智（模拟模型）。请输入您的问题，例如“查询订单 ORD-20240601-00001”。";
        }
        return "您好，我是小智（模拟模型）。当前可帮您查询订单/物流、申请退款或创建工单。"
                + "您说的是：“" + text + "”，如需人工协助请回复“转人工”。";
    }

    private String extractOrderNo(String text) {
        Matcher m = ORDER_NO.matcher(text);
        return m.find() ? m.group() : null;
    }

    private String findLastUserText(List<Msg> messages) {
        if (messages == null) return null;
        for (int i = messages.size() - 1; i >= 0; i--) {
            Msg msg = messages.get(i);
            if (msg.getRole() != MsgRole.USER) continue;
            StringBuilder sb = new StringBuilder();
            for (ContentBlock block : msg.getContent()) {
                if (block instanceof TextBlock tb && tb.getText() != null
                        && !tb.getText().contains("<system-reminder>")) {
                    sb.append(tb.getText());
                }
            }
            if (!sb.toString().isBlank()) return sb.toString().trim();
        }
        return null;
    }

    private String findLastToolResult(List<Msg> messages) {
        if (messages == null) return null;
        ToolResultBlock last = null;
        // 只看最后一轮用户消息之后产生的工具结果，避免把历史结果当成当前工具的返回
        for (int i = messages.size() - 1; i >= 0; i--) {
            Msg msg = messages.get(i);
            if (msg.getRole() == MsgRole.USER) break;
            for (ContentBlock block : msg.getContent()) {
                if (block instanceof ToolResultBlock r) {
                    last = r;
                    break;
                }
            }
            if (last != null) break;
        }
        if (last == null) return null;
        List<String> parts = new ArrayList<>();
        for (ContentBlock output : last.getOutput()) {
            if (output instanceof TextBlock tb && tb.getText() != null) parts.add(tb.getText());
        }
        return parts.isEmpty() ? null : String.join("\n", parts);
    }

    private ChatResponse textResponse(String text) {
        return ChatResponse.builder()
                .id(UUID.randomUUID().toString())
                .content(List.of(TextBlock.builder().text(text).build()))
                .finishReason("stop")
                .usage(ChatUsage.builder().inputTokens(10).outputTokens(20).time(0.01).build())
                .build();
    }

    private ChatUsage usage(String text) {
        return ChatUsage.builder()
                .inputTokens(text == null ? 0 : text.length())
                .outputTokens(16)
                .time(0.01)
                .build();
    }

    private record ToolCall(String name, Map<String, Object> input) {}
}
