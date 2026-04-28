package com.reactivestore.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Custom reactive authentication manager that validates JWT tokens
 * and creates authentication objects with the appropriate authorities.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationManager implements ReactiveAuthenticationManager {

    private final JwtService jwtService;

    @Override
    public Mono<Authentication> authenticate(Authentication authentication) {
        String token = authentication.getCredentials().toString();

        return Mono.just(token)
                .filter(jwtService::validateToken)
                .map(validToken -> {
                    String username = jwtService.extractUsername(validToken);
                    String role = jwtService.extractRole(validToken);

                    List<SimpleGrantedAuthority> authorities = List.of(
                            new SimpleGrantedAuthority("ROLE_" + role)
                    );

                    log.debug("Authenticated user: {} with role: {}", username, role);

                    return (Authentication) new UsernamePasswordAuthenticationToken(
                            username, null, authorities
                    );
                })
                .switchIfEmpty(Mono.empty());
    }
}
