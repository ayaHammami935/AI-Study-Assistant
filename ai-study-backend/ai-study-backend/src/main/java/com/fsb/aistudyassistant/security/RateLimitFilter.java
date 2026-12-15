package com.fsb.aistudyassistant.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Limite les appels /api/ai/** (cout Gemini) : N requetes par minute et par utilisateur. */
public class RateLimitFilter extends OncePerRequestFilter {
    private final int maxPerMinute;
    private final Map<Long, Deque<Long>> hits = new ConcurrentHashMap<>();

    public RateLimitFilter(int maxPerMinute) {
        this.maxPerMinute = maxPerMinute;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/ai/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Object principal = auth == null ? null : auth.getPrincipal();
        if (!(principal instanceof Long)) {
            chain.doFilter(request, response);
            return;
        }
        Long userId = (Long) principal;
        long now = System.currentTimeMillis();
        Deque<Long> window = hits.computeIfAbsent(userId, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > 60_000) {
                window.pollFirst();
            }
            allowed = window.size() < maxPerMinute;
            if (allowed) window.addLast(now);
        }
        if (!allowed) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\":\"Trop de requetes IA, reessaie dans une minute\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
