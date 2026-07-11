package com.svlogics.auth.service;

import com.svlogics.auth.domain.RefreshToken;
import com.svlogics.auth.domain.User;
import com.svlogics.auth.domain.UserRole;
import com.svlogics.auth.domain.UserStatus;
import com.svlogics.auth.dto.*;
import com.svlogics.auth.exception.AuthException;
import com.svlogics.auth.repository.RefreshTokenRepository;
import com.svlogics.auth.repository.UserRepository;
import com.svlogics.auth.security.JwtTokenProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Transactional
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String RESET_TOKEN_PREFIX = "pwd_reset:";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final StringRedisTemplate redisTemplate;

    @Value("${jwt.refresh-token-expiry-days:7}")
    private int refreshTokenExpiryDays;

    @Value("${cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${cookie.domain:localhost}")
    private String cookieDomain;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtTokenProvider jwtTokenProvider,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            StringRedisTemplate redisTemplate) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.redisTemplate = redisTemplate;
    }

    /**
     * Register a new user. Default role: STUDENT.
     */
    public AuthResponse signup(SignupRequest request, HttpServletResponse response) {
        if (userRepository.existsByEmail(request.email())) {
            throw new AuthException("Email already registered");
        }

        User user = User.builder()
                .email(request.email().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(UserRole.STUDENT)
                .status(UserStatus.ACTIVE)
                .build();

        user = userRepository.save(user);
        log.info("New user registered: {} ({})", user.getEmail(), user.getId());

        issueTokensAndSetCookies(user, response);

        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatus(),
                "Registration successful");
    }

    /**
     * Authenticate and issue JWT + refresh token via httpOnly cookies.
     */
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (BadCredentialsException e) {
            throw new AuthException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.email().toLowerCase().trim())
                .orElseThrow(() -> new AuthException("User not found"));

        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new AuthException("Account suspended. Contact support.");
        }
        if (user.getStatus() == UserStatus.DELETED) {
            throw new AuthException("Account does not exist");
        }

        issueTokensAndSetCookies(user, response);

        log.info("User logged in: {}", user.getEmail());
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatus(),
                "Login successful");
    }

    /**
     * Rotate refresh token: validate old → revoke → issue new pair.
     */
    public AuthResponse refreshTokens(HttpServletRequest request, HttpServletResponse response) {
        String refreshTokenValue = extractRefreshTokenFromCookie(request);
        if (refreshTokenValue == null) {
            throw new AuthException("No refresh token");
        }

        String tokenHash = hashToken(refreshTokenValue);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new AuthException("Invalid refresh token"));

        if (!stored.isValid()) {
            // If token is already revoked, revoke ALL tokens for this user (token reuse detection)
            refreshTokenRepository.revokeAllUserTokens(stored.getUser());
            throw new AuthException("Refresh token reuse detected. Please login again.");
        }

        // Revoke old token and issue new pair
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = stored.getUser();
        issueTokensAndSetCookies(user, response);

        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatus(),
                "Token refreshed");
    }

    /**
     * Revoke refresh token and clear cookies.
     */
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshTokenValue = extractRefreshTokenFromCookie(request);
        if (refreshTokenValue != null) {
            String tokenHash = hashToken(refreshTokenValue);
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
        }
        clearCookies(response);
        log.info("User logged out");
    }

    /**
     * Initiate password reset — generates a token stored in Redis and logs the reset link.
     * (Real email sending deferred to Phase 2)
     */
    public void forgotPassword(ForgotPasswordRequest request) {
        // Always return success to prevent email enumeration
        userRepository.findByEmail(request.email().toLowerCase().trim()).ifPresent(user -> {
            String resetToken = UUID.randomUUID().toString();
            String key = RESET_TOKEN_PREFIX + resetToken;
            redisTemplate.opsForValue().set(key, user.getId().toString(), 15, TimeUnit.MINUTES);

            // TODO Phase 2: Send email with reset link
            log.info("PASSWORD RESET LINK (dev only): http://localhost:5173/reset-password?token={}", resetToken);
        });
    }

    /**
     * Complete password reset using the token from Redis.
     */
    public void resetPassword(ResetPasswordRequest request) {
        String key = RESET_TOKEN_PREFIX + request.token();
        String userIdStr = redisTemplate.opsForValue().get(key);
        if (userIdStr == null) {
            throw new AuthException("Invalid or expired reset token");
        }

        UUID userId = UUID.fromString(userIdStr);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException("User not found"));

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        // Revoke all refresh tokens after password change
        refreshTokenRepository.revokeAllUserTokens(user);

        // Remove Redis key
        redisTemplate.delete(key);
        log.info("Password reset for user: {}", user.getEmail());
    }

    /**
     * Get current user info from JWT (already validated by gateway).
     */
    @Transactional(readOnly = true)
    public AuthResponse getCurrentUser(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new AuthException("No authentication token");
        }
        String token = authHeader.substring(7);
        UUID userId = jwtTokenProvider.getUserId(token);
        if (userId == null) {
            throw new AuthException("Invalid token");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException("User not found"));
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatus(), "OK");
    }

    /**
     * Admin: change a user's role.
     */
    public AuthResponse changeUserRole(UUID userId, ChangeRoleRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException("User not found"));
        user.setRole(request.role());
        user = userRepository.save(user);
        log.info("Role changed for user {}: → {}", userId, request.role());
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatus(),
                "Role updated to " + request.role());
    }

    /**
     * Admin: suspend a user.
     */
    public void suspendUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthException("User not found"));
        user.setStatus(UserStatus.SUSPENDED);
        userRepository.save(user);
        // Revoke all active tokens
        refreshTokenRepository.revokeAllUserTokens(user);
        log.info("User suspended: {}", userId);
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private void issueTokensAndSetCookies(User user, HttpServletResponse response) {
        // Issue access token
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getEmail(), user.getRole());

        // Issue refresh token (random UUID, store hashed)
        String rawRefreshToken = UUID.randomUUID().toString();
        String tokenHash = hashToken(rawRefreshToken);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(LocalDateTime.now().plusDays(refreshTokenExpiryDays))
                .build();
        refreshTokenRepository.save(refreshToken);

        // Set httpOnly cookies
        setAccessTokenCookie(response, accessToken);
        setRefreshTokenCookie(response, rawRefreshToken);
    }

    private void setAccessTokenCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("access_token", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/");
        cookie.setMaxAge(15 * 60); // 15 minutes
        // SameSite must be set via header for full support
        String cookieHeader = String.format(
                "access_token=%s; Path=/; HttpOnly; Max-Age=%d; SameSite=Strict%s",
                token, 15 * 60, cookieSecure ? "; Secure" : "");
        response.addHeader("Set-Cookie", cookieHeader);
    }

    private void setRefreshTokenCookie(HttpServletResponse response, String token) {
        String cookieHeader = String.format(
                "refresh_token=%s; Path=/api/v1/auth/refresh; HttpOnly; Max-Age=%d; SameSite=Strict%s",
                token, refreshTokenExpiryDays * 24 * 60 * 60, cookieSecure ? "; Secure" : "");
        response.addHeader("Set-Cookie", cookieHeader);
    }

    private void clearCookies(HttpServletResponse response) {
        response.addHeader("Set-Cookie", "access_token=; Path=/; HttpOnly; Max-Age=0; SameSite=Strict");
        response.addHeader("Set-Cookie", "refresh_token=; Path=/api/v1/auth/refresh; HttpOnly; Max-Age=0; SameSite=Strict");
    }

    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "refresh_token".equals(c.getName()))
                .findFirst()
                .map(Cookie::getValue)
                .orElse(null);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
