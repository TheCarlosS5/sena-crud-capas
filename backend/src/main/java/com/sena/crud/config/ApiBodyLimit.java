package com.sena.crud.config;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import tools.jackson.databind.node.ObjectNode;

@ControllerAdvice(basePackages = "com.sena.crud.controller")
class ApiBodyLimit extends RequestBodyAdviceAdapter {

    private final ApiLimitSettings settings;

    ApiBodyLimit(ApiLimitSettings settings) {
        this.settings = settings;
    }

    static ResponseStatusException tooLarge() {
        return new ResponseStatusException(HttpStatus.valueOf(413));
    }

    @Override
    public boolean supports(MethodParameter parameter, Type targetType,
            Class<? extends HttpMessageConverter<?>> converterType) {
        return targetType == ObjectNode.class;
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage input, MethodParameter parameter, Type targetType,
            Class<? extends HttpMessageConverter<?>> converterType) throws IOException {
        byte[] bytes = input.getBody().readNBytes(settings.bodyBytes() + 1);
        if (bytes.length > settings.bodyBytes()) {
            throw tooLarge();
        }
        return new HttpInputMessage() {
            private final InputStream body = new ByteArrayInputStream(bytes);

            @Override
            public InputStream getBody() {
                return body;
            }

            @Override
            public HttpHeaders getHeaders() {
                return input.getHeaders();
            }
        };
    }
}
