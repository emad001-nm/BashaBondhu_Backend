package com.bashabondhu.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Adds browser/CDN-friendly Cache-Control headers to safe public GET APIs so
 * repeat navigations return instantly with stale-while-revalidate.
 */
@Component
public class PublicCacheHeaderFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            String path = request.getServletPath();
            String policy = cachePolicyFor(path);
            if (policy != null && !response.containsHeader(HttpHeaders.CACHE_CONTROL)) {
                response.setHeader(HttpHeaders.CACHE_CONTROL, policy);
            }
        }
        chain.doFilter(request, response);
    }

    private String cachePolicyFor(String path) {
        if (path.startsWith("/api/v1/locations")) {
            return "public, max-age=300, s-maxage=900, stale-while-revalidate=600";
        }
        if (path.startsWith("/api/v1/categories")) {
            return "public, max-age=180, s-maxage=600, stale-while-revalidate=300";
        }
        if (path.startsWith("/api/v1/public/homepage-meta")) {
            return "public, max-age=60, s-maxage=180, stale-while-revalidate=120";
        }
        if (path.startsWith("/api/v1/services/catalog")
                || "/api/v1/services".equals(path)
                || (path.startsWith("/api/v1/services") && path.endsWith("/details"))) {
            return "public, max-age=30, s-maxage=120, stale-while-revalidate=120";
        }
        if ("/api/v1/providers/featured".equals(path)
                || "/api/v1/providers/search".equals(path)
                || (path.startsWith("/api/v1/providers/") && (path.endsWith("/public") || path.endsWith("/profile")))) {
            return "public, max-age=30, s-maxage=120, stale-while-revalidate=60";
        }
        return null;
    }
}
