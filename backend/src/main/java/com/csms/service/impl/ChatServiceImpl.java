package com.csms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.csms.entity.ChatMessage;
import com.csms.entity.ChatSession;
import com.csms.mapper.ChatMessageMapper;
import com.csms.mapper.ChatSessionMapper;
import com.csms.service.ChatService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChatServiceImpl extends ServiceImpl<ChatSessionMapper, ChatSession> implements ChatService {

    private final ChatMessageMapper messageMapper;

    public ChatServiceImpl(ChatMessageMapper messageMapper) {
        this.messageMapper = messageMapper;
    }

    @Override
    public ChatSession getOrCreateSession(Long userId, String username) {
        ChatSession session = getOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .ne(ChatSession::getStatus, "CLOSED")
                .orderByDesc(ChatSession::getUpdatedAt)
                .last("LIMIT 1"));
        if (session == null) {
            session = new ChatSession();
            session.setUserId(userId);
            session.setUsername(username);
            session.setStatus("AI_SERVING");
            session.setUnreadCount(0);
            save(session);
        }
        return session;
    }

    @Override
    public ChatSession getSessionById(String sessionId) {
        return getById(sessionId);
    }

    @Override
    public Page<ChatSession> listSessions(int page, int size, String status) {
        LambdaQueryWrapper<ChatSession> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(ChatSession::getStatus, status);
        }
        wrapper.orderByDesc(ChatSession::getLastMessageAt);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<ChatSession> p =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        return super.page(p, wrapper);
    }

    @Override
    public List<ChatMessage> getMessages(String sessionId) {
        return messageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByAsc(ChatMessage::getCreatedAt));
    }

    @Override
    public ChatMessage saveMessage(String sessionId, String role, Long senderId,
                                   String senderName, String content, String messageType) {
        ChatMessage msg = new ChatMessage();
        msg.setSessionId(sessionId);
        msg.setRole(role);
        msg.setSenderId(senderId);
        msg.setSenderName(senderName);
        msg.setContent(content);
        msg.setMessageType(messageType != null ? messageType : "TEXT");
        messageMapper.insert(msg);

        // 更新会话最后消息
        ChatSession session = getById(sessionId);
        if (session != null) {
            session.setLastMessage(content.length() > 50 ? content.substring(0, 50) + "..." : content);
            session.setLastMessageAt(LocalDateTime.now());
            if ("USER".equals(role)) {
                session.setUnreadCount(session.getUnreadCount() + 1);
            }
            updateById(session);
        }
        return msg;
    }

    @Override
    public ChatSession takeOver(String sessionId, Long agentId, String agentName) {
        ChatSession session = getById(sessionId);
        if (session == null) throw new IllegalArgumentException("会话不存在: " + sessionId);
        session.setStatus("HUMAN_SERVING");
        session.setAgentId(agentId);
        session.setAgentName(agentName);
        updateById(session);
        return session;
    }

    @Override
    public ChatSession releaseToAI(String sessionId) {
        ChatSession session = getById(sessionId);
        if (session == null) throw new IllegalArgumentException("会话不存在: " + sessionId);
        session.setStatus("AI_SERVING");
        session.setAgentId(null);
        session.setAgentName(null);
        updateById(session);
        return session;
    }

    @Override
    public ChatSession closeSession(String sessionId) {
        ChatSession session = getById(sessionId);
        if (session == null) throw new IllegalArgumentException("会话不存在: " + sessionId);
        session.setStatus("CLOSED");
        updateById(session);
        return session;
    }

    @Override
    public void markRead(String sessionId) {
        ChatSession session = getById(sessionId);
        if (session != null) {
            session.setUnreadCount(0);
            updateById(session);
        }
    }
}
