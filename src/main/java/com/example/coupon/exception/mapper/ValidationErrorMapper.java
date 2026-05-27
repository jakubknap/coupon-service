package com.example.coupon.exception.mapper;

import com.example.coupon.exception.dto.FieldError;
import lombok.experimental.UtilityClass;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;

import java.util.Set;
import java.util.stream.Collectors;

@UtilityClass
public class ValidationErrorMapper {

    private static final String GLOBAL_FIELD = "object";

    public static Set<FieldError> mapBindingResult(BindingResult bindingResult) {
        return bindingResult.getAllErrors()
                            .stream()
                            .map(ValidationErrorMapper::toFieldError)
                            .collect(Collectors.toSet());
    }

    private static FieldError toFieldError(ObjectError error) {
        if (error instanceof org.springframework.validation.FieldError fieldError) {
            return new FieldError(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return new FieldError(GLOBAL_FIELD, error.getDefaultMessage());
    }
}
