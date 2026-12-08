package com.csms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.csms.dto.OrderCreateDTO;
import com.csms.dto.OrderQueryDTO;
import com.csms.entity.Order;
import com.csms.mapper.OrderMapper;
import com.csms.service.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.Set;

@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    public Page<Order> page(OrderQueryDTO q) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(q.getStatus())) {
            wrapper.eq(Order::getStatus, q.getStatus());
        }
        if (q.getUserId() != null) {
            wrapper.eq(Order::getUserId, q.getUserId());
        }
        if (StringUtils.hasText(q.getOrderNo())) {
            wrapper.like(Order::getOrderNo, q.getOrderNo());
        }
        if (StringUtils.hasText(q.getKeyword())) {
            wrapper.and(w -> w.like(Order::getOrderNo, q.getKeyword())
                    .or().like(Order::getUsername, q.getKeyword())
                    .or().like(Order::getReceiverName, q.getKeyword()));
        }
        if (StringUtils.hasText(q.getStartTime())) {
            wrapper.ge(Order::getCreatedAt, LocalDateTime.parse(q.getStartTime(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        if (StringUtils.hasText(q.getEndTime())) {
            wrapper.le(Order::getCreatedAt, LocalDateTime.parse(q.getEndTime(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        wrapper.orderByDesc(Order::getCreatedAt);
        return super.page(new Page<>(q.getPage(), q.getSize()), wrapper);
    }

    @Override
    public Order getByOrderNo(String orderNo) {
        return getOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
    }

    @Override
    public Order create(OrderCreateDTO dto) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(dto.getUserId());
        order.setUsername(dto.getUsername());
        order.setReceiverName(dto.getReceiverName());
        order.setReceiverPhone(dto.getReceiverPhone());
        order.setReceiverAddress(dto.getReceiverAddress());
        order.setProductInfo(dto.getProductInfo());
        order.setTotalAmount(dto.getTotalAmount());
        order.setStatus("PENDING_PAYMENT");
        order.setRemark(dto.getRemark());
        save(order);
        return order;
    }

    @Override
    public Order update(Long id, Order order) {
        order.setId(id);
        updateById(order);
        return getById(id);
    }

    @Override
    public boolean delete(Long id) {
        return removeById(id);
    }

    @Override
    public Order transition(Long id, String targetStatus) {
        Order order = getById(id);
        if (order == null) throw new IllegalArgumentException("订单不存在: " + id);

        validateTransition(order.getStatus(), targetStatus);
        order.setStatus(targetStatus);
        updateById(order);
        return order;
    }

    @Override
    public Order applyRefund(Long orderId, String reason) {
        return transition(orderId, "REFUNDING");
    }

    private void validateTransition(String current, String target) {
        boolean allowed = switch (current) {
            case "PENDING_PAYMENT" -> Set.of("PAID", "CANCELLED").contains(target);
            case "PAID"            -> Set.of("SHIPPED", "REFUNDING").contains(target);
            case "SHIPPED"         -> Set.of("COMPLETED", "REFUNDING").contains(target);
            case "REFUNDING"       -> Set.of("REFUNDED").contains(target);
            default                -> false;
        };
        if (!allowed) {
            throw new IllegalStateException("不允许从 " + current + " 流转到 " + target);
        }
    }

    private String generateOrderNo() {
        String date = LocalDateTime.now().format(FMT);
        int rand = new Random().nextInt(99999);
        return String.format("ORD-%s-%05d", date, rand);
    }
}
