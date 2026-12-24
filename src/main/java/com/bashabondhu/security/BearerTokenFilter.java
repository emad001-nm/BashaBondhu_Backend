package com.bashabondhu.security;

import com.bashabondhu.auth.domain.UserAccount;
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

    public BearerTokenFilter(TokenService tokenService, UserAccountRepository users,
                             UserAccessRoleRepository accessRoles, ManagerProfileRepository managerProfiles) {
        this.tokenService = tokenService;
        this.users = users;
        this.accessRoles = accessRoles;
        this.managerProfiles = managerProfiles;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                UUID userId = UUID.fromString(tokenService.subject(header.substring(7)));
                UserAccount user = users.findById(userId).orElse(null);
                if (user != null && user.isActive()) {
                    var authorities = new java.util.LinkedHashSet<SimpleGrantedAuthority>();
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
                    if (user.getRole().name().equals("ADMIN")) {
                        for (AccessPermission permission : AccessPermission.values()) authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name()));
                    }
                    accessRoles.findPermissionsByUserId(user.getId()).forEach(permission -> authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name())));
                    managerProfiles.findById(user.getId()).ifPresent(profile -> profile.getPermissions().forEach(permission -> {
                        String mapped = switch (permission) {
                            case BOOKINGS_VIEW -> "BOOKING_VIEW";
                            case BOOKINGS_MANAGE -> "BOOKING_MANAGE";
                            case QUOTATIONS_REVIEW -> "QUOTATION_VIEW";
                            case CUSTOMERS_VIEW -> "CUSTOMER_VIEW";
                            case PROVIDERS_VIEW -> "PROVIDER_VIEW";
                            case COMPLAINTS_MANAGE -> "DISPUTE_MANAGE";
                            case REPORTS_VIEW -> "REPORT_VIEW";
                        };
                        authorities.add(new SimpleGrantedAuthority("PERM_" + mapped));
                    }));
                    var authentication = new UsernamePasswordAuthenticationToken(user.getId(), null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
