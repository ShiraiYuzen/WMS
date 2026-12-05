package com.example.wms.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void init() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void pickConfirmItemIdMustBePositive() {
        PickConfirmItemRequest req = new PickConfirmItemRequest();
        req.setItemId(0L);
        Set<ConstraintViolation<PickConfirmItemRequest>> v = validator.validate(req);
        assertThat(v).isNotEmpty();
        assertThat(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("itemId"))).isTrue();

        req.setItemId(1L);
        assertThat(validator.validate(req)).isEmpty();
    }

    @Test
    void loginRequiresUsernameAndPassword() {
        LoginRequest req = new LoginRequest();
        assertThat(validator.validate(req)).hasSizeGreaterThanOrEqualTo(2);
        req.setUsername("u");
        req.setPassword("p");
        assertThat(validator.validate(req)).isEmpty();
    }
}
