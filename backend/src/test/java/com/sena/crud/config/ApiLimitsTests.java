package com.sena.crud.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.node.ObjectNode;

class ApiLimitsTests {

    @Test
    void aplicaCuotasPorClienteGlobalesYPorGrupo() {
        var limiter = new ApiRateLimiter(new ApiLimitSettings(60, 2, 1, 3, 2, 512), () -> 0);

        assertThat(limiter.retryAfter("a", false)).isZero();
        assertThat(limiter.retryAfter("a", false)).isZero();
        assertThat(limiter.retryAfter("a", false)).isEqualTo(60);
        assertThat(limiter.retryAfter("b", false)).isZero();
        assertThat(limiter.retryAfter("c", false)).isEqualTo(60);

        assertThat(limiter.retryAfter("a", true)).isZero();
        assertThat(limiter.retryAfter("a", true)).isEqualTo(60);
        assertThat(limiter.retryAfter("b", true)).isZero();
        assertThat(limiter.retryAfter("c", true)).isEqualTo(60);
    }

    @Test
    void redondeaLaEsperaYReiniciaAmbasCuotas() {
        var clock = new AtomicLong();
        var limiter = new ApiRateLimiter(new ApiLimitSettings(60, 1, 1, 1, 1, 512), clock::get);

        assertThat(limiter.retryAfter("a", false)).isZero();
        assertThat(limiter.retryAfter("a", true)).isZero();
        clock.set(TimeUnit.MILLISECONDS.toNanos(59_500));
        assertThat(limiter.retryAfter("a", false)).isEqualTo(1);
        clock.set(TimeUnit.SECONDS.toNanos(60));
        assertThat(limiter.retryAfter("a", false)).isZero();
        assertThat(limiter.retryAfter("a", true)).isZero();
    }

    @Test
    void respetaLaCuotaConPeticionesSimultaneas() throws Exception {
        var limiter = new ApiRateLimiter(new ApiLimitSettings(60, 2, 5, 30, 30, 512), () -> 0);
        var pool = Executors.newFixedThreadPool(8);
        try {
            Callable<Long> request = () -> limiter.retryAfter("a", true);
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
    void aplicaElLimiteSinContentLength() throws Exception {
        var limit = new ApiBodyLimit(new ApiLimitSettings(60, 1, 1, 1, 1, 8));
        var permitido = new MockHttpInputMessage(new byte[8]);
        var excedido = new MockHttpInputMessage(new byte[9]);

        assertThat(limit.beforeBodyRead(permitido, null, ObjectNode.class, null).getBody().readAllBytes())
                .hasSize(8);
        assertThatThrownBy(() -> limit.beforeBodyRead(excedido, null, ObjectNode.class, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode().value()).isEqualTo(413));
    }
}
