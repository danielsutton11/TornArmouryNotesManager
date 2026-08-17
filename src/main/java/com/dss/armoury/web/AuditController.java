package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.domain.Role;
import com.dss.armoury.service.AuditService;
import com.dss.armoury.web.dto.Dtos.AuditDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AuditController {

    private final AuditService audit;

    public AuditController(AuditService audit) {
        this.audit = audit;
    }

    /**
     * Backend-only change history. Leadership only — regular members never see this.
     * Examples:
     *   /api/audit?itemKey=armouryid:12345   (everything that happened to one item)
     *   /api/audit?actorId=1561637&sinceHours=168   (one person, last week)
     */
    @GetMapping("/audit")
    public List<AuditDto> audit(@RequestParam(required = false) String itemKey,
                                @RequestParam(required = false) Long actorId,
                                @RequestParam(required = false) Integer sinceHours,
                                @RequestParam(required = false, defaultValue = "200") int limit,
                                AuthContext auth) {
        if (auth == null || auth.role() != Role.LEADERSHIP) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Leadership access required");
        }
        Instant since = sinceHours == null ? null
                : Instant.now().minus(sinceHours, ChronoUnit.HOURS);
        return audit.query(itemKey, actorId, since, limit).stream()
                .map(AuditDto::from)
                .toList();
    }
}
