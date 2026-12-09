package es.tracker.servicio;

import java.util.regex.Pattern;

/**
 * Comprobaciones que usan varios servicios.
 */
final class Validaciones {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9 ]{9,15}$");

    private Validaciones() {
    }

    /**
     * Comprueba que una url, si se ha escrito, empiece por http:// o https://.
     *
     * @param url   la url, puede estar vacia
     * @param campo nombre del campo para el mensaje de error
     * @throws IllegalArgumentException si la url no tiene el formato correcto
     */
    static void comprobarUrl(String url, String campo) {
        if (url == null || url.isBlank()) {
            return;
        }
        String limpia = url.strip();
        boolean empiezaBien = limpia.startsWith("http://") || limpia.startsWith("https://");
        if (!empiezaBien || limpia.contains(" ") || limpia.length() <= "https://".length()) {
            throw new IllegalArgumentException(campo + " tiene que empezar por http:// o https:// y no puede tener espacios.");
        }
    }

    /**
     * Comprueba que un correo, si se ha escrito, tenga la forma nombre@dominio.ext.
     *
     * @param email el correo, puede estar vacio
     * @throws IllegalArgumentException si el correo no tiene el formato correcto
     */
    static void comprobarEmail(String email) {
        if (email != null && !email.isBlank() && !EMAIL.matcher(email.strip()).matches()) {
            throw new IllegalArgumentException("El email no es válido. Ejemplo: nombre@empresa.com");
        }
    }

    /**
     * Comprueba que un telefono, si se ha escrito, tenga solo numeros y espacios
     * (y un + al principio), entre 9 y 15 caracteres.
     *
     * @param telefono el telefono, puede estar vacio
     * @throws IllegalArgumentException si el telefono no tiene el formato correcto
     */
    static void comprobarTelefono(String telefono) {
        if (telefono != null && !telefono.isBlank() && !TELEFONO.matcher(telefono.strip()).matches()) {
            throw new IllegalArgumentException("El teléfono solo puede tener números y espacios, por ejemplo 600 123 456.");
        }
    }

    /**
     * Comprueba que un texto obligatorio se haya escrito.
     *
     * @param texto   el texto
     * @param mensaje mensaje de error si falta
     * @return el texto sin espacios al principio ni al final
     * @throws IllegalArgumentException si el texto es null o esta en blanco
     */
    static String obligatorio(String texto, String mensaje) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return texto.strip();
    }

    /**
     * Comprueba que un dato obligatorio se haya rellenado.
     *
     * @param valor   el dato
     * @param mensaje mensaje de error si falta
     * @throws IllegalArgumentException si el dato es null
     */
    static void obligatorio(Object valor, String mensaje) {
        if (valor == null) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    /**
     * Limpia un texto opcional: quita los espacios y lo deja en null si esta vacio,
     * para que en la base de datos se guarde NULL.
     *
     * @param texto el texto, puede ser null
     * @return el texto limpio, o null si estaba vacio
     */
    static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
