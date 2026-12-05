package com.sena.crud.config;

import com.sena.crud.controller.HealthController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Semaphore;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.json.JsonMapper;

@Component
class ApiLimitsInterceptor implements HandlerInterceptor {

    private static final String SLOT = ApiLimitsInterceptor.class.getName() + ".slot";

    private final ApiLimitSettings settings;
    private final ApiRateLimiter limiter;
    private final JsonMapper mapper;
    private final Semaphore active;
    private final Semaphore healthSlots = new Semaphore(2);

    ApiLimitsInterceptor(ApiLimitSettings settings, JsonMapper mapper) {
        this.settings = settings;
        this.mapper = mapper;
        limiter = new ApiRateLimiter(settings, System::nanoTime);
        active = new Semaphore(settings.maxInFlight());
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String method = request.getMethod();
        if ("OPTIONS".equals(method)) {
            return true;
        }

        boolean health = handler instanceof HandlerMethod route
                && HealthController.class.isAssignableFrom(route.getBeanType());
        ApiRateLimiter.Group group = health ? ApiRateLimiter.Group.HEALTH : crudGroup(method);
        long retryAfter = limiter.retryAfter(request.getRemoteAddr(), group);
        if (retryAfter > 0) {
            return reject(response, HttpStatus.TOO_MANY_REQUESTS, retryAfter, "Límite de peticiones alcanzado.");
        }
        if (request.getContentLengthLong() > settings.bodyBytes()) {
            throw ApiBodyLimit.tooLarge();
        }

        Semaphore slots = health ? healthSlots : active;
        if (!slots.tryAcquire()) {
            return reject(response, HttpStatus.SERVICE_UNAVAILABLE, 1, "La API está temporalmente ocupada.");
        }
        request.setAttribute(SLOT, slots);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception exception) {
        if (request.getAttribute(SLOT) instanceof Semaphore slots) {
            request.removeAttribute(SLOT);
            slots.release();
        }
    }

    private static ApiRateLimiter.Group crudGroup(String method) {
        return "GET".equals(method) || "HEAD".equals(method)
                ? ApiRateLimiter.Group.READ
                : ApiRateLimiter.Group.WRITE;
    }

    private boolean reject(HttpServletResponse response, HttpStatus status, long retryAfter, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(response.getOutputStream(), Map.of("message", message));
        return false;
    }
}
