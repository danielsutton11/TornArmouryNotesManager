package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.domain.Role;
import com.dss.armoury.service.AccessService;
import com.dss.armoury.web.dto.Dtos.CouncilResponse;
import com.dss.armoury.web.dto.Dtos.Member;
import com.dss.armoury.web.dto.Dtos.UserIdRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CouncilController {

    private final AccessService access;

    public CouncilController(AccessService access) {
        this.access = access;
    }

    @GetMapping("/council")
    public CouncilResponse lists(AuthContext auth) {
        requireLeadership(auth);
        return new CouncilResponse(members(auth, Role.LEADERSHIP), members(auth, Role.COUNCIL));
    }

    @PostMapping("/leadership/add")
    public ResponseEntity<Void> addLeadership(@RequestBody UserIdRequest body, AuthContext auth) {
        requireLeadership(auth);
        access.add(auth.tenantId(), Role.LEADERSHIP, requireId(body), auth.userId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/leadership/remove")
    public ResponseEntity<Void> removeLeadership(@RequestBody UserIdRequest body, AuthContext auth) {
        requireLeadership(auth);
        long id = requireId(body);
        if (id == auth.userId() && members(auth, Role.LEADERSHIP).size() <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot remove the last leadership member");
        }
        access.remove(auth.tenantId(), Role.LEADERSHIP, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/council/add")
    public ResponseEntity<Void> addCouncil(@RequestBody UserIdRequest body, AuthContext auth) {
        requireLeadership(auth);
        access.add(auth.tenantId(), Role.COUNCIL, requireId(body), auth.userId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/council/remove")
    public ResponseEntity<Void> removeCouncil(@RequestBody UserIdRequest body, AuthContext auth) {
        requireLeadership(auth);
        access.remove(auth.tenantId(), Role.COUNCIL, requireId(body));
        return ResponseEntity.noContent().build();
    }

    private List<Member> members(AuthContext auth, Role role) {
        return access.byRole(auth.tenantId(), role).stream()
                .map(m -> new Member(m.getTornUserId(), m.getName() == null ? "" : m.getName()))
                .toList();
    }

    private long requireId(UserIdRequest body) {
        if (body == null || body.userId() == null || body.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid userId is required");
        }
        return body.userId();
    }

    private void requireLeadership(AuthContext auth) {
        if (auth == null || auth.role() != Role.LEADERSHIP) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Leadership access required");
        }
    }
}
