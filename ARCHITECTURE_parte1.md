# Airport Management System - Architecture

**Team Members:**
- André Coelho - 73451
- Inês Marques - 73099

# General Description of the System Architecture

The system follows an architecture with several independent microservices using the database per service pattern. In each service, we opted to follow a simple CRUD implementation with some tweaks and changes. 
The domain is partitioned in the following independent services: `Passenger`, `Booking`, `Airline`, `Baggage`, `Terminal`, `Transit`, `Journey`, `Lost And Found`, `Flight` and `Amenity`.
To preserve isolation and scalability, these services are separated between fewer microservices, interconnected through Virtual Foreign Keys.

# 1. Passenger Microservice

## 1.1 Data Model
```mermaid
erDiagram
    PASSENGER ||--o{ TRAVEL_DOCUMENT : "holds"

    PASSENGER {
        int id PK
        string email "UNIQUE"
    }

    TRAVEL_DOCUMENT {
        int id PK
        string type
        string issueCountry
        string documentNumber
        int passenger_id FK
    }
```

## 1.2 REST API Specification

**Passenger Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/passengers` | Register a new passenger | — |
| POST | `/passengers/{id}/travel-documents` | Register a new travel document | — |
| GET | `/passengers/{id}` | Finds a passenger by Id | — |
| GET | `/passengers/{id}/flights/{flightId}` | Finds a specific flight of a passenger | — |
| GET | `/passengers/{id}/travel-documents/{travelDocumentId}` | Finds a specific travel document | — |
| GET | `/passengers/{id}/baggage-claims/{baggageClaimId}` | Finds a specific baggage claim | — |
| GET | `/passengers/{id}/tickets/{ticketId}` | Finds a specific ticket | — |
| GET | `/passengers/{id}/journeys/{journeyId}` | Finds a specific journey | — |
| GET | `/passengers` | Finds all passengers | `?email` |
| GET | `/passengers/{id}/flights` | Finds all flights of a passenger | `?flightNumber`, `?route`, `?origin`, `?destination`, `?status`, `?dateOfOperation`, `?airlineId`, `?aircraftTypeId` |
| GET | `/passengers/{id}/travel-documents` | Finds all travel documents of a passenger | `?type`, `?issueCountry`, `?documentNumber` |
| GET | `/passengers/{id}/baggage-claims` | Finds all baggage claims of a passenger | `?flightId`, `?bookingId`, `?receiptIssued` |
| GET | `/passengers/{id}/tickets` | Finds all tickets of a passenger | `?travelClass`, `?seat`, `?price`, `?bookingId` |
| GET | `/passengers/{id}/journeys` | Finds all journeys of a passenger | `?state`, `?bookingId`, `?flightId`, `?baggageClaimId` |
| PUT | `/passengers/{id}` | Fully updates a passenger | — |
| PUT | `/passengers/{id}/travel-documents/{travelDocumentId}` | Fully updates a travel document | — |
| PATCH | `/passengers/{id}` | Partially updates a passenger | — |
| PATCH | `/passengers/{id}/travel-documents/{travelDocumentId}` | Partially updates a travel document | — |
| DELETE | `/passengers/{id}` | Deletes a passenger | — |
| DELETE | `/passengers/{id}/travel-documents/{travelDocumentId}` | Deletes a travel document | — |

Request Body Fields: `email`

Travel Document Body Fields: `type`, `issueCountry`, `documentNumber`

# 2. Booking & Journey Microservice

## 2.1 Data Model
```mermaid
erDiagram
    BOOKING ||--|{ TICKET : "contains"
    JOURNEY ||--|| BOOKING : "aggregates"

    BOOKING {
        int id PK
        string status
        string bookingReference "UNIQUE"
        int passenger_id "VFK (Passenger Micro-Service)"
        int flight_id "VFK (Flight Micro-Service)"
    }

    TICKET {
        int id PK
        string seat
        string travelClass
        double price
        int booking_id FK
        int passenger_id "VFK (Passenger Micro-Service)"
    }

    JOURNEY {
        int id PK
        string state
        int booking_id FK
        int baggage_claim_id "VFK (Baggage Micro-Service)"
        int flight_id "VFK (Flight Micro-Service)"
        int passenger_id "VFK (Passenger Micro-Service)"
    }
```

## 2.2 REST API Specification

**Booking Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/bookings` | Register a new booking | — |
| POST | `/bookings/{id}/tickets` | Register a new ticket on a booking | — |
| GET | `/bookings/{id}` | Finds a booking by Id | — |
| GET | `/bookings/{id}/tickets/{ticketId}` | Finds a specific ticket | — |
| GET | `/bookings` | Finds all bookings | `?passengerId`, `?flightId`, `?status`, `?bookingReference` |
| GET | `/bookings/{id}/tickets` | Finds all tickets of a booking | `?passengerId`, `?travelClass`, `?seat`, `?price` |
| PUT | `/bookings/{id}` | Fully updates a booking | — |
| PUT | `/bookings/{id}/tickets/{ticketId}` | Fully updates a ticket | — |
| PATCH | `/bookings/{id}` | Partially updates a booking | — |
| PATCH | `/bookings/{id}/tickets/{ticketId}` | Partially updates a ticket | — |
| DELETE | `/bookings/{id}` | Deletes a booking | — |
| DELETE | `/bookings/{id}/tickets/{ticketId}` | Deletes a ticket | — |

Request Body Fields: `status`, `bookingReference`, `passengerId`, `flightId`

Ticket Body Fields: `seat`, `travelClass`, `price`, `passengerId`

**Journey Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| GET | `/journeys/{id}` | Finds a journey by Id | — |
| GET | `/journeys` | Finds all journeys | `?state`, `?passengerId`, `?bookingId`, `?flightId`, `?baggageClaimId` |
| PATCH | `/journeys/{id}` | Partially updates a journey | — |
| DELETE | `/journeys/{id}` | Deletes a journey | — |

PATCH Body Fields: `state`, `baggageClaimId`, `flightId`, `passengerId`

# 3. Flight Operations Microservice

## 3.1 Data Model
```mermaid
erDiagram
    FLIGHT ||--|| SCHEDULE : "governed by"
    FLIGHT ||--o{ STOP : "has"
    FLIGHT ||--|{ FLIGHT_AMENITY : "offers"
    AMENITY ||--|{ FLIGHT_AMENITY : "offered"

    FLIGHT {
        int id PK
        string flightNumber
        string route
        string origin
        string destination
        string status
        datetime dateOfOperation
        int airline_id "VFK (Airline Micro-Service)"
        int schedule_id FK
        int aircraft_type_id "VFK (Airline Micro-Service)"
    }

    SCHEDULE {
        int id PK
        datetime departure
        datetime arrival
        int operationDays
    }

    STOP {
        int id PK
        int sequenceOrder
        string location
        int flight_id FK
    }

    AMENITY {
        int id PK
        string name
    }

    FLIGHT_AMENITY {
        int id PK
        int flight_id FK
        int amenity_id FK
    }
```

## 3.2 REST API Specification

**Flight Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/flights` | Register a new flight | — |
| POST | `/flights/{id}/stops` | Register a new stop on a flight | — |
| POST | `/flights/{id}/amenities` | Add an amenity to a flight | — |
| POST | `/flights/{id}/schedule` | Register a schedule for a flight | — |
| GET | `/flights/{id}` | Finds a flight by Id | — |
| GET | `/flights/{id}/stops/{stopId}` | Finds a specific stop | — |
| GET | `/flights/{id}/amenities/{amenityId}` | Finds a specific amenity on a flight | — |
| GET | `/flights/{id}/schedule` | Finds the schedule of a flight | — |
| GET | `/flights` | Finds all flights | `?flightNumber`, `?route`, `?origin`, `?destination`, `?airlineId`, `?status`, `?dateOfOperation`, `?aircraftTypeId` |
| GET | `/flights/{id}/stops` | Finds all stops of a flight | `?sequenceOrder`, `?location` |
| GET | `/flights/{id}/amenities` | Finds all amenities of a flight | — |
| PUT | `/flights/{id}` | Fully updates a flight | — |
| PUT | `/flights/{id}/stops/{stopId}` | Fully updates a stop | — |
| PUT | `/flights/{id}/schedule` | Fully updates the schedule | — |
| PATCH | `/flights/{id}` | Partially updates a flight | — |
| PATCH | `/flights/{id}/stops/{stopId}` | Partially updates a stop | — |
| PATCH | `/flights/{id}/schedule` | Partially updates the schedule | — |
| DELETE | `/flights/{id}` | Deletes a flight | — |
| DELETE | `/flights/{id}/stops/{stopId}` | Deletes a stop | — |
| DELETE | `/flights/{id}/amenities/{amenityId}` | Removes an amenity from a flight | — |
| DELETE | `/flights/{id}/schedule` | Deletes the schedule | — |

Request Body Fields: `flightNumber`, `origin`, `destination`, `status`, `dateOfOperation`, `airlineId`, `aircraftTypeId`

Stop Body Fields: `sequenceOrder`, `location`

Amenity Body Fields: `amenityId`

Schedule Body Fields: `departure`, `arrival`, `operationDays`

**Amenity Service API (Global Catalogue):**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/amenities` | Register a new amenity | — |
| GET | `/amenities/{id}` | Finds an amenity by Id | — |
| GET | `/amenities` | Finds all amenities | `?name` |
| PUT | `/amenities/{id}` | Fully updates an amenity | — |
| PATCH | `/amenities/{id}` | Partially updates an amenity | — |
| DELETE | `/amenities/{id}` | Deletes an amenity | — |

Request Body Fields: `name`

# 4. Airline Management Microservice

## 4.1 Data Model
```mermaid
erDiagram
    AIRLINE ||--|{ AIRCRAFT_TYPE : "has"

    AIRLINE {
        int id PK
        string name
        string iataCode "UNIQUE"
    }

    AIRCRAFT_TYPE {
        int id PK
        string model
        int airline_id FK
    }
```

## 4.2 REST API Specification

**Airline Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/airlines` | Register a new airline | — |
| POST | `/airlines/{id}/aircraft-types` | Register a new aircraft type | — |
| GET | `/airlines/{id}` | Finds an airline by Id | — |
| GET | `/airlines/{id}/aircraft-types/{aircraftTypeId}` | Finds a specific aircraft type | — |
| GET | `/airlines` | Finds all airlines | `?name`, `?iataCode` |
| GET | `/airlines/{id}/aircraft-types` | Finds all aircraft types of an airline | `?model` |
| PUT | `/airlines/{id}` | Fully updates an airline | — |
| PUT | `/airlines/{id}/aircraft-types/{aircraftTypeId}` | Fully updates an aircraft type | — |
| PATCH | `/airlines/{id}` | Partially updates an airline | — |
| PATCH | `/airlines/{id}/aircraft-types/{aircraftTypeId}` | Partially updates an aircraft type | — |
| DELETE | `/airlines/{id}` | Deletes an airline | — |
| DELETE | `/airlines/{id}/aircraft-types/{aircraftTypeId}` | Deletes an aircraft type | — |

Request Body Fields: `name`, `iataCode`

Aircraft Type Body Fields: `model`

# 5. Baggage & Logistics Microservice

## 5.1 Data Model
```mermaid
erDiagram
    BAGGAGE_CLAIM ||--o{ ITEM : "registers"
    TERMINAL ||--|{ HANDLING_ZONE : "has"
    HANDLING_ZONE ||--o{ TRANSIT : "registers"
    ITEM ||--o{ TRANSIT : "appears at"
    ITEM |o--o| LOST_AND_FOUND : "matched to"
    BAGGAGE_CLAIM |o--o| LOST_AND_FOUND : "reports"

    BAGGAGE_CLAIM {
        int id PK
        boolean receiptIssued
        int passenger_id "VFK (Passenger Micro-Service)"
        int booking_id "VFK (Booking Micro-Service)"
        int flight_id "VFK (Flight Micro-Service)"
    }
    TERMINAL {
        int id PK
        string name
    }
    HANDLING_ZONE {
        int id PK
        string name
        string type
        int terminal_id FK
    }
    ITEM {
        int id PK
        int tag_number "UNIQUE"
        int claim_id FK
    }
    TRANSIT {
        int id PK
        datetime timestamp 
        int item_id FK
        int zone_id FK
    }
    LOST_AND_FOUND {
        int id PK
        string description
        string status
        int item_id FK "OPTIONAL"
        int claim_id FK
        int passenger_id "VFK (Passenger Micro-Service)"
    }
```

## 5.2 REST API Specification

**Baggage Claim Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/baggage-claims` | Register a new baggage claim | — |
| POST | `/baggage-claims/{id}/items` | Register an item on a baggage claim | — |
| GET | `/baggage-claims/{id}` | Finds a baggage claim by Id | — |
| GET | `/baggage-claims/{id}/items/{itemId}` | Finds a specific item | — |
| GET | `/baggage-claims` | Finds all baggage claims | `?passengerId`, `?bookingId`, `?flightId`, `?receiptIssued` |
| GET | `/baggage-claims/{id}/items` | Finds all items of a baggage claim | `?tagNumber`, `?claimId` |
| GET | `/baggage-claims/{id}/items/{itemId}/transits` | Finds all transits of an item | `?zoneId`, `?timestamp` |
| PUT | `/baggage-claims/{id}` | Fully updates a baggage claim | — |
| PUT | `/baggage-claims/{id}/items/{itemId}` | Fully updates an item | — |
| PATCH | `/baggage-claims/{id}` | Partially updates a baggage claim | — |
| PATCH | `/baggage-claims/{id}/items/{itemId}` | Partially updates an item | — |
| DELETE | `/baggage-claims/{id}` | Deletes a baggage claim | — |
| DELETE | `/baggage-claims/{id}/items/{itemId}` | Deletes an item | — |

Request Body Fields: `passengerId`, `bookingId`, `flightId`

Item Body Fields: `tagNumber`

**Terminal Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/terminals` | Register a new terminal | — |
| POST | `/terminals/{id}/handling-zones` | Register a handling zone on a terminal | — |
| GET | `/terminals/{id}` | Finds a terminal by Id | — |
| GET | `/terminals/{id}/handling-zones/{handlingZoneId}` | Finds a specific handling zone | — |
| GET | `/terminals/{id}/handling-zones` | Finds all handling zones of a terminal | `?name`, `?type` |
| GET | `/terminals/{id}/handling-zones/{handlingZoneId}/transits` | Finds all transits of a handling zone | `?timestamp`, `?itemId` |
| GET | `/terminals` | Finds all terminals | `?name` |
| PUT | `/terminals/{id}` | Fully updates a terminal | — |
| PUT | `/terminals/{id}/handling-zones/{handlingZoneId}` | Fully updates a handling zone | — |
| PATCH | `/terminals/{id}` | Partially updates a terminal | — |
| PATCH | `/terminals/{id}/handling-zones/{handlingZoneId}` | Partially updates a handling zone | — |
| DELETE | `/terminals/{id}` | Deletes a terminal | — |
| DELETE | `/terminals/{id}/handling-zones/{handlingZoneId}` | Deletes a handling zone | — |

Request Body Fields: `name`

Handling Zone Body Fields: `name`, `type`

**Transit Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/transits` | Register a new transit | — |
| GET | `/transits/{id}` | Finds a transit by Id | — |
| GET | `/transits` | Finds all transits | `?itemId`, `?handlingZoneId`, `?timestamp` |
| PATCH | `/transits/{id}` | Partially updates a transit | — |

Request Body Fields: `timestamp`, `itemId`, `handlingZoneId`

**Lost And Found Service API:**

| Method | Path | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| POST | `/lost-and-found` | Register a new lost-and-found report | — |
| GET | `/lost-and-found/{id}` | Finds a report by Id | — |
| GET | `/lost-and-found` | Finds all reports | `?description`, `?passengerId`, `?status`, `?itemId`, `?baggageClaimId` |
| PUT | `/lost-and-found/{id}` | Fully updates a report | — |
| PATCH | `/lost-and-found/{id}` | Partially updates a report | — |
| DELETE | `/lost-and-found/{id}` | Deletes a report | — |

Request Body Fields: `description`, `status`, `itemId`, `baggageClaimId`, `passengerId`

# Design Choices and Justifications

### 1. Bounded Contexts & Microservice Partitioning

While the domain consists of multiple resources, they were divided into 5 Microservices in a way to preserve the interconnectivity between them and not overload each of the microservices:
- **Passenger Microservice** Isolates passenger identity and travel documents.
- **Booking & Journey Microservice** Grouped by passenger Bookings, the respective tickets and their Journeys.
- **Flight Operations Microservice** Flights, schedules, their respective stops, amenities and flight amenities.
- **Airline Management Microservice** Airlines and their aircraft types.
- **Baggage & Logistics Microservice** Tracks the Baggage Claims, terminals and respective handling zones, transits and Lost and Found.

### 2. Database-per-Service & Virtual FKS

We used Virtual Foreign Keys to associate fields between different microservices (e.g., **Booking** has a VFK on **Passenger** and both on different services).

### 3. Journey Architecture Choice

In our Journey API, we omitted methods like POST and PUT since Journeys will be automatically created after a Booking is created. Throughout the time, PATCH methods shall be called to update fields such as state and Ids that were previously null.

### 4. Transit Architecture Choice

Transit purpose is to function like a log. Therefore, we don't include DELETE since we want to keep it for further checks (for example Lost and Found checks). We also removed PUT because PATCH is sufficient to edit a timestamp input mistake, if that's the case.

### 5. Amenity Architecture Choice

Amenities followed a different architecture compared to other domains. Instead, we separated global amenities to in-flight amenities. In our Amenities API we have the usual CRUD operations. However, under the Flight API, you can only create new amenities (POST), find them (GET) and delete (DELETE). This is because on the flights we only intend the simplest operations such as *adding* and *removing*. Checks such as GETs are additional for further information. No editing was included since that's not the purpose of the in-flight amenities. If further change on the amenities, it shall be done in the Amenities API through someone that has permission to do so.

### 6. Lost and Found Architecture Choice

Lost and Found is created when an item is reported missing, giving the details of it. It has a field named `item_id` which starts as null, only coming to be filled when the item is found and we can retrieve the id of it.

# E/R Diagram

# Airport Management System - Data Model

Must install *Markdown Preview Mermaid Support* extension to view inside IDE

## Global E/R Diagram - Mermaid

```mermaid
erDiagram
    PASSENGER ||--o{ TRAVEL_DOCUMENT : "holds"
    PASSENGER ||--o{ BOOKING : "manages"
    PASSENGER ||--o{ TICKET : "is assigned to"
    BOOKING ||--|{ TICKET : "contains"
    
    FLIGHT ||--o{ BOOKING : "has"

    PASSENGER ||--o{ BAGGAGE_CLAIM : "opens"
    BOOKING ||--o{ BAGGAGE_CLAIM : "referenced in"
    FLIGHT ||--o{ BAGGAGE_CLAIM : "referenced in"
    
    BAGGAGE_CLAIM ||--o{ ITEM : "registers"

    TERMINAL ||--|{ HANDLING_ZONE : "has"
    HANDLING_ZONE ||--o{ TRANSIT : "registers"
    ITEM ||--o{ TRANSIT : "appears at"
    
    ITEM |o--o| LOST_AND_FOUND : "matched to"
    BAGGAGE_CLAIM |o--o| LOST_AND_FOUND : "reports"

    PASSENGER ||--o{ LOST_AND_FOUND : "reports"

    AIRLINE ||--|{ FLIGHT : "has"
    FLIGHT ||--|| SCHEDULE : "governed by"
    FLIGHT ||--o{ STOP : "has"
    FLIGHT ||--|{ FLIGHT_AMENITY : "offers"
    AMENITY ||--|{ FLIGHT_AMENITY : "offered"
    AIRLINE ||--|{ AIRCRAFT_TYPE : "has"
    AIRCRAFT_TYPE ||--o{ FLIGHT : "used in"

    JOURNEY ||--|| BOOKING : "aggregates"
    JOURNEY ||--o| BAGGAGE_CLAIM : "aggregates"
    FLIGHT ||--o{ JOURNEY : "has"
    PASSENGER ||--o{ JOURNEY : "has"

    PASSENGER {
        int id PK
        string email "UNIQUE"
    }

    TRAVEL_DOCUMENT {
        int id PK
        string type
        string issueCountry
        string documentNumber
        int passenger_id FK
    }

    BOOKING {
        int id PK
        string status
        string bookingReference "UNIQUE"
        int passenger_id FK
        int flight_id FK

    }
    TICKET {
        int id PK
        string seat
        string travelClass
        double price
        int passenger_id FK
        int booking_id FK
    }

    FLIGHT {
        int id PK
        string flightNumber
        string route
        string origin
        string destination
        string status
        datetime dateOfOperation
        int airline_id FK
        int schedule_id FK
        int aircraft_type_id FK
    }

    BAGGAGE_CLAIM {
        int id PK
        boolean receiptIssued
        int passenger_id FK
        int booking_id FK
        int flight_id FK
    }

    TERMINAL {
        int id PK
        string name
    }

    HANDLING_ZONE {
        int id PK
        string name
        string type
        int terminal_id FK
    }

    ITEM {
        int id PK
        int tag_number "UNIQUE"
        int claim_id FK
    }

    TRANSIT {
        int id PK
        datetime timestamp 
        int item_id FK
        int zone_id FK
    }

    LOST_AND_FOUND {
        int id PK
        string description
        string status
        int item_id FK "OPTIONAL"
        int claim_id FK
        int passenger_id FK
    }

    AIRLINE {
        int id PK
        string name
        string iataCode "UNIQUE"
    }

    SCHEDULE {
        int id PK
        datetime departure
        datetime arrival
        int operationDays
    }

    STOP {
        int id PK
        int sequenceOrder
        string location
        int flight_id FK
    }

    AMENITY {
        int id PK
        string name
    }

    FLIGHT_AMENITY {
        int id PK
        int flight_id FK
        int amenity_id FK
    }

    AIRCRAFT_TYPE {
        int id PK
        string model
        int airline_id FK
    }

    JOURNEY {
        int id PK
        string state
        int booking_id FK
        int baggage_claim_id FK
        int flight_id FK
        int passenger_id FK
    }