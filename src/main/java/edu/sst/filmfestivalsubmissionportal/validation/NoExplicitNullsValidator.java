package edu.sst.filmfestivalsubmissionportal.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Map;

public class NoExplicitNullsValidator implements ConstraintValidator<NoExplicitNulls, ExplicitNullCheckable> {

    @Override
    public boolean isValid(ExplicitNullCheckable value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        Map<String, String> errors = value.explicitNullErrors();
        if (errors.isEmpty()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        for (Map.Entry<String, String> entry : errors.entrySet()) {
            context.buildConstraintViolationWithTemplate(entry.getValue())
                    .addPropertyNode(entry.getKey())
                    .addConstraintViolation();
        }
        return false;
    }
}
