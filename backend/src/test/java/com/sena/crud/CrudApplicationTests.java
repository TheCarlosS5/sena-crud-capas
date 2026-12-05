package com.sena.crud;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:tc:postgresql:16-alpine:///sena_pruebas",
        "spring.datasource.driver-class-name=org.testcontainers.jdbc.ContainerDatabaseDriver",
        "spring.datasource.username=test",
        "spring.datasource.password=test",
        "spring.jpa.hibernate.ddl-auto=create",
        "sena.api.limits.window-seconds=60",
        "sena.api.limits.writes-per-client=120",
        "sena.api.limits.body-bytes=16384",
        "sena.api.limits.health-per-client=2"
})
@AutoConfigureMockMvc
class CrudApplicationTests {

    private static final String APRENDICES = "/api/aprendices";
    private static final String PROGRAMAS = "/api/programas";
    private static final Map<String, Object> APRENDIZ = Map.of(
            "documento", "9900000101", "nombres", "Lucía Elena", "apellidos", "Rojas Castro",
            "correo", "lucia@example.com", "telefono", "+573000000001",
            "fechaNacimiento", "2000-04-15", "ciudad", "Neiva");
    private static final Map<String, Object> PROGRAMA = Map.of(
            "nombre", "Análisis de Software", "codigo", "9101", "nivel", "Tecnólogo", "duracion", 24);

    @Autowired private MockMvc mvc;
    @Autowired private JsonMapper mapper;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void limpiarBaseDesechable() {
        jdbc.execute("TRUNCATE aprendices, programas RESTART IDENTITY");
    }

    @Test
    void saludDeLaApiYPostgres() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void crudAprendizYBusquedaPorNombreCompleto() throws Exception {
        var creado = enviar(post(APRENDICES), Map.of(
                "documento", APRENDIZ.get("documento"), "nombres", "  Luci\u0301a Elena  ",
                "apellidos", APRENDIZ.get("apellidos"), "correo", APRENDIZ.get("correo"),
                "telefono", APRENDIZ.get("telefono"), "fechaNacimiento", APRENDIZ.get("fechaNacimiento"),
                "ciudad", APRENDIZ.get("ciudad"), "id", 999999))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(not(999999)))
                .andExpect(jsonPath("$.nombres").value("Lucía Elena"))
                .andExpect(jsonPath("$.estado").value("Activo"));
        long id = id(creado);
        mvc.perform(get(APRENDICES)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(APRENDICES + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaNacimiento").value("2000-04-15"));
        for (String texto : new String[]{"  LUCÍA ELENA ROJAS  ", "LUCI\u0301A ELENA", "9900000101", ""}) {
            mvc.perform(get(APRENDICES + "/buscar").param("texto", texto))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].documento").value("9900000101"));
        }

        enviar(put(APRENDICES + "/" + id), cambiar(APRENDIZ, "estado", "Inactivo"))
                .andExpect(status().isOk());
        enviar(patch(APRENDICES + "/" + id), Map.of("ciudad", "Armenia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ciudad").value("Armenia"))
                .andExpect(jsonPath("$.estado").value("Inactivo"))
                .andExpect(jsonPath("$.documento").value("9900000101"));
        mvc.perform(delete(APRENDICES + "/" + id)).andExpect(status().isOk());
        mvc.perform(get(APRENDICES + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void crudProgramaYBusquedaLiteral() throws Exception {
        var payload = cambiar(PROGRAMA, "estado", false);
        payload.put("nombre", "Software 100%!");
        long id = crear(PROGRAMAS, payload);

        mvc.perform(get(PROGRAMAS)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(PROGRAMAS + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Software 100%!"));
        for (String texto : new String[]{" % ", "!", "9101", "TECNÓLOGO"}) {
            mvc.perform(get(PROGRAMAS + "/buscar").param("texto", texto))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].codigo").value("9101"));
        }
        mvc.perform(get(PROGRAMAS + "/buscar").param("texto", "_"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        enviar(patch(PROGRAMAS + "/" + id), Map.of("duracion", 48))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duracion").value(48))
                .andExpect(jsonPath("$.estado").value(false));
        enviar(put(PROGRAMAS + "/" + id), cambiar(PROGRAMA, "duracion", 1))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duracion").value(1))
                .andExpect(jsonPath("$.estado").value(false));
        mvc.perform(delete(PROGRAMAS + "/" + id)).andExpect(status().isOk());
        mvc.perform(delete(PROGRAMAS + "/" + id)).andExpect(status().isNotFound());
        enviar(post(PROGRAMAS), PROGRAMA).andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value(true));
    }

    @ParameterizedTest(name = "Aprendiz inválido en {0} con {1}")
    @MethodSource("camposInvalidosAprendiz")
    void validaCamposDeAprendiz(String campo, Object valor) throws Exception {
        errorCampo(enviar(post(APRENDICES), cambiar(APRENDIZ, campo, valor)), campo);
        mvc.perform(get(APRENDICES)).andExpect(jsonPath("$.length()").value(0));
    }

    static Stream<Arguments> camposInvalidosAprendiz() {
        return Stream.of(
                Arguments.of("documento", "00000"), Arguments.of("documento", 9900000101L),
                Arguments.of("documento", "1234"), Arguments.of("nombres", " "),
                Arguments.of("nombres", "Ana2"), Arguments.of("nombres", "A".repeat(61)),
                Arguments.of("apellidos", "Rojas\u200b"), Arguments.of("correo", "lucia@localhost"),
                Arguments.of("correo", "a".repeat(65) + "@example.com"),
                Arguments.of("correo", "lucia..rojas@example.com"), Arguments.of("correo", "\"lucia\"@example.com"),
                Arguments.of("telefono", "+0000000"), Arguments.of("telefono", "300-1234567"),
                Arguments.of("ciudad", "1Neiva"), Arguments.of("ciudad", "Neiva\0"),
                Arguments.of("fechaNacimiento", "2001-02-29"), Arguments.of("fechaNacimiento", "2000-4-15"),
                Arguments.of("fechaNacimiento", new int[]{2000, 4, 15}), Arguments.of("estado", "Suspendido"));
    }

    @Test
    void aceptaFechasEnLosLimitesDeEdad() throws Exception {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Bogota"));
        LocalDate minimo = hoy.minusYears(121).plusDays(1);
        LocalDate maximo = hoy.minusYears(14);
        for (LocalDate fecha : new LocalDate[]{minimo.minusDays(1), maximo.plusDays(1), hoy.plusDays(1)}) {
            errorCampo(enviar(post(APRENDICES), cambiar(APRENDIZ, "fechaNacimiento", fecha.toString())),
                    "fechaNacimiento");
        }
        long id = crear(APRENDICES, cambiar(APRENDIZ, "fechaNacimiento", minimo.toString()));
        enviar(patch(APRENDICES + "/" + id), Map.of("fechaNacimiento", maximo.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fechaNacimiento").value(maximo.toString()));
    }

    @ParameterizedTest(name = "Programa inválido en {0} con {1}")
    @MethodSource("camposInvalidosPrograma")
    void validaCamposDePrograma(String campo, Object valor) throws Exception {
        errorCampo(enviar(post(PROGRAMAS), cambiar(PROGRAMA, campo, valor)), campo);
        mvc.perform(get(PROGRAMAS)).andExpect(jsonPath("$.length()").value(0));
    }

    static Stream<Arguments> camposInvalidosPrograma() {
        return Stream.of(
                Arguments.of("nombre", "  "), Arguments.of("nombre", "_Software"),
                Arguments.of("nombre", "X".repeat(121)), Arguments.of("codigo", "1"),
                Arguments.of("codigo", "99X"), Arguments.of("nivel", "Profesional"),
                Arguments.of("duracion", 0), Arguments.of("duracion", 49), Arguments.of("duracion", 1.0),
                Arguments.of("duracion", "12"), Arguments.of("duracion", true),
                Arguments.of("duracion", Long.MAX_VALUE), Arguments.of("estado", "false"),
                Arguments.of("estado", 0));
    }

    @ParameterizedTest
    @ValueSource(strings = {APRENDICES, PROGRAMAS})
    void rechazaActualizacionesInvalidasSinGuardarCambios(String ruta) throws Exception {
        boolean aprendiz = ruta.equals(APRENDICES);
        String campo = aprendiz ? "nombres" : "nombre";
        Map<String, Object> payload = aprendiz ? APRENDIZ : PROGRAMA;
        String detalle = ruta + "/" + crear(ruta, payload);

        errorCampo(enviar(put(detalle), Map.of()), campo);
        errorCampo(enviar(patch(detalle), cambiar(payload, campo, null)), campo);
        errorCampo(enviar(patch(detalle), cambiar(payload, "estado", null)), "estado");
        mvc.perform(get(detalle)).andExpect(status().isOk())
                .andExpect(jsonPath("$." + campo).value(payload.get(campo)));
    }

    @Test
    void rechazaDuplicadosEnAltasYEdiciones() throws Exception {
        long id = crear(APRENDICES, APRENDIZ);
        errorCampo(enviar(post(APRENDICES), cambiar(APRENDIZ, "correo", "otro@example.com")), "documento");
        var otro = cambiar(APRENDIZ, "documento", "9900000102");
        otro.put("correo", "LUCIA@EXAMPLE.COM");
        errorCampo(enviar(post(APRENDICES), otro), "correo");

        otro.put("correo", "otro@example.com");
        long otroId = crear(APRENDICES, otro);
        errorCampo(enviar(patch(APRENDICES + "/" + otroId), Map.of("correo", APRENDIZ.get("correo"))), "correo");
        enviar(put(APRENDICES + "/" + id), APRENDIZ).andExpect(status().isOk());

        crear(PROGRAMAS, PROGRAMA);
        errorCampo(enviar(post(PROGRAMAS), PROGRAMA), "codigo");
        long programaId = crear(PROGRAMAS, cambiar(PROGRAMA, "codigo", "9102"));
        errorCampo(enviar(patch(PROGRAMAS + "/" + programaId), Map.of("codigo", "9101")), "codigo");
    }

    @Test
    void postgresRechazaCorreoConDistintoUsoDeMayusculas() throws Exception {
        long id = crear(APRENDICES, APRENDIZ);
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO aprendices (documento, nombres, apellidos, correo, telefono, fecha_nacimiento, ciudad, estado)
                SELECT '9900000199', nombres, apellidos, UPPER(correo), telefono, fecha_nacimiento, ciudad, estado
                FROM aprendices WHERE id = ?
                """, id)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void patchConservaUnDatoPrevioFueraDeLosLimitesNuevos() throws Exception {
        long id = crear(PROGRAMAS, PROGRAMA);
        jdbc.update("UPDATE programas SET duracion = 60 WHERE id = ?", id);
        enviar(patch(PROGRAMAS + "/" + id), Map.of("estado", false))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duracion").value(60));
    }

    @ParameterizedTest
    @ValueSource(strings = {APRENDICES, PROGRAMAS})
    void rechazaClavesDuplicadas(String ruta) throws Exception {
        boolean aprendiz = ruta.equals(APRENDICES);
        var payload = aprendiz ? APRENDIZ : PROGRAMA;
        String campo = aprendiz ? "nombres" : "nombre";
        String json = mapper.writeValueAsString(payload);
        String cuerpo = json.substring(0, json.length() - 1) + ", \"" + campo + "\": \"Valor repetido\"}";

        mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        mvc.perform(get(ruta)).andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {APRENDICES, PROGRAMAS})
    void rechazaCamposDesconocidosSinCambiarElRegistro(String ruta) throws Exception {
        boolean aprendiz = ruta.equals(APRENDICES);
        var payload = aprendiz ? APRENDIZ : PROGRAMA;
        String campo = aprendiz ? "ciudad" : "duracion";
        Object cambio = aprendiz ? "Bogotá" : 12;
        String detalle = ruta + "/" + crear(ruta, payload);

        errorCampo(enviar(patch(detalle), Map.of(campo, cambio, "campoInexistente", "x")), "campoInexistente");
        mvc.perform(get(detalle)).andExpect(jsonPath("$." + campo).value(payload.get(campo)));
    }

    @ParameterizedTest
    @ValueSource(strings = {APRENDICES, PROGRAMAS})
    void erroresDeRutaMetodoYJson(String ruta) throws Exception {
        for (String identificador : new String[]{"texto", "0", "-1", "9223372036854775808"}) {
            mvc.perform(get(ruta + "/" + identificador))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        }
        mvc.perform(get(ruta + "/9223372036854775807")).andExpect(status().isNotFound());
        var datos = ruta.equals(APRENDICES) ? APRENDIZ : PROGRAMA;
        var jsonConcatenado = mapper.writeValueAsString(datos) + " {}";
        for (String payload : new String[]{"{", "[]", "null", jsonConcatenado}) {
            mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        }
        mvc.perform(post(ruta).contentType(MediaType.TEXT_PLAIN).content("texto"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(delete(ruta)).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")));
    }

    @Test
    void limitaEscriturasPorClienteYExponeTiempoDeEspera() throws Exception {
        String client = "192.0.2.50";
        for (int i = 0; i < 120; i++) {
            mvc.perform(post(PROGRAMAS).contentType(MediaType.APPLICATION_JSON).content("{}")
                            .with(request -> { request.setRemoteAddr(client); return request; }))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(PROGRAMAS).contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(request -> { request.setRemoteAddr(client); return request; })
                        .header("X-Forwarded-For", "192.0.2.51")
                        .header("Origin", "http://localhost:5500"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", org.hamcrest.Matchers.matchesPattern("[1-9][0-9]*")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"))
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Retry-After")))
                .andExpect(jsonPath("$.message").isString());
        mvc.perform(get(PROGRAMAS).with(request -> { request.setRemoteAddr(client); return request; }))
                .andExpect(status().isOk());
        mvc.perform(get("/health").with(request -> { request.setRemoteAddr(client); return request; }))
                .andExpect(status().isOk());
        mvc.perform(options(PROGRAMAS)
                        .with(request -> { request.setRemoteAddr(client); return request; })
                        .header("Origin", "http://localhost:5500")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk());
    }

    @Test
    void limitaElCuerpoPorBytesYAdmiteElTamanioExacto() throws Exception {
        String json = mapper.writeValueAsString(PROGRAMA);
        String cuerpo = json + " ".repeat(16384 - json.getBytes(StandardCharsets.UTF_8).length);
        mvc.perform(post(PROGRAMAS).contentType(MediaType.APPLICATION_JSON).content(cuerpo + " "))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.message").isString());
        mvc.perform(post(PROGRAMAS).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated());
    }

    @Test
    void limitaLaBusquedaPorCaracteres() throws Exception {
        mvc.perform(get(PROGRAMAS + "/buscar").param("texto", "ñ".repeat(200)))
                .andExpect(status().isOk());
        mvc.perform(get(APRENDICES + "/buscar").param("texto", "ñ".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.texto").isString());
    }

    @Test
    void protegeLaSaludConUnaCuotaIndependiente() throws Exception {
        String client = "192.0.2.70";
        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/health").with(request -> { request.setRemoteAddr(client); return request; }))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/health").with(request -> { request.setRemoteAddr(client); return request; }))
                .andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        mvc.perform(get(PROGRAMAS).with(request -> { request.setRemoteAddr(client); return request; }))
                .andExpect(status().isOk());
    }

    @Test
    void postgresTieneTiemposDeConsultaYDeBloqueoAcotados() {
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("SHOW statement_timeout", String.class))
                .isEqualTo("5s");
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("SHOW lock_timeout", String.class))
                .isEqualTo("2s");
    }

    @ParameterizedTest
    @ValueSource(strings = {APRENDICES, PROGRAMAS})
    void paginaListadosYBusquedasConLimitesEstrictos(String ruta) throws Exception {
        if (ruta.equals(PROGRAMAS)) {
            jdbc.update("""
                    INSERT INTO programas (nombre, codigo, nivel, duracion, estado)
                    SELECT 'Programa de prueba', n::text, 'Técnico', 12, true
                    FROM generate_series(1001, 1102) AS n
                    """);
        } else {
            jdbc.update("""
                    INSERT INTO aprendices (documento, nombres, apellidos, correo, telefono, fecha_nacimiento, ciudad, estado)
                    SELECT (99000 + n)::text, 'Lucía', 'Prueba', 'persona' || n || '@example.com',
                           '3000000001', DATE '2000-01-01', 'Neiva', 'Activo'
                    FROM generate_series(1, 102) AS n
                    """);
        }

        mvc.perform(get(ruta).header("Origin", "http://localhost:5500"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(100))
                .andExpect(header().string("X-Siguiente-Id", "100"))
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("X-Siguiente-Id")));
        mvc.perform(get(ruta).param("despuesDe", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(101)).andExpect(header().doesNotExist("X-Siguiente-Id"));
        mvc.perform(get(ruta + "/buscar").param("texto", "prueba").param("limite", "2").param("despuesDe", "99"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(100)).andExpect(header().string("X-Siguiente-Id", "101"));
        mvc.perform(get(ruta).param("limite", "101"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.limite").isString());
        mvc.perform(get(ruta).param("despuesDe", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.despuesDe").isString());
    }

    @Test
    void corsParaElFrontendLocal() throws Exception {
        mvc.perform(options(PROGRAMAS + "/1").header("Origin", "http://127.0.0.1:5500")
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://127.0.0.1:5500"));
    }

    private Map<String, Object> cambiar(Map<String, Object> payload, String campo, Object valor) {
        var copia = new HashMap<>(payload);
        copia.put(campo, valor);
        return copia;
    }

    private ResultActions enviar(MockHttpServletRequestBuilder request, Map<String, Object> payload) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(payload)));
    }

    private long id(ResultActions response) throws Exception {
        return mapper.readTree(response.andReturn().getResponse().getContentAsByteArray()).get("id").longValue();
    }

    private long crear(String ruta, Map<String, Object> payload) throws Exception {
        return id(enviar(post(ruta), payload).andExpect(status().isCreated()));
    }

    private void errorCampo(ResultActions response, String campo) throws Exception {
        response.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.fields." + campo).isString());
    }
}
