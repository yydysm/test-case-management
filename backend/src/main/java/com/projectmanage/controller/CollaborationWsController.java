package com.projectmanage.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 协作消息 WebSocket 控制器
 */
@Controller
@RequiredArgsConstructor
public class CollaborationWsController {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 客户端发送到 /app/collab/{projectId}
     * 服务端广播到 /topic/collab/{projectId}
     */
    @MessageMapping("/collab/{projectId}")
    public void send(@DestinationVariable Long projectId, Map<String, Object> body) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("projectId", projectId);
        payload.put("type", body.getOrDefault("type", "CHAT"));
        payload.put("content", body.getOrDefault("content", ""));
        payload.put("sender", body.getOrDefault("sender", ""));
        payload.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/collab/" + projectId, payload);
    }
}
