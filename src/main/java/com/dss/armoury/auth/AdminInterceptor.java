package com.dss.armoury.auth;

import com.dss.armoury.config.ArmouryProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Guards /api/admin/** with a single master key (X-Admin-Key == ADMIN_KEY).
 * Only the family administrator holds this.
 */
@Component
public class AdminInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AdminInterceptor.class);

    private final ArmouryProperties props;

    public AdminInterceptor(ArmouryProperties props) {
        this.props = props;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String expected = props.getAdminKey();
        if (expected == null || expected.isBlank()) {
            log.warn("ADMIN_KEY is not set — refusing all admin requests. Set it to manage tenants.");
            return reject(response);
        }
        String provided = request.getHeader("X-Admin-Key");
        if (provided == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8))) {
            return reject(response);
        }
        return true;
    }

    private boolean reject(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"Admin access required\"}");
        return false;
    }
}
