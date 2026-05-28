package com.example.coupon.validation.validator;

import com.example.coupon.validation.ValidCountryCode;
import com.neovisionaries.i18n.CountryCode;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import static com.neovisionaries.i18n.CountryCode.UNDEFINED;
import static java.util.Objects.nonNull;

public class CountryCodeValidator implements ConstraintValidator<ValidCountryCode, CountryCode> {

    @Override
    public boolean isValid(CountryCode value, ConstraintValidatorContext context) {
        return nonNull(value) && value != UNDEFINED;
    }
}
