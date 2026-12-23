# Kakum Lodge API tests

Automated REST Assured tests for the Kakum Lodge booking API (from the Spring Web Fundamentals lab).
The API's code is not modified. These tests only call it over HTTP.

## Running the tests

1. Start the API on port 8080 (in the API repository: `mvn spring-boot:run`).
2. In this repository: `mvn test`

To test an API running elsewhere, set the base URL:

    mvn test -DbaseUrl=http://localhost:8081