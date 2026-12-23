package uy.topcat.pd_backend.validation;

import java.util.regex.Pattern;
import uy.topcat.pd_backend.exception.BusinessException;

/**
 * Validación estricta (6 a 8 dígitos sin puntos ni guión) y normalización para búsquedas
 * de la cédula de identidad uruguaya.
 */
public final class CedulaUruguaya {

    private static final Pattern FORMATO_VALIDO = Pattern.compile("^\\d{6,8}$");
    private static final Pattern SOLO_FORMATO_NUMERICO = Pattern.compile("^[0-9.\\-\\s]+$");
    private static final int[] PESOS = {2, 9, 8, 7, 6, 3, 4};

    private CedulaUruguaya() {
    }

    public static boolean esValida(String ci) {
        if (ci == null || !FORMATO_VALIDO.matcher(ci).matches()) {
            return false;
        }

        String ciConCeros = String.format("%8s", ci).replace(' ', '0');
        String cuerpo = ciConCeros.substring(0, 7);
        if ("0000000".equals(cuerpo)) {
            return false;
        }

        int suma = 0;
        for (int i = 0; i < PESOS.length; i++) {
            suma += (ciConCeros.charAt(i) - '0') * PESOS[i];
        }
        int esperado = (10 - (suma % 10)) % 10;
        int verificador = ciConCeros.charAt(7) - '0';
        return verificador == esperado;
    }

    public static String normalizar(String ci) {
        if (!esValida(ci)) {
            throw new BusinessException("La cédula no es válida.");
        }
        return ci;
    }

    public static String normalizarParaBusqueda(String valor) {
        if (valor == null) {
            return "";
        }
        String trimmed = valor.trim();
        if (SOLO_FORMATO_NUMERICO.matcher(trimmed).matches()) {
            String digitos = trimmed.replaceAll("[^0-9]", "");
            if (!digitos.isEmpty()) {
                return digitos;
            }
        }
        return trimmed;
    }
}
