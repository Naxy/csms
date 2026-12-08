package com.csms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csms.dto.TicketCreateDTO;
import com.csms.dto.TicketQueryDTO;
import com.csms.entity.Ticket;
import com.csms.service.TicketService;
import com.csms.vo.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public Result<Page<Ticket>> list(TicketQueryDTO query) {
        return Result.ok(ticketService.page(query));
    }

    @GetMapping("/{id}")
    public Result<Ticket> getById(@PathVariable Long id) {
        Ticket ticket = ticketService.getById(id);
        return ticket != null ? Result.ok(ticket) : Result.fail(404, "工单不存在");
    }

    @PostMapping
    public Result<Ticket> create(@Valid @RequestBody TicketCreateDTO dto) {
        return Result.ok(ticketService.create(dto));
    }

    @PostMapping("/{id}/assign")
    public Result<Ticket> assign(@PathVariable Long id,
                                  @RequestBody Map<String, Object> body) {
        Long agentId = Long.valueOf(body.get("agentId").toString());
        String agentName = (String) body.get("agentName");
        return Result.ok(ticketService.assign(id, agentId, agentName));
    }

    @PostMapping("/{id}/resolve")
    public Result<Ticket> resolve(@PathVariable Long id,
                                   @RequestBody Map<String, String> body) {
        return Result.ok(ticketService.resolve(id, body.get("resolution")));
    }

    @PostMapping("/{id}/close")
    public Result<Ticket> close(@PathVariable Long id) {
        return Result.ok(ticketService.close(id));
    }

    @PutMapping("/{id}/status")
    public Result<Ticket> updateStatus(@PathVariable Long id,
                                        @RequestBody Map<String, String> body) {
        return Result.ok(ticketService.updateStatus(id, body.get("status")));
    }
}
