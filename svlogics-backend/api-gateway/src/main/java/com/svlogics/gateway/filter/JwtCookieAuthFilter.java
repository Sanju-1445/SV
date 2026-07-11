package com.svlogics.gateway.filter;

import com.svlogics.gateway.config.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

/**
 * Global filter that:
 * 1. Reads the access_token httpOnly cookie
 * 2. Validates the JWT
 * 3. Injects Authorization: Bearer <token> header for downstream services
 * 4. Enforces role-based access for admin routes
 *
 * Public paths (no JWT required) are whitelisted below.
 */
@Component
public class JwtCookieAuthFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtCookieAuthFilter.class);

    // Cookie names
    static final String ACCESS_TOKEN_COOKIE = "access_token";

    // Paths that do NOT require authentication
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/signup",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/api/v1/auth/refresh",
            "/actuator/health"
    );

    // Paths that allow public GET access (but require auth for POST/PUT/DELETE)
    private static final Set<String> PUBLIC_GET_PATHS_PREFIX = Set.of(
            "/api/v1/courses",
            "/api/v1/courses/categories"
    );

    // Paths that require ADMIN or SUPER_ADMIN role
    private static final String ADMIN_PATH_PREFIX = "/api/v1/admin";

    private final JwtUtil jwtUtil;

    public JwtCookieAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethod().name();

        // 1. Allow fully public paths
        if (isPublicPath(path, method)) {
            return chain.filter(exchange);
        }

        // 2. Extract JWT from cookie
        String token = extractTokenFromCookie(request);

        if (token == null) {
            log.debug("No access_token cookie on request to {}", path);
            return unauthorized(exchange.getResponse(), "Missing authentication token");
        }

        // 3. Validate JWT
        Claims claims = jwtUtil.parseToken(token);
        if (claims == null || jwtUtil.isTokenExpired(claims)) {
            log.debug("Invalid or expired JWT for path {}", path);
            return unauthorized(exchange.getResponse(), "Invalid or expired token");
        }

        String role = jwtUtil.getRole(claims);
        String userId = jwtUtil.getUserId(claims);

        // 4. Admin route — enforce ADMIN/SUPER_ADMIN role
        if (path.startsWith(ADMIN_PATH_PREFIX)) {
            if (!"ADMIN".equals(role) && !"SUPER_ADMIN".equals(role)) {
                log.warn("Access denied: user {} with role {} attempted to access admin path {}", userId, role, path);
                return forbidden(exchange.getResponse(), "Insufficient permissions");
            }
        }

        // 5. Inject Authorization header for downstream services
        ServerHttpRequest mutatedRequest = request.mutate()
                .header("Authorization", "Bearer " + token)
                .header("X-User-Id", userId)
                .header("X-User-Role", role != null ? role : "")
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private boolean isPublicPath(String path, String method) {
        // Fully public paths
        for (String publicPath : PUBLIC_PATHS) {
            if (path.equals(publicPath) || path.startsWith(publicPath + "/")) {
                return true;
            }
        }

        // Public GET paths (course browse, etc.)
        if ("GET".equalsIgnoreCase(method)) {
            for (String prefix : PUBLIC_GET_PATHS_PREFIX) {
                if (path.startsWith(prefix)) {
                    return true;
                }
            }
        }

        return false;
    }

    private String extractTokenFromCookie(ServerHttpRequest request) {
        MultiValueMap<String, HttpCookie> cookies = request.getCookies();
        List<HttpCookie> accessTokenCookies = cookies.get(ACCESS_TOKEN_COOKIE);
        if (accessTokenCookies != null && !accessTokenCookies.isEmpty()) {
            return accessTokenCookies.get(0).getValue();
        }
        // Also allow Authorization header as fallback (for inter-service calls)
        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    private Mono<Void> unauthorized(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json");
        var body = response.bufferFactory()
                .wrap(("{\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}").getBytes());
        return response.writeWith(Mono.just(body));
    }

    private Mono<Void> forbidden(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.FORBIDDEN);
        response.getHeaders().add("Content-Type", "application/json");
        var body = response.bufferFactory()
                .wrap(("{\"error\":\"Forbidden\",\"message\":\"" + message + "\"}").getBytes());
        return response.writeWith(Mono.just(body));
    }

    @Override
    public int getOrder() {
        return -100; // Run before routing filters
    }
}
