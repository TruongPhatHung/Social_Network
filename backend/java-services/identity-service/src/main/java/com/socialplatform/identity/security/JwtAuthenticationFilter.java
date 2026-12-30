package com.socialplatform.identity.security;

import com.socialplatform.identity.domain.Account;
import com.socialplatform.identity.domain.AccountStatus;
import com.socialplatform.identity.infrastructure.AccountRepository;
import com.socialplatform.identity.infrastructure.RedisAuthStateStore;
import io.jsonwebtoken.Claims;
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
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AccountRepository accountRepository;
    private final RedisAuthStateStore redisAuthStateStore;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AccountRepository accountRepository,
            RedisAuthStateStore redisAuthStateStore) {
        this.jwtService = jwtService;
        this.accountRepository = accountRepository;
        this.redisAuthStateStore = redisAuthStateStore;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            try {
                Claims claims = jwtService.parseAccessToken(token);
                String tokenType = claims.get("type", String.class);
                if (!"ACCESS".equalsIgnoreCase(tokenType)) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                UUID accountId = UUID.fromString(claims.getSubject());
                Object verObj = claims.get("ver");
                long tokenVersion = (verObj instanceof Number n) ? n.longValue() : 0L;
                boolean mfaClaim = Boolean.TRUE.equals(claims.get("mfa", Boolean.class));

                Account account = accountRepository.findById(accountId).orElse(null);
                if (account != null) {
                    Instant now = Instant.now();
                    if (account.isSuspensionExpired(now)) {
                        account.unsuspend(now);
                        accountRepository.save(account);
                        redisAuthStateStore.clearSuspended(account.getId());
                    }

                    if (account.getStatus() == AccountStatus.ACTIVE
                            && tokenVersion >= account.getTokenVersion()) {
                        boolean effectiveMfa = mfaClaim && account.isTotpEnabled();
                        var principal = new IdentityPrincipal(
                                account.getId(),
                                account.getUsername(),
                                account.getRole(),
                                effectiveMfa,
                                account.getTokenVersion()
                        );
                        var authority = new SimpleGrantedAuthority("ROLE_" + account.getRole().name());
                        var authentication = new UsernamePasswordAuthenticationToken(
                                principal, null, List.of(authority));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}