package com.projectmanage.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 执行进度推送服务
 */
@Service
@RequiredArgsConstructor
public class ExecutionPushService {

    private final SimpMessagingTemplate messagingTemplate;

    public void push(Long executionId, Map<String, Object> payload) {
        messagingTemplate.convertAndSend("/topic/execution/" + executionId, payload);
    }
}
