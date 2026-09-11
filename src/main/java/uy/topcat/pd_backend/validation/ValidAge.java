package uy.topcat.pd_backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AgeValidation.class)
public @interface ValidAge {

    String message() default "La edad debe estar entre 17 y 80 años";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}


