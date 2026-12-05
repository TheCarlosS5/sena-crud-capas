package com.sena.crud.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.json.JsonMapper;

@Component
class ApiLimitsInterceptor implements HandlerInterceptor {

    private final ApiLimitSettings settings;
    private final ApiRateLimiter limiter;
    private final JsonMapper mapper;

    ApiLimitsInterceptor(ApiLimitSettings settings, JsonMapper mapper) {
        this.settings = settings;
        this.mapper = mapper;
        limiter = new ApiRateLimiter(settings, System::nanoTime);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String method = request.getMethod();
        if ("OPTIONS".equals(method)) {
            return true;
        }

        boolean write = !("GET".equals(method) || "HEAD".equals(method));
        long retryAfter = limiter.retryAfter(request.getRemoteAddr(), write);
        if (retryAfter > 0) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            mapper.writeValue(response.getOutputStream(), Map.of(
                    "message", "Límite de peticiones alcanzado."));
            return false;
        }
        if (request.getContentLengthLong() > settings.bodyBytes()) {
            throw ApiBodyLimit.tooLarge();
        }
        return true;
    }
}
