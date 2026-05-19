package io.yeokmieop.api.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Servlet filter that propagates a request-scoped trace identifier.
 *
 * <p>Reads {@code X-Request-Id} from the inbound request (set by a reverse
 * proxy / load-balancer) or generates a fresh UUID v4 when absent.
 * The ID is stored in SLF4J {@link MDC} under the key {@code requestId}
 * so that Spring Boot 4's ECS structured-logging automatically embeds it in
 * every log record produced by this thread.  The same ID is echoed back to
 * the caller via the {@code X-Request-Id} response header for correlation.
 *
 * <p>Ordering: {@link Ordered#HIGHEST_PRECEDENCE} ensures this filter runs
 * before the security filter chain so that authentication log lines also
 * carry the request ID.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Request-Id";
    private static final String MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String requestId = request.getHeader(HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        MDC.put(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
