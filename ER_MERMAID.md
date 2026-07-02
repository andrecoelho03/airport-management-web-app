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