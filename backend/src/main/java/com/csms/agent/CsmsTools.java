package com.csms.agent;

import com.csms.dto.TicketCreateDTO;
import com.csms.entity.Order;
import com.csms.entity.Ticket;
import com.csms.service.OrderService;
import com.csms.service.TicketService;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * AI 客服 Agent 可调用的业务工具集。
 *
 * AgentScope 通过 @Tool 和 @ToolParam 注解自动生成 JSON Schema 供 LLM function-calling 使用。
 * CsmsToolContext 参数由 ToolExecutionContext 注入，不会出现在工具描述中。
 */
@Component
public class CsmsTools {

    private final OrderService orderService;
    private final TicketService ticketService;

    public CsmsTools(OrderService orderService, TicketService ticketService) {
        this.orderService = orderService;
        this.ticketService = ticketService;
    }

    // ==================== 订单工具 ====================

    @Tool(name = "query_order_by_no", description = "根据订单编号查询订单详情，返回订单状态、金额、商品、物流等信息")
    public String queryOrderByNo(
            @ToolParam(name = "order_no", description = "订单编号，格式如 ORD-20240101-00001") String orderNo,
            CsmsToolContext ctx) {
        try {
            Order order = orderService.getByOrderNo(orderNo);
            if (order == null) {
                return "未找到订单编号为 " + orderNo + " 的订单，请确认订单号是否正确。";
            }
            return formatOrder(order);
        } catch (Exception e) {
            return "查询订单失败: " + e.getMessage();
        }
    }

    @Tool(name = "query_order_by_id", description = "根据订单ID查询订单详情")
    public String queryOrderById(
            @ToolParam(name = "order_id", description = "订单ID（数字）") Long orderId,
            CsmsToolContext ctx) {
        try {
            Order order = orderService.getById(orderId);
            if (order == null) {
                return "未找到ID为 " + orderId + " 的订单。";
            }
            return formatOrder(order);
        } catch (Exception e) {
            return "查询订单失败: " + e.getMessage();
        }
    }

    @Tool(name = "query_logistics", description = "查询订单的物流状态和物流信息")
    public String queryLogistics(
            @ToolParam(name = "order_no", description = "订单编号") String orderNo,
            CsmsToolContext ctx) {
        try {
            Order order = orderService.getByOrderNo(orderNo);
            if (order == null) {
                return "未找到订单 " + orderNo + "，无法查询物流。";
            }
            if (!Set.of("SHIPPED", "COMPLETED").contains(order.getStatus())) {
                return "订单 " + orderNo + " 当前状态为【" + translateStatus(order.getStatus()) +
                        "】，尚未发货，暂无物流信息。";
            }
            return "订单 " + orderNo + " 物流信息：\n" +
                    "物流公司：" + (order.getShippingCompany() != null ? order.getShippingCompany() : "暂未填写") + "\n" +
                    "物流单号：" + (order.getTrackingNo() != null ? order.getTrackingNo() : "暂未填写") + "\n" +
                    "当前状态：" + translateStatus(order.getStatus()) + "\n" +
                    "（如需实时追踪，请前往物流公司官网查询）";
        } catch (Exception e) {
            return "查询物流失败: " + e.getMessage();
        }
    }

    @Tool(name = "apply_refund", description = "为用户申请订单退款。订单需处于已支付或已发货状态才可申请退款。")
    public String applyRefund(
            @ToolParam(name = "order_no", description = "需要退款的订单编号") String orderNo,
            @ToolParam(name = "reason", description = "退款原因") String reason,
            CsmsToolContext ctx) {
        try {
            Order order = orderService.getByOrderNo(orderNo);
            if (order == null) {
                return "未找到订单 " + orderNo + "，退款申请失败。";
            }
            if (!order.getUserId().equals(ctx.getUserId())) {
                return "该订单不属于当前用户，退款申请失败。";
            }
            if (!Set.of("PAID", "SHIPPED").contains(order.getStatus())) {
                return "订单当前状态为【" + translateStatus(order.getStatus()) + "】，不满足退款条件。" +
                        "仅已支付或已发货的订单可申请退款。";
            }
            orderService.applyRefund(order.getId(), reason);
            return "退款申请已成功提交！订单 " + orderNo + " 已进入退款审核流程，" +
                    "预计 3-5 个工作日处理完毕，退款将原路返回。";
        } catch (Exception e) {
            return "申请退款失败: " + e.getMessage();
        }
    }

    @Tool(name = "create_ticket", description = "为用户创建客服工单，记录需要人工处理的问题")
    public String createTicket(
            @ToolParam(name = "title", description = "工单标题，简要描述问题") String title,
            @ToolParam(name = "description", description = "问题的详细描述") String description,
            @ToolParam(name = "type", description = "工单类型: REFUND(退款), LOGISTICS(物流), QUALITY(质量), OTHER(其他)") String type,
            @ToolParam(name = "order_no", description = "关联的订单编号（可选，没有则传空字符串）") String orderNo,
            CsmsToolContext ctx) {
        try {
            TicketCreateDTO dto = new TicketCreateDTO();
            dto.setUserId(ctx.getUserId());
            dto.setUsername(ctx.getUsername());
            dto.setTitle(title);
            dto.setDescription(description);
            dto.setType(type);
            dto.setSessionId(ctx.getSessionId());
            dto.setPriority("MEDIUM");

            if (orderNo != null && !orderNo.isBlank()) {
                Order order = orderService.getByOrderNo(orderNo);
                if (order != null) {
                    dto.setOrderId(order.getId());
                    dto.setOrderNo(orderNo);
                }
            }

            Ticket ticket = ticketService.create(dto);
            return "工单已成功创建！工单编号：" + ticket.getTicketNo() +
                    "。我们的客服团队将尽快处理您的问题，感谢您的耐心等待。";
        } catch (Exception e) {
            return "创建工单失败: " + e.getMessage();
        }
    }

    // ==================== 辅助方法 ====================

    private String formatOrder(Order order) {
        return "订单信息：\n" +
                "订单编号：" + order.getOrderNo() + "\n" +
                "订单状态：" + translateStatus(order.getStatus()) + "\n" +
                "商品信息：" + order.getProductInfo() + "\n" +
                "订单金额：¥" + order.getTotalAmount() + "\n" +
                "收货人：" + order.getReceiverName() + "\n" +
                "收货地址：" + order.getReceiverAddress() + "\n" +
                "下单时间：" + order.getCreatedAt();
    }

    private String translateStatus(String status) {
        return switch (status) {
            case "PENDING_PAYMENT" -> "待支付";
            case "PAID"            -> "已支付";
            case "SHIPPED"         -> "已发货";
            case "COMPLETED"       -> "已完成";
            case "REFUNDING"       -> "退款中";
            case "REFUNDED"        -> "已退款";
            case "CANCELLED"       -> "已取消";
            default                -> status;
        };
    }
}
