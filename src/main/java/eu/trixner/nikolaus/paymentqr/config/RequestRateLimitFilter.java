package eu.trixner.nikolaus.paymentqr.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_NANOS = TimeUnit.MINUTES.toNanos(1);

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int requestLimit;

    public RequestRateLimitFilter(
            @Value("${paymentqr.rate-limit.requests-per-minute:60}") int requestLimit
    ) {
        this.requestLimit = Math.max(1, requestLimit);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!request.getRequestURI().startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String client = request.getRemoteAddr();
        Window window = windows.computeIfAbsent(client, ignored -> new Window(requestLimit));

        if (!window.tryAcquire()) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"Too many requests\"}");
            return;
        }

        if (windows.size() > 10000) {
            long cutoff = System.nanoTime() - WINDOW_NANOS;
            windows.entrySet().removeIf(entry -> entry.getValue().isExpired(cutoff));
        }

        filterChain.doFilter(request, response);
    }

    private static final class Window {
        private final int requestLimit;
        private long resetAtNanos = System.nanoTime() + WINDOW_NANOS;
        private long lastSeenNanos = System.nanoTime();
        private int requestCount;

        private Window(int requestLimit) {
            this.requestLimit = requestLimit;
        }

        private synchronized boolean tryAcquire() {
            long now = System.nanoTime();
            lastSeenNanos = now;
            if (now >= resetAtNanos) {
                resetAtNanos = now + WINDOW_NANOS;
                requestCount = 0;
            }
            if (requestCount >= requestLimit) {
                return false;
            }
            requestCount++;
            return true;
        }

        private synchronized boolean isExpired(long cutoff) {
            return lastSeenNanos < cutoff;
        }
    }
}
