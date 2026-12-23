package uy.topcat.pd_backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CiValidation implements ConstraintValidator<ValidCI, String> {

    @Override
    public boolean isValid(String ci, ConstraintValidatorContext context) {
        return CedulaUruguaya.esValida(ci);
    }
}
