package com.csms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.csms.dto.TicketCreateDTO;
import com.csms.dto.TicketQueryDTO;
import com.csms.entity.Ticket;

public interface TicketService extends IService<Ticket> {

    Page<Ticket> page(TicketQueryDTO query);

    Ticket create(TicketCreateDTO dto);

    Ticket assign(Long id, Long agentId, String agentName);

    Ticket resolve(Long id, String resolution);

    Ticket close(Long id);

    Ticket updateStatus(Long id, String status);
}
