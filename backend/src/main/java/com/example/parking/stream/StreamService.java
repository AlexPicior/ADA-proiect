package com.example.parking.stream;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class StreamService {
    private final List<SseEmitter> globalEmitters = new CopyOnWriteArrayList<>();
    private final Map<Long, List<SseEmitter>> userEmitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(0L);
        globalEmitters.add(emitter);

        if (userId != null) {
            userEmitters.computeIfAbsent(userId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);
        }

        emitter.onCompletion(() -> removeEmitter(emitter, userId));
        emitter.onTimeout(() -> removeEmitter(emitter, userId));
        emitter.onError(ex -> removeEmitter(emitter, userId));

        sendEvent(emitter, "connected", Map.of("connectedAt", LocalDateTime.now().toString()));
        return emitter;
    }

    public void publishGlobalRefresh(String reason) {
        publishTo(globalEmitters, "refresh", Map.of("scope", "global", "reason", reason, "timestamp", LocalDateTime.now().toString()));
    }

    public void publishUserRefresh(Long userId, String reason) {
        if (userId == null) {
            return;
        }
        List<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        publishTo(emitters, "refresh", Map.of("scope", "user", "userId", userId, "reason", reason, "timestamp", LocalDateTime.now().toString()));
    }

    private void publishTo(List<SseEmitter> emitters, String eventName, Map<String, Object> payload) {
        List<SseEmitter> failed = new ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                sendEvent(emitter, eventName, payload);
            } catch (Exception ex) {
                failed.add(emitter);
            }
        }
        emitters.removeAll(failed);
    }

    private void sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to send SSE event", ex);
        }
    }

    private void removeEmitter(SseEmitter emitter, Long userId) {
        globalEmitters.remove(emitter);
        if (userId != null) {
            List<SseEmitter> emitters = userEmitters.get(userId);
            if (emitters != null) {
                emitters.remove(emitter);
                if (emitters.isEmpty()) {
                    userEmitters.remove(userId);
                }
            }
        }
    }
}