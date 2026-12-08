package com.csms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.csms.dto.TicketCreateDTO;
import com.csms.dto.TicketQueryDTO;
import com.csms.entity.Ticket;
import com.csms.mapper.TicketMapper;
import com.csms.service.TicketService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

@Service
public class TicketServiceImpl extends ServiceImpl<TicketMapper, Ticket> implements TicketService {

    @Override
    public Page<Ticket> page(TicketQueryDTO q) {
        LambdaQueryWrapper<Ticket> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(q.getStatus()))   wrapper.eq(Ticket::getStatus, q.getStatus());
        if (StringUtils.hasText(q.getType()))     wrapper.eq(Ticket::getType, q.getType());
        if (StringUtils.hasText(q.getPriority())) wrapper.eq(Ticket::getPriority, q.getPriority());
        if (q.getUserId() != null)                wrapper.eq(Ticket::getUserId, q.getUserId());
        if (q.getAssignedTo() != null)            wrapper.eq(Ticket::getAssignedTo, q.getAssignedTo());
        if (StringUtils.hasText(q.getKeyword())) {
            wrapper.and(w -> w.like(Ticket::getTitle, q.getKeyword())
                    .or().like(Ticket::getTicketNo, q.getKeyword()));
        }
        wrapper.orderByDesc(Ticket::getCreatedAt);
        return super.page(new Page<>(q.getPage(), q.getSize()), wrapper);
    }

    @Override
    public Ticket create(TicketCreateDTO dto) {
        Ticket ticket = new Ticket();
        ticket.setTicketNo(generateTicketNo());
        ticket.setOrderId(dto.getOrderId());
        ticket.setOrderNo(dto.getOrderNo());
        ticket.setUserId(dto.getUserId());
        ticket.setUsername(dto.getUsername());
        ticket.setTitle(dto.getTitle());
        ticket.setDescription(dto.getDescription());
        ticket.setType(dto.getType());
        ticket.setPriority(dto.getPriority() != null ? dto.getPriority() : "MEDIUM");
        ticket.setStatus("OPEN");
        ticket.setSessionId(dto.getSessionId());
        save(ticket);
        return ticket;
    }

    @Override
    public Ticket assign(Long id, Long agentId, String agentName) {
        Ticket ticket = getById(id);
        if (ticket == null) throw new IllegalArgumentException("工单不存在: " + id);
        ticket.setAssignedTo(agentId);
        ticket.setAssignedToName(agentName);
        ticket.setStatus("IN_PROGRESS");
        updateById(ticket);
        return ticket;
    }

    @Override
    public Ticket resolve(Long id, String resolution) {
        Ticket ticket = getById(id);
        if (ticket == null) throw new IllegalArgumentException("工单不存在: " + id);
        ticket.setResolution(resolution);
        ticket.setStatus("RESOLVED");
        updateById(ticket);
        return ticket;
    }

    @Override
    public Ticket close(Long id) {
        Ticket ticket = getById(id);
        if (ticket == null) throw new IllegalArgumentException("工单不存在: " + id);
        ticket.setStatus("CLOSED");
        updateById(ticket);
        return ticket;
    }

    @Override
    public Ticket updateStatus(Long id, String status) {
        Ticket ticket = getById(id);
        if (ticket == null) throw new IllegalArgumentException("工单不存在: " + id);
        ticket.setStatus(status);
        updateById(ticket);
        return ticket;
    }

    private String generateTicketNo() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int rand = new Random().nextInt(99999);
        return String.format("TKT-%s-%05d", date, rand);
    }
}
