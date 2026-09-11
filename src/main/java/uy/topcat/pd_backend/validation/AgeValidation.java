package uy.topcat.pd_backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.Period;

public class AgeValidation implements ConstraintValidator<ValidAge, LocalDate>{

    @Override
    public boolean isValid(LocalDate fechaNacimiento, ConstraintValidatorContext context) {

        // Obtiene la fecha actual
        LocalDate fechaActual = LocalDate.now();

        // Calcula la edad
        int edad = Period.between(fechaNacimiento, fechaActual).getYears();

        // Valida rango permitido
        return edad >= 17 && edad <= 80;
    }
}
