package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;

import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

public final class ErrorAssertions {

    private ErrorAssertions() {}

    // The standard error shape: timestamp, status, error, message and fields.
    public static ValidatableResponse assertErrorShape(ValidatableResponse response, int status, String reason) {
        return response
                .statusCode(status)
                .contentType(ContentType.JSON)
                .body("status", equalTo(status))
                .body("error", equalTo(reason))
                .body("message", not(emptyOrNullString()))
                .body("timestamp", notNullValue())
                .body("fields", notNullValue());
    }
}