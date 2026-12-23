package uy.topcat.pd_backend.validation;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CiValidation.class)
public @interface ValidCI {

        String message() default "La cédula no es válida.";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

