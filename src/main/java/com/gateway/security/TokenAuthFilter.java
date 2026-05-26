package com.gateway.security;

import com.gateway.entity.Token;
import com.gateway.repository.TokenRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class TokenAuthFilter extends OncePerRequestFilter {

    private final TokenRepository tokenRepository;

    public TokenAuthFilter(TokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain chain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String key = authHeader.substring(7);
            Optional<Token> tokenOpt = tokenRepository.findByKey(key);
            if (tokenOpt.isPresent()) {
                Token token = tokenOpt.get();
                if (token.getStatus() == 1) { // enabled
                    request.setAttribute("token", token);
                }
            }
        }
        chain.doFilter(request, response);
    }

    public static Token getCurrentToken(HttpServletRequest request) {
        return (Token) request.getAttribute("token");
    }
}
