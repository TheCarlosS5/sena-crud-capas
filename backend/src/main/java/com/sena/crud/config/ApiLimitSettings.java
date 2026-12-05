package com.sena.crud.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sena.api.limits")
public record ApiLimitSettings(
        int windowSeconds, int readsPerClient, int writesPerClient,
        int readsGlobal, int writesGlobal, int bodyBytes) {

    public ApiLimitSettings {
        if (windowSeconds < 1 || readsPerClient < 1 || writesPerClient < 1
                || readsGlobal < 1 || writesGlobal < 1 || bodyBytes < 1 || bodyBytes == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Los límites de la API deben ser enteros positivos y válidos.");
        }
    }
}
