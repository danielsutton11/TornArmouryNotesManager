package com.dss.armoury.auth;

import com.dss.armoury.config.ArmouryProperties;
import com.dss.armoury.domain.Role;
import com.dss.armoury.service.AccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;

/**
 * Runs before every /api/** request:
 *   1. Reject a wrong/missing armoury key with 401 (the client treats 401 here as
 *      "armoury key rejected" specifically — never use it for other failures).
 *   2. Resolve the caller's Torn identity (may be empty).
 *   3. Compute their role from the access list and whether they're faction-blocked.
 * The result is stashed on the request for controllers to read.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);

    private final ArmouryProperties props;
    private final TornApiClient torn;
    private final AccessService accessService;

    private volatile boolean warnedFailOpen = false;

    public AuthInterceptor(ArmouryProperties props, TornApiClient torn, AccessService accessService) {
        this.props = props;
        this.torn = torn;
        this.accessService = accessService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        String provided = request.getHeader("X-API-Key");
        if (!armouryKeyValid(provided)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Invalid or missing armoury key\"}");
            return false;
        }

        String tornKey = request.getHeader("X-Torn-API-Key");
        Optional<TornIdentity> identity = torn.resolve(tornKey);

        Role role = Role.READONLY;
        boolean factionBlocked = false;

        boolean gateOn = props.isRequireFactionMembership() && factionConfigured();
        if (!factionConfigured() && props.isRequireFactionMembership() && !warnedFailOpen) {
            log.warn("require-faction-membership is on but faction-id is blank — "
                   + "membership gate is FAILING OPEN (everyone with the armoury key can read). "
                   + "Set FACTION_ID to close it.");
            warnedFailOpen = true;
        }

        if (identity.isPresent()) {
            TornIdentity id = identity.get();
            role = accessService.resolveRoleAndTouchName(id);
            if (gateOn && !inFaction(id)) {
                factionBlocked = true;
                role = Role.READONLY;
            }
        } else if (gateOn) {
            // Can't prove membership without an identity → treat as blocked.
            factionBlocked = true;
        }

        boolean canWrite = role.canWrite() && !factionBlocked;

        request.setAttribute(AuthContext.ATTR,
                new AuthContext(identity.orElse(null), role, canWrite, factionBlocked));
        return true;
    }

    private boolean armouryKeyValid(String provided) {
        String expected = props.getArmouryKey();
        if (expected == null || expected.isBlank()) {
            log.warn("ARMOURY_KEY is not set — rejecting all requests. Set it in your environment.");
            return false;
        }
        if (provided == null) return false;
        // Constant-time comparison to avoid leaking the key via timing.
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8));
    }

    private boolean factionConfigured() {
        return props.getFactionId() != null && props.getFactionId() > 0;
    }

    private boolean inFaction(TornIdentity id) {
        return id.factionId() != null && id.factionId().equals(props.getFactionId());
    }
}
