package com.sena.crud.controller;

import com.sena.crud.model.Aprendiz;
import com.sena.crud.model.Programa;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

public final class ApiInput {

    private static final int MAX_SEARCH_CHARS = 200;
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final Pattern INVISIBLES = Pattern.compile("[\\p{Cc}\\p{Cf}\\p{Cs}\\p{Zl}\\p{Zp}]");
    private static final Pattern ESPACIOS_EXTREMOS = Pattern.compile("(?U)^\\s+|\\s+$");
    private static final Pattern DOCUMENTO = Pattern.compile("(?!0+$)[0-9]{5,15}");
    private static final Pattern TELEFONO = Pattern.compile("\\+?(?!0+$)[0-9]{7,15}");
    private static final Pattern INICIO_NOMBRE = Pattern.compile("^[\\p{L}\\p{N}]");
    private static final Pattern CODIGO = Pattern.compile("[0-9]{2,20}");
    private static final Pattern NOMBRE = Pattern.compile("\\p{L}[\\p{L}\\p{M}]*(?:[ '’\\-]\\p{L}[\\p{L}\\p{M}]*)*");
    private static final Pattern CIUDAD = Pattern.compile("\\p{L}(?=[^\\p{L}]*\\p{L})[\\p{L}\\p{M}\\p{N} .,'’()\\-]*");
    private static final Pattern FECHA = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final Pattern CORREO = Pattern.compile(
            "[a-z0-9!#$%&'*+/=?^_\u0060{|}~-]+(?:\\.[a-z0-9!#$%&'*+/=?^_\u0060{|}~-]+)*"
                    + "@(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}",
            Pattern.CASE_INSENSITIVE);
    private static final Set<String> NIVELES = Set.of("Tecnólogo", "Técnico", "Especialización", "Curso Corto");
    private static final Set<String> ESTADOS = Set.of("Activo", "Inactivo");

    private final ObjectNode datos;
    private final boolean parcial;
    private final Set<String> camposLeidos = new HashSet<>();
    private final Map<String, String> errores = new LinkedHashMap<>();

    private ApiInput(ObjectNode datos, boolean parcial) {
        this.datos = datos;
        this.parcial = parcial;
    }

    static Aprendiz aprendiz(ObjectNode datos, boolean parcial) {
        ApiInput input = new ApiInput(datos, parcial);
        String documento = input.texto("documento", 5, 15, true);
        input.patron("documento", documento, DOCUMENTO, "Usa solo dígitos e incluye al menos uno distinto de cero.");
        String nombres = input.texto("nombres", 2, 60, true);
        input.patron("nombres", nombres, NOMBRE, "Usa letras separadas por espacios, guiones o apóstrofos.");
        String apellidos = input.texto("apellidos", 2, 60, true);
        input.patron("apellidos", apellidos, NOMBRE, "Usa letras separadas por espacios, guiones o apóstrofos.");
        String correo = input.texto("correo", 5, 150, true);
        if (correo != null && (correo.indexOf('@') > 64 || !CORREO.matcher(correo).matches())) {
            input.errores.put("correo", "Ingresa un correo con un dominio válido.");
        }
        String telefono = input.texto("telefono", 7, 16, true);
        input.patron("telefono", telefono, TELEFONO, "Usa de 7 a 15 dígitos, con prefijo + opcional y algún dígito distinto de cero.");
        LocalDate fechaNacimiento = input.fechaNacimiento();
        String ciudad = input.texto("ciudad", 2, 60, true);
        input.patron("ciudad", ciudad, CIUDAD, "Ingresa un nombre de ciudad que empiece con una letra.");
        String estado = input.texto("estado", 1, 20, false);
        input.opcion("estado", estado, ESTADOS, "Selecciona un estado académico válido.");
        input.verificar();
        return new Aprendiz(documento, nombres, apellidos, correo, telefono, fechaNacimiento, ciudad, estado);
    }

    static Programa programa(ObjectNode datos, boolean parcial) {
        ApiInput input = new ApiInput(datos, parcial);
        String nombre = input.texto("nombre", 4, 120, true);
        if (nombre != null && !INICIO_NOMBRE.matcher(nombre).find()) {
            input.errores.put("nombre", "Empieza con una letra o un número.");
        }
        String codigo = input.texto("codigo", 2, 20, true);
        input.patron("codigo", codigo, CODIGO, "El código debe contener solo dígitos.");
        String nivel = input.texto("nivel", 1, 50, true);
        input.opcion("nivel", nivel, NIVELES, "Selecciona un nivel de formación válido.");
        Integer duracion = input.duracion();
        Boolean estado = input.estadoPrograma();
        input.verificar();
        return new Programa(nombre, codigo, nivel, duracion, estado);
    }

    static long id(String id) {
        if (id.matches("[0-9]{1,19}")) {
            try {
                long value = Long.parseLong(id);
                if (value > 0) {
                    return value;
                }
            } catch (NumberFormatException ex) {
                // Los identificadores deben caber en un bigint de PostgreSQL.
            }
        }
        throw new Invalid("El identificador enviado en la URL no es válido.", Map.of());
    }

    static String filtro(String value) {
        if (INVISIBLES.matcher(value).find()) {
            throw new Invalid("El texto contiene caracteres de control o invisibles.", Map.of());
        }
        String normalized = Normalizer.normalize(ESPACIOS_EXTREMOS.matcher(value).replaceAll(""), Normalizer.Form.NFC);
        if (normalized.codePointCount(0, normalized.length()) > MAX_SEARCH_CHARS) {
            String message = "La búsqueda admite hasta " + MAX_SEARCH_CHARS + " caracteres.";
            throw new Invalid(message, Map.of("texto", message));
        }
        return normalized;
    }

    static String escaparLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private JsonNode campo(String nombre, boolean obligatorio) {
        camposLeidos.add(nombre);
        JsonNode value = datos.get(nombre);
        if (value == null && obligatorio && !parcial) {
            errores.put(nombre, "Completa este campo.");
        } else if (value != null && value.isNull()) {
            errores.put(nombre, "El campo no puede ser nulo.");
            return null;
        }
        return value;
    }

    private String texto(String nombre, int minimo, int maximo, boolean obligatorio) {
        JsonNode value = campo(nombre, obligatorio);
        if (value == null) {
            return null;
        }
        if (!value.isString()) {
            errores.put(nombre, "Ingresa un texto válido.");
            return null;
        }
        String texto = value.stringValue();
        if (INVISIBLES.matcher(texto).find()) {
            errores.put(nombre, "El texto contiene caracteres de control o invisibles.");
            return null;
        }
        texto = Normalizer.normalize(ESPACIOS_EXTREMOS.matcher(texto).replaceAll(""), Normalizer.Form.NFC);
        int longitud = texto.codePointCount(0, texto.length());
        if (longitud < minimo || longitud > maximo) {
            errores.put(nombre, "Usa entre " + minimo + " y " + maximo + " caracteres.");
            return null;
        }
        return texto;
    }

    private void patron(String nombre, String value, Pattern pattern, String message) {
        if (value != null && !pattern.matcher(value).matches()) {
            errores.put(nombre, message);
        }
    }

    private void opcion(String nombre, String value, Set<String> opciones, String message) {
        if (value != null && !opciones.contains(value)) {
            errores.put(nombre, message);
        }
    }

    private LocalDate fechaNacimiento() {
        String nombre = "fechaNacimiento";
        JsonNode value = campo(nombre, true);
        if (value == null) {
            return null;
        }
        if (value.isString() && FECHA.matcher(value.stringValue()).matches()) {
            try {
                LocalDate fecha = LocalDate.parse(value.stringValue());
                LocalDate hoy = LocalDate.now(BOGOTA);
                if (fecha.isBefore(hoy.minusYears(121).plusDays(1)) || fecha.isAfter(hoy.minusYears(14))) {
                    errores.put(nombre, "El aprendiz debe tener entre 14 y 120 años.");
                }
                return fecha;
            } catch (DateTimeParseException ex) {
                // La expresión regular comprueba el formato, LocalDate comprueba el calendario.
            }
        }
        errores.put(nombre, "Usa una fecha válida con formato AAAA-MM-DD.");
        return null;
    }

    private Integer duracion() {
        JsonNode value = campo("duracion", true);
        if (value == null) {
            return null;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt()
                || value.intValue() < 1 || value.intValue() > 48) {
            errores.put("duracion", "Ingresa un número entero de 1 a 48 meses.");
            return null;
        }
        return value.intValue();
    }

    private Boolean estadoPrograma() {
        JsonNode value = campo("estado", false);
        if (value == null) {
            return null;
        }
        if (!value.isBoolean()) {
            errores.put("estado", "Envía true o false.");
            return null;
        }
        return value.booleanValue();
    }

    private void verificar() {
        for (String campo : datos.propertyNames()) {
            if (!"id".equals(campo) && !camposLeidos.contains(campo)) {
                errores.put(campo, "Este campo no está definido para el recurso.");
            }
        }
        if (!errores.isEmpty()) {
            throw new Invalid(errores.values().iterator().next(), errores);
        }
    }

    public static final class Invalid extends RuntimeException {
        private final Map<String, String> fields;

        Invalid(String message, Map<String, String> fields) {
            super(message);
            this.fields = fields;
        }

        public Map<String, String> getFields() {
            return fields;
        }
    }
}
