package com.csms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csms.dto.OrderCreateDTO;
import com.csms.dto.OrderQueryDTO;
import com.csms.entity.Order;
import com.csms.service.OrderService;
import com.csms.vo.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Result<Page<Order>> list(OrderQueryDTO query) {
        return Result.ok(orderService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Order> getById(@PathVariable Long id) {
        Order order = orderService.getById(id);
        return order != null ? Result.ok(order) : Result.fail(404, "订单不存在");
    }

    @PostMapping
    public Result<Order> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<Order> update(@PathVariable Long id, @RequestBody Order order) {
        return Result.ok(orderService.update(id, order));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        orderService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/transition")
    public Result<Order> transition(@PathVariable Long id,
                                     @RequestBody Map<String, String> body) {
        String targetStatus = body.get("status");
        return Result.ok(orderService.transition(id, targetStatus));
    }

    @PostMapping("/{id}/refund")
    public Result<Order> applyRefund(@PathVariable Long id,
                                      @RequestBody Map<String, String> body) {
        return Result.ok(orderService.applyRefund(id, body.get("reason")));
    }
}
