# TEST_REPORT.md

## Build Result

All modules compiled and all tests passed successfully.

```
[INFO] Reactor Summary for airport-management 0.0.1-SNAPSHOT:
[INFO] airport-management ................................. SUCCESS [  2.451 s]
[INFO] discovery-server ................................... SUCCESS [ 11.357 s]
[INFO] api-gateway ........................................ SUCCESS [  4.256 s]
[INFO] passenger-service .................................. SUCCESS [ 37.920 s]
[INFO] booking-service .................................... SUCCESS [ 51.103 s]
[INFO] flight-service ..................................... SUCCESS [ 51.219 s]
[INFO] airline-service .................................... SUCCESS [ 32.356 s]
[INFO] baggage-service .................................... SUCCESS [ 55.531 s]
[INFO] auth-service ....................................... SUCCESS [ 30.793 s]
[INFO] web-app ............................................ SUCCESS [ 42.404 s]
[INFO] BUILD SUCCESS
```

**Total tests: 362 | Failed: 0 | Skipped: 0**

---

## Test Summary by Module

### airline-service — 26 tests

| Test Class | Tests | Type |
|---|---|---|
| `AirlineControllerIntegrationTest` | 6 | Integration (MockMvc) |
| `AirlineServiceIntegrationTest` | 6 | Integration (SpringBootTest) |
| `JWTUtilsTest` | 9 | Unit (SpringBootTest) |
| `AirlineJWTFilterIntegrationTest` | 5 | Integration (MockMvc + real JWT) |

**What is tested:** GET airline by id (found/not found), GET aircraft type by id (found/not found/wrong airline), authorization (unauthorized without role), JWT token validation and claims extraction (username, role, passengerId, airlineId), JWT request filter with real Bearer tokens (valid, invalid, expired, missing prefix).

---

### auth-service — 20 tests

| Test Class | Tests | Type |
|---|---|---|
| `AuthServiceIntegrationTest` | 11 | Integration (SpringBootTest) |
| `AuthControllerIntegrationTest` | 9 | Integration (MockMvc) |

**What is tested:** User registration (success, duplicate username), login (success, wrong password, unknown user), JWT token generation and validation, role assignment, password encoding.

---

### baggage-service — 52 tests

| Test Class | Tests | Type |
|---|---|---|
| `BaggageClaimServiceTest` | 16 | Integration (SpringBootTest) |
| `BaggageClaimControllerIntegrationTest` | 5 | Integration (MockMvc) |
| `LostAndFoundServiceTest` | 16 | Integration (SpringBootTest) |
| `LostAndFoundControllerIntegrationTest` | 15 | Integration (MockMvc) |

**What is tested:** Baggage claim creation, retrieval by id/passenger/booking/flight, receipt issuance, lost and found report creation, status transitions, item matching, RBAC enforcement (BAGGAGE_HANDLER, AIRPORT_ADMIN, PASSENGER scoping).

---

### booking-service — 96 tests

| Test Class | Tests | Type |
|---|---|---|
| `BookingServiceIntegrationTest` | 43 | Integration (SpringBootTest + Mockito) |
| `BookingControllerIntegrationTest` | 37 | Integration (MockMvc + Mockito) |
| `JourneyServiceTest` | 16 | Integration (SpringBootTest + Mockito) |

**What is tested:** Booking creation (PASSENGER scoped, AIRPORT_ADMIN with explicit passengerId, invalid travel class, missing passenger/flight via Feign), booking cancellation (creator only, already cancelled), ticket management (add tickets, seat assignment, baggage claim creation on check-in, seat conflict, Feign failure), booking access control (MBAC: creator, ticket holder, staff), journey listing (passenger scoping, admin sees all, filter by state), journey retrieval, journey owner check, flight status propagation to journeys, current journey detection.

---

### flight-service — 37 tests

| Test Class | Tests | Type |
|---|---|---|
| `FlightServiceIntegrationTest` | 14 | Integration (SpringBootTest + Mockito) |
| `FlightControllerIntegrationTest` | 14 | Integration (MockMvc + Mockito) |
| `JWTUtilsTest` | 9 | Unit (SpringBootTest) |

**What is tested:** Flight creation (valid, duplicate flight number, missing airline/aircraft type via Feign, departure in the past, arrival before departure), flight listing with filters (origin, destination), flight retrieval by id, flight status update (valid transitions, invalid transitions, service unavailable), RBAC (AIRLINE_REP only for own airline, AIRPORT_ADMIN for any, PASSENGER read-only), JWT claims extraction.

---

### passenger-service — 23 tests

| Test Class | Tests | Type |
|---|---|---|
| `PassengerControllerIntegrationTest` | 6 | Integration (MockMvc) |
| `PassengerServiceTest` | 10 | Integration (SpringBootTest) |
| `JWTUtilsTest` | 7 | Unit (SpringBootTest) |

**What is tested:** Passenger retrieval by id (found/not found), search by email (exact match), search by document number (exact match), authorization (PASSENGER cannot search, CHECKIN_AGENT can), passenger creation (new email, duplicate email returns existing, name update on existing without name), travel document addition, JWT claims extraction.

---

### web-app — 108 tests

| Test Class | Tests | Type |
|---|---|---|
| `JWTUtilsTest` | 15 | Unit (SpringBootTest) |
| `SecurityRulesTest` | 13 | Integration (MockMvc) |
| `BookingWebControllerTest` | 18 | Integration (MockMvc + Mockito) |
| `FlightWebControllerTest` | 14 | Integration (MockMvc + Mockito) |
| `LostAndFoundWebControllerTest` | 13 | Integration (MockMvc + Mockito) |
| `ProfileWebControllerTest` | 8 | Integration (MockMvc + Mockito) |
| `PassengerWebControllerTest` | 6 | Integration (MockMvc + Mockito) |
| `JourneyWebControllerTest` | 7 | Integration (MockMvc + Mockito) |
| `AuthControllerTest` | 7 | Integration (MockMvc) |
| `HomeControllerTest` | 4 | Integration (MockMvc) |
| `ItemsWebControllerTest` | 3 | Integration (MockMvc + Mockito) |

**What is tested:** Web application security rules (redirect to login when unauthenticated, role-based page access), booking list/detail/create/cancel flows, flight search and detail, lost and found report creation and status update, passenger lookup, journey list and detail, profile page, login/logout, items listing, JWT storage and parsing in the SSR session.

---

## Coverage Report

Coverage was measured using JaCoCo and generated with `mvn verify`. The project requirement is **≥ 50% line coverage per module**. All modules meet or exceed this threshold.

| Module | Instructions | Branches | Methods |
|---|---|---|---|
| airline-service | 73% | 85% | 81% |
| auth-service | 64% | 57% | 88% |
| baggage-service | 69% | 60% | 59% |
| booking-service | 73% | 68% | 74% |
| flight-service | 75% | 58% | 59% |
| passenger-service | 78% | 62% | 79% |
| web-app | 70% | 58% | 70% |

### Coverage Detail by Module

#### airline-service

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.airline.security.jwt | 100% | 100% |
| pt.iadi.airline.security | 71% | n/a |
| pt.iadi.airline.service | 100% | 100% |
| pt.iadi.airline.controller | 100% | n/a |
| pt.iadi.airline.dto | 100% | n/a |
| pt.iadi.airline.domain | 87% | n/a |
| pt.iadi.airline.exception | 94% | 50% |
| pt.iadi.airline (main) | 1% | 0% |
| Total |	225 of 862	73%	| 3 of 20	85% |

#### auth-service

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.auth.service | 100% | 100% |
| pt.iadi.auth.dto | 100% | n/a |
| pt.iadi.auth.security.jwt | 100% | n/a |
| pt.iadi.auth.security | 100% | n/a |
| pt.iadi.auth.controller | 100% | n/a |
| pt.iadi.auth.domain | 77% | n/a |
| pt.iadi.auth.exception | 70% | 33% |
| pt.iadi.auth (main) | 1% | 0% |
| Total	| 313 of 873	64%	| 6 of 14	57% |

#### baggage-service

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.baggage.service | 95% | 85% |
| pt.iadi.baggage.security | 86% | n/a |
| pt.iadi.baggage (main) | 97% | 100% |
| pt.iadi.baggage.domain | 73% | n/a |
| pt.iadi.baggage.controller | 48% | 0% |
| pt.iadi.baggage.dto | 46% | n/a |
| pt.iadi.baggage.exception | 37% | 20% |
| pt.iadi.baggage.security.jwt | 9% | 7% |
| pt.iadi.baggage.config | 8% | 0% |
| Total	| 831 of 2 696	69%	| 42 of 106	60% | 

#### booking-service

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.booking.service | 95% | 79% |
| pt.iadi.booking.security | 80% | n/a |
| pt.iadi.booking.domain | 95% | n/a |
| pt.iadi.booking.controller | 61% | n/a |
| pt.iadi.booking.dto | 77% | n/a |
| pt.iadi.booking.exception | 53% | 33% |
| pt.iadi.booking.security.jwt | 9% | 7% |
| pt.iadi.booking.config | 8% | 0% |
| pt.iadi.booking (main) | 1% | 0% |
| Total	| 830 of 3 192	73% |	71 of 226	68% |

#### flight-service

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.flight (main) | 95% | 100% |
| pt.iadi.flight.service | 93% | 67% |
| pt.iadi.flight.exception | 92% | 50% |
| pt.iadi.flight.controller | 100% | n/a |
| pt.iadi.flight.security.jwt | 66% | 64% |
| pt.iadi.flight.security | 72% | n/a |
| pt.iadi.flight.dto | 65% | n/a |
| pt.iadi.flight.domain | 45% | n/a |
| pt.iadi.flight.config | 8% | 0% |
|Total |	532 of 2 141	75%	| 36 of 86	58% |

#### passenger-service

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.passenger.service | 97% | 77% |
| pt.iadi.passenger.exception | 94% | 50% |
| pt.iadi.passenger (main) | 92% | 100% |
| pt.iadi.passenger.domain | 88% | n/a |
| pt.iadi.passenger.dto | 81% | n/a |
| pt.iadi.passenger.controller | 54% | n/a |
| pt.iadi.passenger.security | 67% | n/a |
| pt.iadi.passenger.security.jwt | 53% | 35% |
| Total |	252 of 1 149	78%	| 15 of 40	62% |

#### web-app

| Package | Instructions | Branches |
|---|---|---|
| pt.iadi.webapp.advice | 100% | 87% |
| pt.iadi.webapp.controller | 82% | 70% |
| pt.iadi.webapp.security.jwt | 73% | 85% |
| pt.iadi.webapp.dto | 72% | 50% |
| pt.iadi.webapp.security | 42% | 0% |
| pt.iadi.webapp.exception | 23% | 0% |
| pt.iadi.webapp (main) | 23% | n/a |
| pt.iadi.webapp.client | 13% | 0% |
|Total |	1 359 of 4 595	70%	| 91 of 218	58%|

---


