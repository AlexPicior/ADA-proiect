package com.example.parking.alert;

import com.example.parking.user.AuthSessionService.SessionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@CrossOrigin(origins = "*")
public class AvailabilityAlertController {
    @Autowired
    private AvailabilityAlertRepository repo;

    @GetMapping("/user/{userId}")
    public List<AvailabilityAlert> getUserAlerts(@PathVariable Long userId,
                                                 @RequestAttribute("authSession") SessionInfo authSession) {
        if (!"ADMIN".equalsIgnoreCase(authSession.role()) && !authSession.userId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return repo.findByUserId(userId);
    }

    @PostMapping
    public AvailabilityAlert subscribe(@RequestBody AvailabilityAlert alert,
                                       @RequestAttribute("authSession") SessionInfo authSession) {
        if (!"ADMIN".equalsIgnoreCase(authSession.role()) && !authSession.userId().equals(alert.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return repo.save(alert);
    }

    @DeleteMapping("/{id}")
    public void unsubscribe(@PathVariable Long id,
                            @RequestAttribute("authSession") SessionInfo authSession) {
        AvailabilityAlert alert = repo.findById(id).orElse(null);
        if (alert != null && !"ADMIN".equalsIgnoreCase(authSession.role()) && !authSession.userId().equals(alert.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        repo.deleteById(id);
    }
}
