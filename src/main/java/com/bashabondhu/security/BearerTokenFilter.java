package com.bashabondhu.security;

import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.access.domain.AccessPermission;
import com.bashabondhu.access.persistence.UserAccessRoleRepository;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public class BearerTokenFilter extends OncePerRequestFilter {
    private final TokenService tokenService;
    private final UserAccountRepository users;
    private final UserAccessRoleRepository accessRoles;
    private final ManagerProfileRepository managerProfiles;
    private final AuthAuthorityCache authorityCache;

    public BearerTokenFilter(TokenService tokenService, UserAccountRepository users,
                             UserAccessRoleRepository accessRoles, ManagerProfileRepository managerProfiles,
                             AuthAuthorityCache authorityCache) {
        this.tokenService = tokenService;
        this.users = users;
        this.accessRoles = accessRoles;
        this.managerProfiles = managerProfiles;
        this.authorityCache = authorityCache;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        String method = request.getMethod();
        if ("POST".equalsIgnoreCase(method)
                && ("/api/v1/auth/login".equals(path)
                || "/api/v1/auth/register".equals(path)
                || "/api/v1/auth/google".equals(path)
                || "/api/v1/auth/admin/google".equals(path)
                || "/api/v1/auth/password-reset/request".equals(path)
                || "/api/v1/auth/password-reset/verify".equals(path)
                || "/api/v1/auth/password-reset/confirm".equals(path))) {
            return true;
        }
        if (!"GET".equalsIgnoreCase(method)) return false;

        if (path.startsWith("/api/v1/services/")
                || "/api/v1/services".equals(path)
                || path.startsWith("/api/v1/categories")
                || path.startsWith("/api/v1/locations")
                || "/api/v1/providers/featured".equals(path)
                || "/api/v1/providers/search".equals(path)
                || path.startsWith("/api/v1/public/")
                || path.startsWith("/actuator/health")) {
            return true;
        }

        String[] segments = path.split("/");
        return segments.length == 6
                && "api".equals(segments[1]) && "v1".equals(segments[2]) && "providers".equals(segments[3])
                && ("public".equals(segments[5]) || "profile".equals(segments[5]))
                || segments.length == 7
                && "api".equals(segments[1]) && "v1".equals(segments[2]) && "providers".equals(segments[3])
                && "portfolio".equals(segments[5]) && "image".equals(segments[6]);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                TokenService.TokenPrincipal token = tokenService.principal(header.substring(7));
                UUID userId = token.userId();
                AuthAuthorityCache.CachedPrincipal cached = authorityCache.get(userId);
                if (cached != null) {
                    if (cached.active() && cached.tokenVersion() == token.tokenVersion()) {
                        var authentication = new UsernamePasswordAuthenticationToken(userId, null, cached.authorities());
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                    chain.doFilter(request, response);
                    return;
                }
                UserAccount user = users.findById(userId).orElse(null);
                if (user != null && user.isActive()) {
                    var authorities = new java.util.LinkedHashSet<SimpleGrantedAuthority>();
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
                    if (user.getRole() == Role.ADMIN) {
                        for (AccessPermission permission : AccessPermission.values()) authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name()));
                    } else {
                        accessRoles.findPermissionsByUserId(user.getId())
                                .forEach(permission -> authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name())));
                    }
                    if (user.getRole() == Role.SERVICE_MANAGER) managerProfiles.findById(user.getId()).ifPresent(profile -> profile.getPermissions().forEach(permission -> {
                        String mapped = switch (permission) {
                            case BOOKINGS_VIEW -> "BOOKING_VIEW";
                            case BOOKINGS_MANAGE -> "BOOKING_MANAGE";
                            case BOOKING_ESCALATE -> "MANAGER_BOOKING_ESCALATE";
                            case QUOTATIONS_REVIEW -> "QUOTATION_VIEW";
                            case CUSTOMERS_VIEW -> "CUSTOMER_VIEW";
                            case PROVIDERS_VIEW -> "PROVIDER_VIEW";
                            case PROVIDER_REVIEW_RECOMMEND -> "MANAGER_PROVIDER_REVIEW_RECOMMEND";
                            case PROVIDER_MISCONDUCT_ESCALATE -> "MANAGER_PROVIDER_MISCONDUCT_ESCALATE";
                            case CUSTOMER_ABUSE_ESCALATE -> "MANAGER_CUSTOMER_ABUSE_ESCALATE";
                            case SERVICES_VIEW -> "MANAGER_SERVICE_VIEW";
                            case SERVICE_SUGGEST -> "MANAGER_SERVICE_SUGGEST";
                            case SERVICE_DESCRIPTION_UPDATE -> "MANAGER_SERVICE_DESCRIPTION_UPDATE";
                            case SERVICE_ACTIVATION_REQUEST -> "MANAGER_SERVICE_ACTIVATION_REQUEST";
                            case PRICING_VIEW -> "MANAGER_PRICING_VIEW";
                            case PRICING_SUGGEST -> "MANAGER_PRICING_SUGGEST";
                            case PRICING_ADJUST -> "MANAGER_PRICING_ADJUST";
                            case QUOTATIONS_MONITOR -> "MANAGER_QUOTATIONS_MONITOR";
                            case QUOTATION_ESCALATE -> "MANAGER_QUOTATION_ESCALATE";
                            case SERVICE_AREAS_VIEW -> "MANAGER_SERVICE_AREAS_VIEW";
                            case SERVICE_AREA_EXPANSION_RECOMMEND -> "MANAGER_SERVICE_AREA_EXPANSION_RECOMMEND";
                            case SCHEDULE_VIEW -> "MANAGER_SCHEDULE_VIEW";
                            case MISSED_APPOINTMENT_ESCALATE -> "MANAGER_MISSED_APPOINTMENT_ESCALATE";
                            case COMPLAINTS_MANAGE -> "DISPUTE_MANAGE";
                            case COMPLAINTS_VIEW -> "MANAGER_COMPLAINTS_VIEW";
                            case COMPLAINTS_ASSIGN -> "MANAGER_COMPLAINTS_ASSIGN";
                            case COMPLAINTS_NOTE -> "MANAGER_COMPLAINTS_NOTE";
                            case COMPLAINTS_ESCALATE -> "MANAGER_COMPLAINTS_ESCALATE";
                            case REFUNDS_VIEW -> "MANAGER_REFUNDS_VIEW";
                            case REFUNDS_RECOMMEND -> "MANAGER_REFUNDS_RECOMMEND";
                            case REFUNDS_ESCALATE -> "MANAGER_REFUNDS_ESCALATE";
                            case PROVIDER_PERFORMANCE_VIEW -> "MANAGER_PROVIDER_PERFORMANCE_VIEW";
                            case REVENUE_REPORT_VIEW -> "MANAGER_REVENUE_REPORT_VIEW";
                            case PROMOTIONS_VIEW -> "MANAGER_PROMOTIONS_VIEW";
                            case PROMOTION_REQUEST -> "MANAGER_PROMOTION_REQUEST";
                            case REPORTS_VIEW -> "REPORT_VIEW";
                        };
                        authorities.add(new SimpleGrantedAuthority("PERM_" + mapped));
                    }));
                    authorityCache.put(userId, true, user.getTokenVersion(), authorities);
                    if (user.getTokenVersion() == token.tokenVersion()) {
                        var authentication = new UsernamePasswordAuthenticationToken(user.getId(), null, authorities);
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                } else {
                    authorityCache.put(userId, false, user == null ? -1 : user.getTokenVersion(), java.util.Set.of());
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
