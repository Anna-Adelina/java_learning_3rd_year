package com.booktracker.booktracker.idempotency;

import com.booktracker.booktracker.aop.SecurityUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Працює лише для POST /api/books із заголовком Idempotency-Key. Решта запитів проходять як є. */
public class IdempotencyFilter extends OncePerRequestFilter {

    static final String HEADER = "Idempotency-Key";

    private final IdempotencyService service;

    public IdempotencyFilter(IdempotencyService service) {
        this.service = service;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String key = request.getHeader(HEADER);
        return !"POST".equals(request.getMethod())
                || !"/api/books".equals(request.getRequestURI())
                || key == null || key.isBlank();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String username = SecurityUtils.currentUsername();
        String key = request.getHeader(HEADER).trim();

        if (!service.tryClaim(username, key)) {
            replay(response, service.find(username, key).orElse(null));
            return;
        }

        ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(request, wrapped);
        } catch (IOException | ServletException | RuntimeException e) {
            service.release(username, key);
            throw e;
        }

        if (wrapped.getStatus() >= 500) {
            service.release(username, key);                      // 5xx не зберігаємо
        } else {
            service.complete(username, key, wrapped.getStatus(), wrapped.getContentType(),
                    new String(wrapped.getContentAsByteArray(), StandardCharsets.UTF_8));
        }
        wrapped.copyBodyToResponse();                            // віддаємо відповідь клієнту
    }

    private void replay(HttpServletResponse response, IdempotencyRecord record) throws IOException {
        if (record == null || record.getResponseStatus() == null) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            response.setContentType("application/json");
            response.getOutputStream().write(("{\"status\":409,\"error\":\"Conflict\",\"message\":"
                    + "\"A request with this Idempotency-Key is still being processed\"}")
                    .getBytes(StandardCharsets.UTF_8));
            return;
        }
        response.setStatus(record.getResponseStatus());
        if (record.getResponseContentType() != null) {
            response.setContentType(record.getResponseContentType());
        }
        response.setHeader("Idempotent-Replayed", "true");
        if (record.getResponseBody() != null) {
            response.getOutputStream().write(record.getResponseBody().getBytes(StandardCharsets.UTF_8));
        }
    }
}