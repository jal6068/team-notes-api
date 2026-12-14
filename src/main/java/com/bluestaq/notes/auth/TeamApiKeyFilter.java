package com.bluestaq.notes.auth;

import com.bluestaq.notes.TeamApiKeyProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TeamApiKeyFilter extends OncePerRequestFilter {
    private static final Pattern NOTES_PATH = Pattern.compile("^/api/teams/([^/]+)/notes(?:/.*)?$");

    private final Map<String, String> teamApiKeys;
    private final ObjectMapper objectMapper;

    public TeamApiKeyFilter(TeamApiKeyProperties properties, ObjectMapper objectMapper) {
        this.teamApiKeys = parseKeys(properties.getTeamApiKeys());
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !NOTES_PATH.matcher(request.getRequestURI().substring(request.getContextPath().length())).matches();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        Matcher matcher = NOTES_PATH.matcher(path);
        if (!matcher.matches() || !hasValidKey(matcher.group(1), request.getHeader("X-Team-API-Key"))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), Map.of(
                    "type", "about:blank",
                    "title", "Unauthorized",
                    "status", HttpServletResponse.SC_UNAUTHORIZED,
                    "detail", "A valid team API key is required.",
                    "instance", request.getRequestURI()
            ));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean hasValidKey(String teamId, String providedKey) {
        String expectedKey = teamApiKeys.get(teamId);
        if (expectedKey == null || providedKey == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static Map<String, String> parseKeys(String configuredKeys) {
        if (configuredKeys == null || configuredKeys.isBlank()) {
            throw new IllegalStateException("Configure at least one team API key using NOTES_TEAM_API_KEYS.");
        }
        Map<String, String> keys = new HashMap<>();
        for (String entry : configuredKeys.split(",")) {
            int separator = entry.indexOf(':');
            if (separator <= 0 || separator == entry.length() - 1) {
                throw new IllegalStateException("Each team API key entry must have the form team-id:secret.");
            }
            String teamId = entry.substring(0, separator).trim();
            String secret = entry.substring(separator + 1).trim();
            if (!teamId.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,63}") || secret.isEmpty()
                    || keys.putIfAbsent(teamId, secret) != null) {
                throw new IllegalStateException("Team API keys must have valid, unique team IDs and non-empty secrets.");
            }
        }
        return Map.copyOf(keys);
    }
}
