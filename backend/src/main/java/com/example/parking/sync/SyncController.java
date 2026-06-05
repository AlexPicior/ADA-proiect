package com.example.parking.sync;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
@CrossOrigin(origins = "*")
public class SyncController {
    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @GetMapping("/export")
    public Map<String, Object> exportData(@RequestAttribute("authSession") Object authSession) {
        return syncService.exportData();
    }

    @GetMapping("/status")
    public Map<String, Object> status(@RequestAttribute("authSession") Object authSession) {
        return syncService.getStatus();
    }

    @PostMapping("/import")
    public Map<String, Object> importData(@RequestAttribute("authSession") Object authSession,
                                          @RequestBody Map<String, Object> payload) {
        String operationId = payload.get("operationId") instanceof String ? (String) payload.get("operationId") : null;
        String sourceNode = payload.get("sourceNode") instanceof String ? (String) payload.get("sourceNode") : "manual-import";
        return syncService.importData(payload, operationId, sourceNode);
    }

    // Backward-compatible endpoint that behaves as import.
    @PostMapping
    public Map<String, Object> receiveSync(@RequestAttribute("authSession") Object authSession,
                                           @RequestBody Map<String, Object> payload) {
        String operationId = payload.get("operationId") instanceof String ? (String) payload.get("operationId") : null;
        String sourceNode = payload.get("sourceNode") instanceof String ? (String) payload.get("sourceNode") : "legacy-sync";
        return syncService.importData(payload, operationId, sourceNode);
    }

    @PostMapping("/with-peer")
    public Map<String, Object> syncWithPeer(@RequestAttribute("authSession") Object authSession,
                                            @RequestBody Map<String, String> payload) {
        String peerBaseUrl = payload.get("peerBaseUrl");
        String peerBearerToken = payload.get("peerBearerToken");
        String sourceNode = payload.get("sourceNode");
        if (peerBaseUrl == null || peerBaseUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "peerBaseUrl is required");
        }
        try {
            return syncService.syncWithPeer(peerBaseUrl.trim(), peerBearerToken, sourceNode);
        } catch (Exception ex) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("peer", peerBaseUrl);
            error.put("message", ex.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, error.toString());
        }
    }
}
