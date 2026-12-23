package com.kakum.lodge.apitests;

import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeAll;

public abstract class BaseApiTest {

    @BeforeAll
    static void configureRestAssured() {
        // The API's address comes from -DbaseUrl=..., then the BASE_URL variable, then a local default.
        RestAssured.baseURI = System.getProperty("baseUrl",
                System.getenv().getOrDefault("BASE_URL", "http://localhost:8080"));
    }
}