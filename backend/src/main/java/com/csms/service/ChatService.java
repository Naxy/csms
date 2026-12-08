package com.csms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.csms.entity.ChatMessage;
import com.csms.entity.ChatSession;

import java.util.List;

public interface ChatService extends IService<ChatSession> {

    ChatSession getOrCreateSession(Long userId, String username);

    ChatSession getSessionById(String sessionId);

    Page<ChatSession> listSessions(int page, int size, String status);

    List<ChatMessage> getMessages(String sessionId);

    ChatMessage saveMessage(String sessionId, String role, Long senderId,
                            String senderName, String content, String messageType);

    ChatSession takeOver(String sessionId, Long agentId, String agentName);

    ChatSession releaseToAI(String sessionId);

    ChatSession closeSession(String sessionId);

    void markRead(String sessionId);
}
