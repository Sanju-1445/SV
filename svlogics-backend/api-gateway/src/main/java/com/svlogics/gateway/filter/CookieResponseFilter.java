package com.svlogics.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Intercepts auth-service login/signup responses:
 * - Reads accessToken + refreshToken from response body JSON
 * - Sets them as httpOnly cookies
 * - Strips the raw tokens from the response body (replaces with sanitized response)
 *
 * For the BFF pattern: the frontend never sees raw JWT values.
 *
 * NOTE: This filter uses a simplified approach for MVP —
 * the auth-service deliberately returns Set-Cookie headers directly
 * so the gateway can forward them. This avoids the complexity of
 * body rewriting in reactive streams for MVP.
 *
 * The auth-service sets cookies in its response; the gateway
 * simply passes them through (the filter is a no-op passthrough for now).
 * The auth-service is configured to set httpOnly cookies directly.
 */
@Component
public class CookieResponseFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // For MVP: auth-service sets the httpOnly cookies directly in its response.
        // Gateway passes them through transparently.
        // In Phase 2, we can intercept and rewrite body here if needed.
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -50;
    }
}
