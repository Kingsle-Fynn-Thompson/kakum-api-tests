package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.greaterThan;

class SmokeTest extends BaseApiTest {

    @Test
    void theApiIsUpAndListsCabins() {
        given()
        .when()
            .get("/api/cabins")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("size()", greaterThan(0));
    }
}