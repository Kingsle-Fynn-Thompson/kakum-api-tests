# API test strategy: Kakum Lodge booking API

## 1. Purpose and scope

The Kakum Lodge front desk relies on this API every day. This suite proves, on every push, that:

- a repeated create request never produces a duplicate booking (retry safety),
- an overlapping booking is rejected,
- every existing endpoint still behaves as its contract says.

The API under test is the final version of the Spring Web Fundamentals project (repository `Spring-Web-Kakum`, `main` branch). Its source code is never modified. The tests only call it over HTTP.

## 2. Tools

| Tool | Used for |
| --- | --- |
| Postman | Manual exploration and sanity checks. The collection is in `postman/`. |
| REST Assured with JUnit 5 | The automated suite, written as given/when/then. Versions are pinned in `pom.xml`. |
| OpenAPI spec (`openapi.yaml`) | The contract that response bodies are checked against. |
| Allure | The test report, generated on every run. |
| Docker | Packages the suite so it runs the same anywhere. |
| GitHub Actions | Runs the suite on every push, fails the build on a test failure, and publishes the results as an artifact. |

## 3. Endpoints and methods in scope

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/api/cabins` | List cabins |
| GET | `/api/cabins/{id}` | One cabin |
| POST | `/api/cabins` | Add a cabin |
| PUT | `/api/cabins/{id}` | Change a cabin |
| DELETE | `/api/cabins/{id}` | Remove a cabin |
| GET | `/api/bookings` | List bookings, optional `?cabinId=` |
| GET | `/api/bookings/{id}` | One booking |
| POST | `/api/bookings` | Make a booking (original endpoint) |
| PUT | `/api/bookings/{id}` | Change a booking |
| DELETE | `/api/bookings/{id}` | Cancel a booking (`204`, then `404`) |
| POST | `/api/cabins/{cabinId}/bookings` | Retry-safe booking, needs an `Idempotency-Key` header |
| GET | `/api/cabins/{cabinId}/availability?from=&to=` | Availability and price quote |
| GET | `/api/bookings/{id}/history` | Recorded history of a booking |

## 4. Approach

- **Independent tests.** The API keeps its data between tests, so each test creates what it needs, with its own dates and a fresh `Idempotency-Key` (a UUID). No test depends on the order of another.
- **Assert the contract, not the whole payload.** Tests check the status code, the relevant headers and the fields the contract promises. They do not compare the entire raw body, so a new pricing field later won't break an unrelated test. They also never assert on the wording of an error `message`. They check the `code` field instead.
- **Response bodies are validated against the OpenAPI spec**, and `409`, `404` and `400` responses are checked for the error shape: `timestamp`, `status`, `error`, `message`, `fields` (and `code` on `409`).
- **Given/when/then** layout in every test.

## 5. The two tests the brief asks for

| Guarantee | Test | What it proves |
| --- | --- | --- |
| Create is safe under retry | `BookingSafetyTest.aRepeatedCreateRequestNeverProducesADuplicate` | The first request returns `201` with a `Location` header. The same request and key sent again returns `200` with `Idempotent-Replayed: true` and the same booking id. A listing afterwards shows exactly one booking for those dates. |
| An overlapping booking is rejected | `BookingSafetyTest.anOverlappingBookingIsRejected` | After a booking exists, a second booking for overlapping dates on the same cabin returns `409` with `code: CABIN_UNAVAILABLE`, and nothing is saved. |

Two related tests sit beside them: reusing a key for a different request returns `409` with `code: IDEMPOTENCY_KEY_REUSED`, and arriving on the day another guest leaves is allowed.

## 6. Scenarios

Status shows whether the test exists yet. Update it when the suite is finished.

| ID | Endpoint | Scenario | Expected | Status |
| --- | --- | --- | --- | --- |
| SMK-1 | `GET /api/cabins` | API is up and lists cabins | `200`, JSON, at least one cabin | Done |
| CAB-1 | `GET /api/cabins` | List cabins | `200`, each cabin has `id`, `name`, `sleeps`, `nightlyRate` | Planned |
| CAB-2 | `GET /api/cabins/{id}` | Known cabin | `200`, fields match the contract | Planned |
| CAB-3 | `GET /api/cabins/{id}` | Unknown cabin | `404`, error shape | Planned |
| CAB-4 | `POST /api/cabins` | Valid cabin | `201`, `Location` header, body has the new `id` | Planned |
| CAB-5 | `POST /api/cabins` | Blank name, zero `sleeps` or negative rate | `400`, `fields` names the bad fields | Planned |
| CAB-6 | `PUT /api/cabins/{id}` | Valid change | `200`, body shows the new values | Planned |
| CAB-7 | `PUT /api/cabins/{id}` | Unknown cabin | `404` | Planned |
| CAB-8 | `DELETE /api/cabins/{id}` | Cabin created by the test | `204`, then `GET` returns `404` | Planned |
| CAB-9 | `DELETE /api/cabins/{id}` | Unknown cabin | `404` | Planned |
| BKG-1 | `GET /api/bookings` | List, and filter by `cabinId` | `200`, only that cabin's bookings | Planned |
| BKG-2 | `GET /api/bookings/{id}` | Known and unknown booking | `200` with contract fields, then `404` | Planned |
| BKG-3 | `POST /api/bookings` | Valid booking | `201`, `Location` header, contract fields | Planned |
| BKG-4 | `POST /api/bookings` | Unknown cabin, bad dates, missing fields | `404`, `400`, `400` with `fields` | Planned |
| BKG-5 | `PUT /api/bookings/{id}` | Valid change, unknown booking | `200` with new values, `404` | Planned |
| BKG-6 | `DELETE /api/bookings/{id}` | Existing booking | `204`, then `GET` returns `404` | Planned |
| BKG-7 | `DELETE /api/bookings/{id}` | Unknown booking | `404` | Planned |
| NEW-1 | `POST /api/cabins/{id}/bookings` | Valid booking | `201`, `Location`, `status` is `CONFIRMED`, price fields present | Planned |
| NEW-2 | `POST /api/cabins/{id}/bookings` | Repeated request, same key | `200`, same id, one booking in total | Done |
| NEW-3 | `POST /api/cabins/{id}/bookings` | Same key, different request | `409`, `code: IDEMPOTENCY_KEY_REUSED` | Done |
| NEW-4 | `POST /api/cabins/{id}/bookings` | Overlapping dates | `409`, `code: CABIN_UNAVAILABLE` | Done |
| NEW-5 | `POST /api/cabins/{id}/bookings` | Arrive on the day another guest leaves | `201` | Done |
| NEW-6 | `POST /api/cabins/{id}/bookings` | Unknown cabin | `404` | Planned |
| NEW-7 | `POST /api/cabins/{id}/bookings` | Missing key, bad body, invalid phone | `400` (with `fields` for the body) | Planned |
| AVL-1 | `GET .../availability` | Free range, clashing range, backwards or bad dates, unknown cabin | `200` available, `200` not available with booked ranges, `400`, `404` | Planned |
| HIS-1 | `GET /api/bookings/{id}/history` | New booking, cancelled booking, unknown booking | `CREATED` event, then `CANCELLED`, then `404` | Planned |

## 7. How another QA engineer runs it

1. Install JDK 21 and Maven.
2. Start the API: clone the API repository, then run `mvn spring-boot:run` (port 8080).
3. In this repository, run `mvn test`. To use another address: `mvn test -DbaseUrl=http://localhost:8081`.
4. To explore manually, import `postman/Kakum-Lodge-API.postman_collection.json` into Postman. It uses a `baseUrl` variable set to `http://localhost:8080`.
5. The Allure report and the pipeline are described in the test note.

## 8. Pass and fail

A run passes only if every test passes. Any failure fails the pipeline, so a duplicate booking or an overlap that slips through is caught before a release reaches the front desk.

## 9. Out of scope

Performance and load testing, security testing, and testing the API's internal code. The API stores data in memory, so persistence across restarts is not tested.
