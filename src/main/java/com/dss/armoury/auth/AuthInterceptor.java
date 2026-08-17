package com.dss.armoury.auth;

import com.dss.armoury.config.ArmouryProperties;
import com.dss.armoury.domain.Role;
import com.dss.armoury.domain.Tenant;
import com.dss.armoury.service.AccessService;
import com.dss.armoury.service.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Runs before every /api/** request except /api/admin/**:
 *   1. Map the armoury key (X-API-Key) to a tenant. No match → 401 (the client
 *      treats 401 here as "armoury key rejected" specifically).
 *   2. Resolve the caller's Torn identity (may be empty).
 *   3. Compute their role within that tenant, and whether they're a member of
 *      the tenant's faction.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final ArmouryProperties props;
    private final TornApiClient torn;
    private final AccessService accessService;
    private final TenantService tenantService;

    public AuthInterceptor(ArmouryProperties props, TornApiClient torn,
                           AccessService accessService, TenantService tenantService) {
        this.props = props;
        this.torn = torn;
        this.accessService = accessService;
        this.tenantService = tenantService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        String armouryKey = request.getHeader("X-API-Key");
        Optional<Tenant> tenantOpt = tenantService.resolveByKey(armouryKey);
        if (tenantOpt.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Invalid or missing armoury key\"}");
            return false;
        }
        Tenant tenant = tenantOpt.get();

        String tornKey = request.getHeader("X-Torn-API-Key");
        Optional<TornIdentity> identity = torn.resolve(tornKey);

        Role role = Role.READONLY;
        boolean factionBlocked = false;
        boolean gateOn = props.isRequireFactionMembership();

        if (identity.isPresent()) {
            TornIdentity id = identity.get();
            role = accessService.resolveRoleAndTouchName(tenant.getId(), id);
            if (gateOn && !inFaction(tenant, id)) {
                factionBlocked = true;
                role = Role.READONLY;
            }
        } else if (gateOn) {
            factionBlocked = true;
        }

        boolean canWrite = role.canWrite() && !factionBlocked;

        request.setAttribute(AuthContext.ATTR,
                new AuthContext(tenant.getId(), identity.orElse(null), role, canWrite, factionBlocked));
        return true;
    }

    private boolean inFaction(Tenant tenant, TornIdentity id) {
        return id.factionId() != null && id.factionId().equals(tenant.getFactionId());
    }
}
