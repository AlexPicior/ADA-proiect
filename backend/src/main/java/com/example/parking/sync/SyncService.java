package com.example.parking.sync;

import com.example.parking.ParkingSpot;
import com.example.parking.ParkingSpotRepository;
import com.example.parking.notification.Notification;
import com.example.parking.notification.NotificationRepository;
import com.example.parking.reservation.Reservation;
import com.example.parking.reservation.ReservationRepository;
import com.example.parking.user.DefaultAccounts;
import com.example.parking.user.User;
import com.example.parking.user.UserRepository;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class SyncService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ParkingSpotRepository parkingSpotRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ConcurrentHashMap<String, LocalDateTime> processedOperations = new ConcurrentHashMap<>();
    private final AtomicLong totalSyncRequests = new AtomicLong(0);
    private final AtomicLong successfulSyncRequests = new AtomicLong(0);
    private final AtomicLong duplicateSyncRequests = new AtomicLong(0);
    private volatile Map<String, Object> lastSyncResult = Map.of();

    public Map<String, Object> exportData() {
        Map<String, Object> result = new HashMap<>();
        result.put("exportedAt", LocalDateTime.now());
        result.put("conflictPolicy", "SOURCE_WINS_BY_ID");
        result.put("users", userRepository.findAll().stream()
                .filter(user -> DefaultAccounts.isManagedEmail(user.getEmail()))
                .toList());
        result.put("reservations", reservationRepository.findAll());
        result.put("parkingSpots", parkingSpotRepository.findAll());
        result.put("notifications", notificationRepository.findAll());
        return result;
    }

    public Map<String, Object> importData(Map<String, Object> payload, String operationId, String sourceNode) {
        totalSyncRequests.incrementAndGet();
        String safeOperationId = (operationId == null || operationId.isBlank()) ? UUID.randomUUID().toString() : operationId.trim();
        String safeSourceNode = (sourceNode == null || sourceNode.isBlank()) ? "unknown" : sourceNode.trim();

        if (processedOperations.containsKey(safeOperationId)) {
            duplicateSyncRequests.incrementAndGet();
            Map<String, Object> duplicateResult = new HashMap<>();
            duplicateResult.put("status", "duplicate");
            duplicateResult.put("operationId", safeOperationId);
            duplicateResult.put("sourceNode", safeSourceNode);
            duplicateResult.put("syncedAt", LocalDateTime.now());
            duplicateResult.put("conflictPolicy", "SOURCE_WINS_BY_ID");
            lastSyncResult = duplicateResult;
            return duplicateResult;
        }

        int syncedUsers = syncUsers(payload.get("users"));
        int syncedReservations = syncReservations(payload.get("reservations"));
        int syncedSpots = syncParkingSpots(payload.get("parkingSpots"));
        int syncedNotifications = syncNotifications(payload.get("notifications"));

        processedOperations.put(safeOperationId, LocalDateTime.now());
        trimProcessedOperations();
        successfulSyncRequests.incrementAndGet();

        Map<String, Object> result = new HashMap<>();
        result.put("status", "ok");
        result.put("operationId", safeOperationId);
        result.put("sourceNode", safeSourceNode);
        result.put("syncedUsers", syncedUsers);
        result.put("syncedReservations", syncedReservations);
        result.put("syncedParkingSpots", syncedSpots);
        result.put("syncedNotifications", syncedNotifications);
        result.put("conflictPolicy", "SOURCE_WINS_BY_ID");
        result.put("syncedAt", LocalDateTime.now());
        lastSyncResult = result;
        return result;
    }

    public Map<String, Object> syncWithPeer(String peerBaseUrl, String peerBearerToken, String sourceNode) {
        String normalizedBaseUrl = peerBaseUrl.endsWith("/")
                ? peerBaseUrl.substring(0, peerBaseUrl.length() - 1)
                : peerBaseUrl;

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        if (peerBearerToken != null && !peerBearerToken.isBlank()) {
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + peerBearerToken.trim());
        }
        HttpEntity<Void> request = new HttpEntity<>(headers);

        @SuppressWarnings("unchecked")
        ResponseEntity<Map> response = restTemplate.exchange(
                normalizedBaseUrl + "/api/sync/export",
                HttpMethod.GET,
                request,
                Map.class
        );
        Map<String, Object> exportPayload = response.getBody();

        if (exportPayload == null) {
            throw new IllegalStateException("Peer returned empty sync payload.");
        }

        Map<String, Object> importResult = importData(exportPayload, UUID.randomUUID().toString(), sourceNode);
        importResult.put("peer", normalizedBaseUrl);
        return importResult;
    }

    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("conflictPolicy", "SOURCE_WINS_BY_ID");
        status.put("idempotency", "operationId");
        status.put("processedOperationIds", processedOperations.size());
        status.put("totalSyncRequests", totalSyncRequests.get());
        status.put("successfulSyncRequests", successfulSyncRequests.get());
        status.put("duplicateSyncRequests", duplicateSyncRequests.get());
        status.put("lastSyncResult", lastSyncResult);
        status.put("reportedAt", LocalDateTime.now());
        return status;
    }

    private int syncUsers(Object rawUsers) {
        List<User> importedUsers = convertList(rawUsers, User.class);
        int synced = 0;

        for (User candidate : importedUsers) {
            if (!DefaultAccounts.isManagedEmail(candidate.getEmail())) {
                continue;
            }

            User existing = userRepository.findByEmail(candidate.getEmail());
            if (existing == null) {
                userRepository.save(candidate);
            } else {
                existing.setUsername(candidate.getUsername());
                existing.setRole(candidate.getRole());
                if (candidate.getPassword() != null && !candidate.getPassword().isBlank()) {
                    existing.setPassword(candidate.getPassword());
                }
                userRepository.save(existing);
            }
            synced++;
        }

        return synced;
    }

    private int syncReservations(Object rawReservations) {
        List<Reservation> imported = convertList(rawReservations, Reservation.class);
        for (Reservation candidate : imported) {
            if (candidate.getId() == null) {
                continue;
            }
            Reservation existing = reservationRepository.findById(candidate.getId()).orElse(null);
            if (existing == null) {
                reservationRepository.save(candidate);
            } else {
                existing.setUserId(candidate.getUserId());
                existing.setParkingSpotId(candidate.getParkingSpotId());
                existing.setStartTime(candidate.getStartTime());
                existing.setEndTime(candidate.getEndTime());
                reservationRepository.save(existing);
            }
        }
        return imported.size();
    }

    private int syncParkingSpots(Object rawSpots) {
        List<ParkingSpot> imported = convertList(rawSpots, ParkingSpot.class);
        for (ParkingSpot candidate : imported) {
            if (candidate.getId() == null) {
                continue;
            }
            ParkingSpot existing = parkingSpotRepository.findById(candidate.getId()).orElse(null);
            if (existing == null) {
                parkingSpotRepository.save(candidate);
            } else {
                existing.setSpotId(candidate.getSpotId());
                existing.setZone(candidate.getZone());
                existing.setLatitude(candidate.getLatitude());
                existing.setLongitude(candidate.getLongitude());
                existing.setHourlyRate(candidate.getHourlyRate());
                existing.setCapacity(candidate.getCapacity());
                existing.setAvailableCount(candidate.getAvailableCount());
                parkingSpotRepository.save(existing);
            }
        }
        return imported.size();
    }

    private int syncNotifications(Object rawNotifications) {
        List<Notification> imported = convertList(rawNotifications, Notification.class);
        for (Notification candidate : imported) {
            if (candidate.getId() == null) {
                continue;
            }
            Notification existing = notificationRepository.findById(candidate.getId()).orElse(null);
            if (existing == null) {
                notificationRepository.save(candidate);
            } else {
                existing.setUserId(candidate.getUserId());
                existing.setMessage(candidate.getMessage());
                existing.setTimestamp(candidate.getTimestamp());
                existing.setRead(candidate.isRead());
                notificationRepository.save(existing);
            }
        }
        return imported.size();
    }

    private <T> List<T> convertList(Object raw, Class<T> clazz) {
        if (raw == null) {
            return List.of();
        }
        JavaType listType = objectMapper.getTypeFactory().constructCollectionType(List.class, clazz);
        return objectMapper.convertValue(raw, listType);
    }

    private void trimProcessedOperations() {
        if (processedOperations.size() <= 2000) {
            return;
        }
        List<Map.Entry<String, LocalDateTime>> entries = new ArrayList<>(processedOperations.entrySet());
        entries.sort(Map.Entry.comparingByValue());
        int toRemove = processedOperations.size() - 1500;
        for (int i = 0; i < toRemove && i < entries.size(); i++) {
            processedOperations.remove(entries.get(i).getKey());
        }
    }
}