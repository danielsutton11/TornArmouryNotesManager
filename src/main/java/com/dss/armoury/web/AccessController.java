package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.web.dto.Dtos.AccessCheckResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AccessController {

    @GetMapping("/access-check")
    public AccessCheckResponse accessCheck(AuthContext auth) {
        // Armoury key was already validated by the interceptor (else 401). This
        // just reports the caller's role so the client can render read-only vs
        // editable UI. Faction-blocked callers come back as read-only here and
        // are refused actual note data by NotesController.
        return new AccessCheckResponse(
                auth.role().apiValue(),
                auth.canWrite(),
                auth.userId(),
                auth.name());
    }
}
