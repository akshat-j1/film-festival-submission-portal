package edu.sst.filmfestivalsubmissionportal.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = NoExplicitNullsValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface NoExplicitNulls {

    String message() default "Explicit null values are not allowed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
