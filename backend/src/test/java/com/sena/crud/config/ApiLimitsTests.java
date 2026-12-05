package com.sena.crud.config;

import static com.sena.crud.config.ApiRateLimiter.Group.HEALTH;
import static com.sena.crud.config.ApiRateLimiter.Group.READ;
import static com.sena.crud.config.ApiRateLimiter.Group.WRITE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class ApiLimitsTests {

    @Test
    void aplicaCuotasPorClienteGlobalesYPorGrupo() {
        var limiter = new ApiRateLimiter(new ApiLimitSettings(60, 2, 1, 3, 2, 512, 1, 2, 24), () -> 0);

        assertThat(limiter.retryAfter("a", READ)).isZero();
        assertThat(limiter.retryAfter("a", READ)).isZero();
        assertThat(limiter.retryAfter("a", READ)).isEqualTo(60);
        assertThat(limiter.retryAfter("b", READ)).isZero();
        assertThat(limiter.retryAfter("c", READ)).isEqualTo(60);

        assertThat(limiter.retryAfter("a", WRITE)).isZero();
        assertThat(limiter.retryAfter("a", WRITE)).isEqualTo(60);
        assertThat(limiter.retryAfter("b", WRITE)).isZero();
        assertThat(limiter.retryAfter("c", WRITE)).isEqualTo(60);

        assertThat(limiter.retryAfter("a", HEALTH)).isZero();
        assertThat(limiter.retryAfter("a", HEALTH)).isEqualTo(60);
        assertThat(limiter.retryAfter("b", HEALTH)).isZero();
        assertThat(limiter.retryAfter("c", HEALTH)).isEqualTo(60);
    }

    @Test
    void redondeaLaEsperaYReiniciaAmbasCuotas() {
        var clock = new AtomicLong();
        var limiter = new ApiRateLimiter(new ApiLimitSettings(60, 1, 1, 1, 1, 512, 1, 1, 24), clock::get);

        assertThat(limiter.retryAfter("a", READ)).isZero();
        assertThat(limiter.retryAfter("a", WRITE)).isZero();
        clock.set(TimeUnit.MILLISECONDS.toNanos(59_500));
        assertThat(limiter.retryAfter("a", READ)).isEqualTo(1);
        clock.set(TimeUnit.SECONDS.toNanos(60));
        assertThat(limiter.retryAfter("a", READ)).isZero();
        assertThat(limiter.retryAfter("a", WRITE)).isZero();
    }

    @Test
    void respetaLaCuotaConPeticionesSimultaneas() throws Exception {
        var limiter = new ApiRateLimiter(new ApiLimitSettings(60, 2, 5, 30, 30, 512, 1, 2, 24), () -> 0);
        var pool = Executors.newFixedThreadPool(8);
        try {
            Callable<Long> request = () -> limiter.retryAfter("a", WRITE);
            int accepted = 0;
            for (var result : pool.invokeAll(Collections.nCopies(32, request))) {
                if (result.get() == 0L) {
                    accepted++;
                }
            }
            assertThat(accepted).isEqualTo(5);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void rechazaCuandoNoHayCupoYLoLiberaTrasUnError() throws Exception {
        var settings = new ApiLimitSettings(60, 10, 10, 20, 20, 512, 4, 4, 1);
        var interceptor = new ApiLimitsInterceptor(settings, JsonMapper.builder().build());
        var primera = new MockHttpServletRequest("GET", "/api/programas");
        var segunda = new MockHttpServletRequest("GET", "/api/programas");
        var respuesta = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(primera, new MockHttpServletResponse(), this)).isTrue();
        assertThat(interceptor.preHandle(segunda, respuesta, this)).isFalse();
        assertThat(respuesta.getStatus()).isEqualTo(503);
        assertThat(respuesta.getHeader("Retry-After")).isEqualTo("1");

        interceptor.afterCompletion(primera, respuesta, this, new IllegalStateException("Prueba"));
        assertThat(interceptor.preHandle(segunda, new MockHttpServletResponse(), this)).isTrue();
        interceptor.afterCompletion(segunda, respuesta, this, null);
    }

    @Test
    void aplicaElLimiteSinContentLength() throws Exception {
        var limit = new ApiBodyLimit(new ApiLimitSettings(60, 1, 1, 1, 1, 8, 1, 1, 24));
        var permitido = new MockHttpInputMessage(new byte[8]);
        var excedido = new MockHttpInputMessage(new byte[9]);

        assertThat(limit.beforeBodyRead(permitido, null, ObjectNode.class, null).getBody().readAllBytes())
                .hasSize(8);
        assertThatThrownBy(() -> limit.beforeBodyRead(excedido, null, ObjectNode.class, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(413));
    }
}
