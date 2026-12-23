package com.insuranceerp.frmk.web.user;

import com.insuranceerp.frmk.core.user.UserContext;
import com.insuranceerp.frmk.core.user.UserContextHolder;
import com.insuranceerp.frmk.core.user.UserHeaders;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.filter.OncePerRequestFilter;

/** gateway가 넘긴 사용자 헤더를 읽어 {@link UserContextHolder}에 넣고, 요청이 끝나면 지운다. */
public class UserContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String userId = request.getHeader(UserHeaders.USER_ID);
        try {
            if (userId != null && !userId.isBlank()) {
                UserContextHolder.set(
                        new UserContext(userId.trim(), parseRoles(request.getHeader(UserHeaders.USER_ROLES))));
            }
            chain.doFilter(request, response);
        } finally {
            // 스레드 풀이 스레드를 재사용하므로, 사용자 없는 요청에서도 남은 값을 지운다
            UserContextHolder.clear();
        }
    }

    private static Set<String> parseRoles(String header) {
        if (header == null || header.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(header.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
