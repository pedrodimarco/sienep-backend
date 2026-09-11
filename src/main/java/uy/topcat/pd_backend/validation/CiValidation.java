package uy.topcat.pd_backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CiValidation implements ConstraintValidator<ValidCI, String> {

    @Override
    public boolean isValid(String ci, ConstraintValidatorContext context) {

        String ciLimpia = ci.replaceAll("[^0-9]", "");
        char digitoVerificador = ciLimpia.charAt(ciLimpia.length() - 1);
        int resultado = 0;
        String numeroBase = "2987634";

        // Completa con ceros a la izquierda hasta tener 8 dígitos
        String ciConCeros = String.format("%8s", ciLimpia).replace(" ", "0");

        // Recorre cada dígito y realiza el cálculo
        for (int i = 0; i < numeroBase.length(); i++) {
            int digitoBase = Character.getNumericValue(numeroBase.charAt(i));
            int digitoCi = Character.getNumericValue(ciConCeros.charAt(i));
            resultado += (digitoBase * digitoCi) % 10;
        }

        // Calcula el dígito verificador esperado
        int digitoCalculado;

        if (resultado % 10 == 0) {
            digitoCalculado = 0;
        } else {
            digitoCalculado = 10 - (resultado % 10);
        }

        // Compara el dígito ingresado con el calculado
        return Character.getNumericValue(digitoVerificador) == digitoCalculado;
    }
}
