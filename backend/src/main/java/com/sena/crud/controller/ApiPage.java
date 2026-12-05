package com.sena.crud.controller;

import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

record ApiPage(long after, int size) {

    static final int MAX_SIZE = 100;
    static final String NEXT_ID = "X-Siguiente-Id";

    static ApiPage from(String after, String size) {
        if (size == null) {
            size = Integer.toString(MAX_SIZE);
        }
        if (!size.matches("[0-9]{1,3}")) {
            throw invalidSize();
        }
        int parsedSize = Integer.parseInt(size);
        if (parsedSize < 1 || parsedSize > MAX_SIZE) {
            throw invalidSize();
        }

        if (after == null || after.matches("0{1,19}")) {
            return new ApiPage(0, parsedSize);
        }
        try {
            return new ApiPage(ApiInput.id(after), parsedSize);
        } catch (ApiInput.Invalid ex) {
            String message = "despuesDe debe ser 0 o un identificador positivo válido.";
            throw new ApiInput.Invalid(message, Map.of("despuesDe", message));
        }
    }

    Pageable queryLimit() {
        return PageRequest.of(0, size + 1);
    }

    <T> ResponseEntity<List<T>> response(List<T> records, ToLongFunction<T> id) {
        if (records.size() <= size) {
            return ResponseEntity.ok(records);
        }
        String next = Long.toString(id.applyAsLong(records.get(size - 1)));
        return ResponseEntity.ok().header(NEXT_ID, next).body(records.subList(0, size));
    }

    private static ApiInput.Invalid invalidSize() {
        String message = "limite debe ser un número entero entre 1 y " + MAX_SIZE + ".";
        return new ApiInput.Invalid(message, Map.of("limite", message));
    }
}
