package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.kakum.lodge.apitests.ErrorAssertions.assertErrorShape;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CabinEndpointTest extends BaseApiTest {

    private static final int UNKNOWN_ID = 999999;

    private static String cabinJson(String name, int sleeps, String rate) {
        return """
                {"name":"%s","sleeps":%d,"nightlyRate":%s}
                """.formatted(name, sleeps, rate);
    }

    // Each test that needs a cabin makes its own, so tests never depend on each other.
    private int createCabin() {
        return given()
                .contentType(ContentType.JSON)
                .body(cabinJson("Test Cabin", 4, "300.00"))
        .when()
                .post("/api/cabins")
        .then()
                .statusCode(201)
                .extract().path("id");
    }

    @Test
    @DisplayName("CAB-1 GET /api/cabins lists cabins with the contract fields")
    void listsCabins() {
        given()
        .when()
                .get("/api/cabins")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("size()", greaterThan(0))
                .body("id", everyItem(notNullValue()))
                .body("name", everyItem(not(emptyOrNullString())))
                .body("sleeps", everyItem(greaterThanOrEqualTo(1)))
                .body("nightlyRate", everyItem(notNullValue()));
    }

    @Test
    @DisplayName("CAB-2 GET /api/cabins/{id} returns a known cabin")
    void getsAKnownCabin() {
        given()
        .when()
                .get("/api/cabins/3")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo(3))
                .body("name", not(emptyOrNullString()))
                .body("sleeps", greaterThanOrEqualTo(1))
                .body("nightlyRate", notNullValue());
    }

    @Test
    @DisplayName("CAB-3 GET /api/cabins/{id} for an unknown cabin returns 404 in the standard shape")
    void anUnknownCabinReturns404() {
        assertErrorShape(
                given().when().get("/api/cabins/" + UNKNOWN_ID).then(), 404, "Not Found")
                .body("code", nullValue());
    }

    @Test
    @DisplayName("CAB-4 POST /api/cabins creates a cabin and returns 201 with a Location header")
    void createsACabin() {
        Response response = given()
                .contentType(ContentType.JSON)
                .body(cabinJson("River View", 6, "450.00"))
        .when()
                .post("/api/cabins")
        .then()
                .statusCode(201)
                .contentType(ContentType.JSON)
                .header("Location", matchesPattern(".*/api/cabins/\\d+"))
                .body("id", notNullValue())
                .body("name", equalTo("River View"))
                .body("sleeps", equalTo(6))
                .extract().response();

        assertEquals(450.00, response.jsonPath().getDouble("nightlyRate"), 0.001);
        assertTrue(response.getHeader("Location").endsWith("/api/cabins/" + response.jsonPath().getInt("id")),
                "Location must point at the new cabin");
    }

    @Test
    @DisplayName("CAB-5 POST /api/cabins with invalid input returns 400 naming the bad fields")
    void rejectsAnInvalidCabin() {
        assertErrorShape(
                given().contentType(ContentType.JSON)
                        .body(cabinJson("", 0, "-5"))
                .when().post("/api/cabins")
                .then(), 400, "Bad Request")
                .body("fields.name", notNullValue())
                .body("fields.sleeps", notNullValue())
                .body("fields.nightlyRate", notNullValue());
    }

    @Test
    @DisplayName("CAB-5b POST /api/cabins with malformed JSON returns 400 in the standard shape")
    void rejectsMalformedJson() {
        assertErrorShape(
                given().contentType(ContentType.JSON)
                        .body("{ this is not json")
                .when().post("/api/cabins")
                .then(), 400, "Bad Request");
    }

    @Test
    @DisplayName("CAB-6 PUT /api/cabins/{id} changes a cabin")
    void updatesACabin() {
        int id = createCabin();

        Response response = given()
                .contentType(ContentType.JSON)
                .body(cabinJson("Renamed Cabin", 6, "500.00"))
        .when()
                .put("/api/cabins/" + id)
        .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("name", equalTo("Renamed Cabin"))
                .body("sleeps", equalTo(6))
                .extract().response();
        assertEquals(500.00, response.jsonPath().getDouble("nightlyRate"), 0.001);

        // The change must be stored, not just echoed back.
        given()
        .when()
                .get("/api/cabins/" + id)
        .then()
                .statusCode(200)
                .body("name", equalTo("Renamed Cabin"));
    }

    @Test
    @DisplayName("CAB-6b PUT /api/cabins/{id} with invalid input returns 400")
    void rejectsAnInvalidCabinUpdate() {
        int id = createCabin();

        assertErrorShape(
                given().contentType(ContentType.JSON)
                        .body(cabinJson("", 0, "-5"))
                .when().put("/api/cabins/" + id)
                .then(), 400, "Bad Request")
                .body("fields.name", notNullValue());
    }

    @Test
    @DisplayName("CAB-7 PUT /api/cabins/{id} for an unknown cabin returns 404")
    void updatingAnUnknownCabinReturns404() {
        assertErrorShape(
                given().contentType(ContentType.JSON)
                        .body(cabinJson("Ghost Cabin", 2, "100.00"))
                .when().put("/api/cabins/" + UNKNOWN_ID)
                .then(), 404, "Not Found");
    }

    @Test
    @DisplayName("CAB-8 DELETE /api/cabins/{id} removes a cabin")
    void deletesACabin() {
        int id = createCabin();

        given().when().delete("/api/cabins/" + id).then().statusCode(204);
        given().when().get("/api/cabins/" + id).then().statusCode(404);
    }

    @Test
    @DisplayName("CAB-9 DELETE /api/cabins/{id} for an unknown cabin returns 404")
    void deletingAnUnknownCabinReturns404() {
        assertErrorShape(
                given().when().delete("/api/cabins/" + UNKNOWN_ID).then(), 404, "Not Found");
    }
}