package com.csms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.csms.dto.OrderCreateDTO;
import com.csms.dto.OrderQueryDTO;
import com.csms.entity.Order;

public interface OrderService extends IService<Order> {

    Page<Order> page(OrderQueryDTO query);

    Order getByOrderNo(String orderNo);

    Order create(OrderCreateDTO dto);

    Order update(Long id, Order order);

    boolean delete(Long id);

    Order transition(Long id, String targetStatus);

    Order applyRefund(Long orderId, String reason);
}
