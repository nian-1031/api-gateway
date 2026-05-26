package com.gateway.security;

import com.gateway.entity.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Component
public class SessionAuthFilter extends OncePerRequestFilter {

    public static final String SESSION_USER_KEY = "currentUser";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain chain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            User user = (User) session.getAttribute(SESSION_USER_KEY);
            if (user != null) {
                String role = switch (user.getRole()) {
                    case 0 -> "ROLE_ROOT";
                    case 1 -> "ROLE_ADMIN";
                    default -> "ROLE_USER";
                };
                List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                    new SimpleGrantedAuthority(role));
                UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
                // Store user in request for easy access
                request.setAttribute("user", user);
            }
        }
        chain.doFilter(request, response);
    }

    public static User getCurrentUser(HttpServletRequest request) {
        return (User) request.getAttribute("user");
    }

    public static boolean isAdmin(User user) {
        return user != null && user.getRole() <= 1;
    }

    public static boolean isRoot(User user) {
        return user != null && user.getRole() == 0;
    }
}
