# Airport Management System - Architecture


# 1. General Description of the System Architecture

The Airport Management System follows a microservices architecture, using independent Spring Boot modules and the database-per-service pattern. Each microservice owns its data and communicates with other services through REST APIs and virtual foreign keys instead of direct database relationships.

The implemented system is composed of the following modules:

- `discovery-server`
- `api-gateway`
- `auth-service`
- `airline-service`
- `flight-service`
- `passenger-service`
- `booking-service`
- `baggage-service`
- `web-app`

The backend APIs are accessed through the API Gateway. The gateway routes requests to the correct microservice and applies API key validation. Authentication and authorization are based on JWT tokens. The web application is server-side rendered and communicates with the backend through the API Gateway using Feign clients.

Compared to the initial architecture from Part 1, the final implementation was simplified and adapted to the mandatory and additional user stories. Some resources originally planned, such as terminals, handling zones, transit events, stops and independent amenity endpoints, were not exposed in the final REST API.

---

# 2. Implemented Microservices

## 2.1 Discovery Server

The discovery server uses Eureka and allows the microservices to register themselves dynamically. This enables the API Gateway and Feign clients to discover services by name instead of hardcoded URLs.

**Port:** `8761`

---

## 2.2 API Gateway

The API Gateway is the single entry point for backend API requests. It forwards requests to the corresponding microservice and helps centralize cross-cutting concerns such as API key validation and routing.

**Port:** `8080`

### Implemented Gateway Routes

| Gateway Path | Target Service |
|---|---|
| `/api/auth/**` | `auth-service` |
| `/api/airlines/**` | `airline-service` |
| `/api/flights/**` | `flight-service` |
| `/api/passengers/**` | `passenger-service` |
| `/api/bookings/**` | `booking-service` |
| `/api/journeys/**` | `booking-service` |
| `/api/baggage-claims/**` | `baggage-service` |
| `/api/items/**` | `baggage-service` |
| `/api/lost-and-found/**` | `baggage-service` |


---

## 2.3 Auth Service

The `auth-service` is responsible for authenticating users and issuing JWT tokens. It supports two authentication flows:

- staff users authenticate with username and password;
- passengers authenticate through GitHub OAuth2 in the web application.

The generated JWT includes the username, role and optional identifiers such as `passengerId` or `airlineId`, which are later used by other services to enforce RBAC and MBAC rules.

**Port:** `8086`

### Auth Service API

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/login` | Authenticates staff users with username and password |
| POST | `/api/auth/login/oauth2` | Authenticates or registers passengers using OAuth2 data |
| PATCH | `/api/auth/users/{id}` | Updates the passengerId or airlineId linked to an application user |

### Main DTOs

- `StaffLoginRequest`
- `OauthLoginRequest`
- `AuthResponse`
- `UpdateAppUserRequest`

---

## 2.4 Airline Service

The `airline-service` manages airlines and their aircraft types. It is used by the flight-service to validate airline and aircraft type references.

**Port:** `8081`

### Airline Service API

| Method | Path | Description |
|---|---|---|
| GET | `/api/airlines/{id}` | Finds an airline by id |
| GET | `/api/airlines/{id}/aircraft-types/{typeId}` | Finds a specific aircraft type of an airline |

### Data Model

```mermaid
erDiagram
    AIRLINE ||--o{ AIRCRAFT_TYPE : "has"

    AIRLINE {
        long id PK
        string name
        string iataCode
    }

    AIRCRAFT_TYPE {
        long id PK
        string model
        long airlineId FK
    }
```

---

## 2.5 Flight Service

The `flight-service` manages flight creation, flight search, flight details and flight status updates. The final implementation stores schedule information directly in the flight representation instead of exposing independent schedule endpoints.

**Port:** `8084`

### Flight Service API

| Method | Path | Description | Query Parameters                |
|---|---|---|---------------------------------|
| GET | `/api/flights` | Searches flights | `origin`, `destination`, `date` |
| POST | `/api/flights` | Creates a flight | -                               |
| GET | `/api/flights/{id}` | Finds a flight by id | -                               |
| PATCH | `/api/flights/{id}` | Updates the flight status | -                               |

### Main DTOs

- `CreateFlightRequest`
- `UpdateFlightStatusRequest`
- `SearchFlightRequest`
- `FlightResponse`

### Data Model

```mermaid
erDiagram
    FLIGHT {
        long id PK
        string flightNumber
        string route
        string origin
        string destination
        string status
        datetime dateOfOperation
        long airlineId "VFK airline-service"
        long aircraftTypeId "VFK airline-service"
        datetime scheduleDeparture
        datetime scheduleArrival
        int operationDays
    }
```

---

## 2.6 Passenger Service

The `passenger-service` manages passenger profiles and travel documents. Passenger profiles are used by the web application and by other services through virtual foreign keys.

**Port:** `8085`

### Passenger Service API

| Method | Path | Description | Query Parameters          |
|---|---|---|---------------------------|
| GET | `/api/passengers` | Searches passengers | `email`, `documentNumber` |
| POST | `/api/passengers` | Creates a passenger | -                         |
| POST | `/api/passengers/{id}/travel-documents` | Adds a travel document to a passenger | -                         |
| GET | `/api/passengers/{id}` | Finds a passenger by id | -                         |

### Main DTOs

- `CreatePassengerRequest`
- `CreateTravelDocumentRequest`
- `SearchPassengerRequest`
- `PassengerResponse`
- `TravelDocumentResponse`

### Data Model

```mermaid
erDiagram
    PASSENGER ||--o{ TRAVEL_DOCUMENT : "holds"

    PASSENGER {
        long id PK
        string email
        string name
    }

    TRAVEL_DOCUMENT {
        long id PK
        string type
        string issueCountry
        string documentNumber
        long passengerId FK
    }
```

---

## 2.7 Booking and Journey Service

The `booking-service` manages bookings, tickets and journeys. Bookings represent reservations for flights. Tickets are associated with bookings and passengers. Journeys are automatically created/updated as part of the booking and check-in flow.

**Port:** `8083`

### Booking API

| Method | Path | Description | Query Parameters                                        |
|---|---|---|---------------------------------------------------------|
| GET | `/api/bookings` | Searches bookings | `passengerId`, `flightId`, `status`, `bookingReference` |
| POST | `/api/bookings` | Creates a booking | -                                                       |
| POST | `/api/bookings/{id}/tickets` | Adds tickets to a booking | -                                                       |
| PATCH | `/api/bookings/{id}/tickets/{ticketId}` | Updates ticket data, such as seat/check-in information | -                                                       |
| GET | `/api/bookings/{id}` | Finds a booking by id | -                                                       |
| DELETE | `/api/bookings/{id}` | Deletes/cancels a booking | -                                                       |

### Journey API

| Method | Path | Description | Query Parameters                                |
|---|---|---|-------------------------------------------------|
| GET | `/api/journeys` | Searches journeys | `state`, `bookingId`, `flightId`, `passengerId` |
| GET | `/api/journeys?current=true` | Returns the passenger's current active journey | -                                               |
| PATCH | `/api/journeys` | Updates journeys for a flight | `flightId`                                      |
| GET | `/api/journeys/{id}` | Finds a journey by id | -                                               |
| PATCH | `/api/journeys/{id}` | Updates a journey | -                                               |

### Main DTOs

- `CreateBookingRequest`
- `CreateTicketRequest`
- `UpdateTicketRequest`
- `UpdateJourneyRequest`
- `SearchBookingRequest`
- `SearchJourneyRequest`
- `BookingResponse`
- `TicketResponse`
- `JourneyResponse`

### Data Model

```mermaid
erDiagram
    BOOKING ||--o{ TICKET : "contains"
    JOURNEY ||--|| BOOKING : "tracks"

    BOOKING {
        long id PK
        string status
        string bookingReference
        long passengerId "VFK passenger-service"
        long flightId "VFK flight-service"
    }

    TICKET {
        long id PK
        string seat
        string travelClass
        double price
        long passengerId "VFK passenger-service"
        long bookingId FK
    }

    JOURNEY {
        long id PK
        string state
        long bookingId FK
        long flightId "VFK flight-service"
        long passengerId "VFK passenger-service"
        long baggageClaimId "VFK baggage-service, optional"
    }
```

---

## 2.8 Baggage Service

The `baggage-service` manages baggage claims, baggage items and lost-and-found reports. It validates references to passengers, bookings and flights using virtual foreign keys and Feign clients.

**Port:** `8082`

### Baggage Claim API

| Method | Path | Description | Query Parameters                                        |
|---|---|---|---------------------------------------------------------|
| GET | `/api/baggage-claims` | Searches baggage claims | `passengerId`, `flightId`, `bookingId`, `receiptIssued` |
| POST | `/api/baggage-claims` | Creates a baggage claim | -                                                       |
| GET | `/api/baggage-claims/{id}` | Finds a baggage claim by id | -                                                       |

### Item API

| Method | Path | Description | Query Parameters |
|---|---|---|------------------|
| GET | `/api/items` | Lists/searches baggage items | `baggageClaimId` |
| GET | `/api/items/{id}` | Finds an item by id | -                |

### Lost and Found API

| Method | Path | Description | Query Parameters |
|---|---|---|------------------|
| GET | `/api/lost-and-found` | Lists lost-and-found reports | `status`         |
| POST | `/api/lost-and-found` | Creates a lost-and-found report | -                |
| GET | `/api/lost-and-found/{id}` | Finds a report by id | -                |
| PATCH | `/api/lost-and-found/{id}/status` | Updates a report status | -                |
| PATCH | `/api/lost-and-found/{id}/match` | Links a report to a recovered item | -                |

### Main DTOs

- `CreateBaggageClaimRequest`
- `SearchBaggageClaimRequest`
- `BaggageClaimResponse`
- `LostAndFoundRequest`
- `LostAndFoundResponse`
- `UpdateLostAndFoundStatusRequest`
- `MatchLostAndFoundRequest`
- `ItemResponse`

### Data Model

```mermaid
erDiagram
    BAGGAGE_CLAIM ||--o{ ITEM : "registers"
    BAGGAGE_CLAIM ||--o{ LOST_AND_FOUND : "can originate"
    ITEM |o--o| LOST_AND_FOUND : "can match"

    BAGGAGE_CLAIM {
        long id PK
        boolean receiptIssued
        long passengerId "VFK passenger-service"
        long bookingId "VFK booking-service"
        long flightId "VFK flight-service"
    }

    ITEM {
        long id PK
        int tagNumber
        long baggageClaimId FK
    }

    LOST_AND_FOUND {
        long id PK
        string description
        string status
        long baggageClaimId FK
        long passengerId "VFK passenger-service"
        long itemId "FK item, optional"
    }
```

### Lost and Found Status Lifecycle

```text
REPORTED -> INVESTIGATING -> MATCHED -> RESOLVED / CLOSED
```

Passengers can create reports for missing baggage items. Airport administrators can update report status. Baggage handlers can link a lost-and-found report to a recovered item.

---

## 2.9 Web Application

The `web-app` is a server-side rendered Spring Boot application using Thymeleaf. It provides browser-based interfaces for the implemented user stories.

**Port:** `8090`

The web application does not communicate directly with each microservice. Instead, it sends authenticated requests to the API Gateway using Feign clients.

Authentication is handled with an HttpOnly cookie named `AUTH_TOKEN`. After login, the JWT is stored in this cookie. When the web application calls backend services through Feign, the JWT is forwarded as an `Authorization: Bearer <token>` header.

The web application supports:

- staff login through username/password;
- passenger login through GitHub OAuth2;
- flight search and flight management views;
- booking and journey views;
- baggage claim and item views;
- lost-and-found report creation, listing, detail, status update and item matching.

---

# 3. Security Architecture

## 3.1 Authentication

The system uses JWT authentication.

Staff users authenticate through:

```text
POST /api/auth/login
```

Passengers authenticate through GitHub OAuth2 in the web application. After a successful OAuth2 login, the web application contacts the `auth-service`. If the passenger logs in for the first time, a passenger profile is created and linked to the application user. A final JWT is then issued and stored in an HttpOnly cookie.

## 3.2 JWT Claims

JWT tokens include:

- username;
- role;
- passengerId, for passenger users;
- airlineId, for airline representatives.

These claims are used by services to identify the current user and enforce access rules.

## 3.3 API Gateway Security

The API Gateway validates the `X-Api-Key` header for backend API requests. Protected endpoints also require a valid JWT token.

Public authentication endpoints are exposed under:

```text
/api/auth/**
```

All other backend APIs are protected according to their service-level rules.

## 3.4 RBAC

The system applies role-based access control using the following roles:

| Role | Purpose |
|---|---|
| `AIRPORT_ADMIN` | Administrative operations across all services |
| `CHECKIN_AGENT` | Check-in and baggage claim operations |
| `AIRLINE_REP` | Airline and flight management, scoped to own airline |
| `PASSENGER` | Passenger self-service operations, scoped to own data |
| `BAGGAGE_HANDLER` | Baggage item viewing and lost-and-found item matching |

### Per-Endpoint Authorization Rules

**Auth Service** - public endpoints, no role required

| Method | Path | Allowed Roles |
|---|---|---------------|
| POST | `/api/auth/login` | - (public)    |
| POST | `/api/auth/login/oauth2` | - (public)    |
| PATCH | `/api/auth/users/{id}` | - (public)    |

**Airline Service**

| Method | Path | Allowed Roles |
|---|---|---|
| GET | `/api/airlines/{id}` | PASSENGER, AIRLINE_REP, CHECKIN_AGENT, AIRPORT_ADMIN |
| GET | `/api/airlines/{id}/aircraft-types/{typeId}` | PASSENGER, AIRLINE_REP, CHECKIN_AGENT, AIRPORT_ADMIN |

**Flight Service**

| Method | Path | Allowed Roles                                        |
|---|---|------------------------------------------------------|
| GET | `/api/flights` | PASSENGER, AIRLINE_REP, CHECKIN_AGENT, AIRPORT_ADMIN |
| POST | `/api/flights` | AIRPORT_ADMIN, AIRLINE_REP (own airline only - MBAC) |
| GET | `/api/flights/{id}` | PASSENGER, AIRLINE_REP, CHECKIN_AGENT, AIRPORT_ADMIN |
| PATCH | `/api/flights/{id}` | AIRPORT_ADMIN                                        |

**Passenger Service**

| Method | Path | Allowed Roles |
|---|---|---|
| GET | `/api/passengers` | CHECKIN_AGENT, AIRPORT_ADMIN |
| POST | `/api/passengers` | PASSENGER |
| GET | `/api/passengers/{id}` | PASSENGER, CHECKIN_AGENT, AIRPORT_ADMIN |
| POST | `/api/passengers/{id}/travel-documents` | PASSENGER |

**Booking Service**

| Method | Path | Allowed Roles                                                |
|---|---|--------------------------------------------------------------|
| GET | `/api/bookings` | PASSENGER, CHECKIN_AGENT, AIRPORT_ADMIN                      |
| POST | `/api/bookings` | PASSENGER, AIRPORT_ADMIN                                     |
| GET | `/api/bookings/{id}` | CHECKIN_AGENT, AIRPORT_ADMIN, PASSENGER (own booking - MBAC) |
| POST | `/api/bookings/{id}/tickets` | AIRPORT_ADMIN, PASSENGER (booking creator - MBAC)            |
| PATCH | `/api/bookings/{id}/tickets/{ticketId}` | CHECKIN_AGENT, AIRPORT_ADMIN                                 |
| DELETE | `/api/bookings/{id}` | AIRPORT_ADMIN, PASSENGER (booking creator - MBAC)            |

**Journey Service**

| Method | Path | Allowed Roles                                                |
|---|---|--------------------------------------------------------------|
| GET | `/api/journeys` | PASSENGER, CHECKIN_AGENT, AIRPORT_ADMIN                      |
| GET | `/api/journeys?current=true` | PASSENGER                                                    |
| GET | `/api/journeys/{id}` | AIRPORT_ADMIN, CHECKIN_AGENT, PASSENGER (own journey - MBAC) |
| PATCH | `/api/journeys` | AIRPORT_ADMIN                                                |
| PATCH | `/api/journeys/{id}` | AIRPORT_ADMIN, PASSENGER (own journey - MBAC)                |

**Baggage Service**

| Method | Path | Allowed Roles |
|---|---|---|
| GET | `/api/baggage-claims` | PASSENGER, CHECKIN_AGENT, AIRPORT_ADMIN |
| POST | `/api/baggage-claims` | CHECKIN_AGENT, AIRPORT_ADMIN |
| GET | `/api/baggage-claims/{id}` | PASSENGER, CHECKIN_AGENT, AIRPORT_ADMIN |
| GET | `/api/items` | BAGGAGE_HANDLER, AIRPORT_ADMIN |
| GET | `/api/items/{id}` | BAGGAGE_HANDLER, AIRPORT_ADMIN |
| GET | `/api/lost-and-found` | PASSENGER, AIRPORT_ADMIN, BAGGAGE_HANDLER |
| POST | `/api/lost-and-found` | PASSENGER, AIRPORT_ADMIN |
| GET | `/api/lost-and-found/{id}` | PASSENGER, AIRPORT_ADMIN, BAGGAGE_HANDLER |
| PATCH | `/api/lost-and-found/{id}/status` | AIRPORT_ADMIN |
| PATCH | `/api/lost-and-found/{id}/match` | BAGGAGE_HANDLER |

## 3.5 MBAC

The system applies membership-based access control to restrict access to resources that belong to a specific user. These rules are enforced at the service level using Spring Security expressions.

| Rule | Affected Endpoints | Implementation |
|---|---|---|
| Passengers see only their own bookings in lists | GET `/api/bookings` | Scoped by `passengerId` from JWT |
| Passengers can only access bookings they are associated with (as creator or ticket holder) | GET `/api/bookings/{id}` | `@bookingService.hasAccessToBooking(#id)` |
| Passengers can only add tickets or cancel bookings they created | POST `/api/bookings/{id}/tickets`, DELETE `/api/bookings/{id}` | `@bookingService.isBookingCreator(#id)` |
| Passengers see only their own journeys in lists | GET `/api/journeys` | Scoped by `passengerId` from JWT |
| Passengers can only access or update their own journeys | GET `/api/journeys/{id}`, PATCH `/api/journeys/{id}` | `@journeyService.isJourneyOwner(#id)` |
| Passengers see only their own baggage claims | GET `/api/baggage-claims`, GET `/api/baggage-claims/{id}` | Scoped by `passengerId` from JWT |
| Passengers see only their own lost-and-found reports | GET `/api/lost-and-found`, GET `/api/lost-and-found/{id}` | Scoped by `passengerId` from JWT |
| Passengers can only report missing baggage for their own claims | POST `/api/lost-and-found` | Validated in service layer |
| Airline representatives can only create flights for their own airline | POST `/api/flights` | `@flightService.isFromAirline(#flight.airlineId)` |

---

# 4. Database-per-Service and Virtual Foreign Keys

Each microservice owns its own database and data model. Direct database foreign keys are only used inside the same service.

Relationships between different microservices are represented using virtual foreign keys. For example:

| Field | Target Service |
|---|---|
| `flightId` in booking-service | flight-service |
| `passengerId` in booking-service | passenger-service |
| `airlineId` in flight-service | airline-service |
| `aircraftTypeId` in flight-service | airline-service |
| `bookingId` in baggage-service | booking-service |
| `flightId` in baggage-service | flight-service |
| `passengerId` in baggage-service | passenger-service |

These references are validated through REST calls using Feign clients.

---

# 5. Final Global Data Model

```mermaid
erDiagram
    PASSENGER ||--o{ TRAVEL_DOCUMENT : "holds"
    PASSENGER ||--o{ BOOKING : "creates"
    PASSENGER ||--o{ TICKET : "assigned to"
    PASSENGER ||--o{ JOURNEY : "has"
    PASSENGER ||--o{ BAGGAGE_CLAIM : "owns"
    PASSENGER ||--o{ LOST_AND_FOUND : "reports"

    BOOKING ||--o{ TICKET : "contains"
    BOOKING ||--|| JOURNEY : "creates"

    FLIGHT ||--o{ BOOKING : "has"
    FLIGHT ||--o{ JOURNEY : "has"
    FLIGHT ||--o{ BAGGAGE_CLAIM : "associated with"

    BAGGAGE_CLAIM ||--o{ ITEM : "registers"
    BAGGAGE_CLAIM ||--o{ LOST_AND_FOUND : "can originate"

    ITEM |o--o| LOST_AND_FOUND : "matches"

    AIRLINE ||--o{ AIRCRAFT_TYPE : "has"
    AIRLINE ||--o{ FLIGHT : "operates"
    AIRCRAFT_TYPE ||--o{ FLIGHT : "used by"

    APP_USER {
        long id PK
        string username
        string password
        string role
        string oauthId
        long passengerId "optional"
        long airlineId "optional"
    }

    PASSENGER {
        long id PK
        string email
        string name
    }

    TRAVEL_DOCUMENT {
        long id PK
        string type
        string issueCountry
        string documentNumber
        long passengerId FK
    }

    AIRLINE {
        long id PK
        string name
        string iataCode
    }

    AIRCRAFT_TYPE {
        long id PK
        string model
        long airlineId FK
    }

    FLIGHT {
        long id PK
        string flightNumber
        string route
        string origin
        string destination
        string status
        datetime dateOfOperation
        long airlineId "VFK"
        long aircraftTypeId "VFK"
        datetime scheduleDeparture
        datetime scheduleArrival
        int operationDays
    }

    BOOKING {
        long id PK
        string status
        string bookingReference
        long passengerId "VFK"
        long flightId "VFK"
    }

    TICKET {
        long id PK
        string seat
        string travelClass
        double price
        long passengerId "VFK"
        long bookingId FK
    }

    JOURNEY {
        long id PK
        string state
        long bookingId FK
        long flightId "VFK"
        long passengerId "VFK"
        long baggageClaimId "VFK"
    }

    BAGGAGE_CLAIM {
        long id PK
        boolean receiptIssued
        long passengerId "VFK"
        long bookingId "VFK"
        long flightId "VFK"
    }

    ITEM {
        long id PK
        int tagNumber
        long baggageClaimId FK
    }

    LOST_AND_FOUND {
        long id PK
        string description
        string status
        long baggageClaimId FK
        long passengerId "VFK"
        long itemId "FK optional"
    }
```

---

# 6. Additional User Stories

## User Story 13: Passenger Lost Baggage Reporting

Passengers can report a missing baggage item associated with one of their baggage claims. The system validates that the baggage claim belongs to the authenticated passenger before allowing the report to be created.

This user story is implemented through:

```text
POST /api/lost-and-found
GET /api/baggage-claims
```

## User Story 14: Lost & Found Recovery Management

Baggage handlers and airport administrators manage the recovery lifecycle of lost-and-found reports.

- Baggage handlers can link a report to a recovered item.
- Airport administrators can update the report status.
- Passengers are scoped to their own reports.

This user story is implemented through:

```text
PATCH /api/lost-and-found/{id}/match
PATCH /api/lost-and-found/{id}/status
GET /api/lost-and-found
GET /api/items
```

---

# 7. Design Choices and Justifications

## 7.1 Microservice Partitioning

The system was divided into microservices according to business capabilities:

- authentication;
- airline management;
- flight operations;
- passenger management;
- booking and journeys;
- baggage and lost-and-found.

This keeps each service focused on its own domain and allows independent development and testing.

## 7.2 Database-per-Service

Each microservice owns its data. Cross-service references are represented as virtual foreign keys and validated using REST calls. This avoids shared databases and preserves service independence.

## 7.3 API Gateway

The API Gateway centralizes access to backend APIs. This avoids exposing each microservice directly to the web application and makes security checks easier to apply consistently.

## 7.4 JWT and OAuth2

JWT tokens allow stateless authentication across services. OAuth2 was used for passengers to provide a realistic login flow, while staff users authenticate with username and password.

## 7.5 Journey Management

Journeys are linked to bookings and are updated as the passenger progresses through airport operations. They are not created through a standalone public POST endpoint because they depend on booking/check-in flows.

## 7.6 Lost and Found

Lost-and-found reports start without a matched item. When a recovered item is identified, a baggage handler links it to the report and the status changes to `MATCHED`. This supports a realistic recovery lifecycle and separates passenger reporting from staff recovery management.

---

# 8. Changes from Part 1

Compared to the initial architecture, the final implementation was adapted to the mandatory and additional user stories.

Main changes:

- Added `auth-service` for staff login, OAuth2 passenger login and JWT generation.
- Added `api-gateway` as the single backend entry point.
- Added `web-app` as a server-side rendered frontend.
- Simplified `flight-service`: stops, amenities and independent schedule endpoints were not exposed in the final API.
- Simplified `baggage-service`: terminal, handling zone and transit endpoints were not exposed in the final API.
- Added `items` endpoints in `baggage-service`.
- Added `lost-and-found` endpoints in `baggage-service`.
- Added matching between lost-and-found reports and recovered items.
- Added RBAC and MBAC rules across services.
- Added API Gateway security through `X-Api-Key` and JWT propagation.


---

**Team Members:**
- André Coelho - 73451
- Inês Marques - 73099
