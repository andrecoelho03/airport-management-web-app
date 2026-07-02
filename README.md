# Airport Management System

**Internet Applications Design and Implementation — 2026**

**Team:**
- André Coelho (73451) —> booking-service, auth-service, api-gateway, discovery-server, airline-service, testing (security of the respective services), API Gateway changes, Passenger and Admin bases dashboard
- Inês Marques (73099) —> web-app, flight-service, passenger-service, baggage-service, testing (security of the respective services), creativity component, documentation

---

## Pre-created Users

| Username | Password | Role |
|---|---|---|
| admin1 | admin123 | AIRPORT_ADMIN |
| admin2 | admin123 | AIRPORT_ADMIN |
| checkin1 | checkin123 | CHECKIN_AGENT |
| checkin2 | checkin123 | CHECKIN_AGENT |
| airline1 | airline123 | AIRLINE_REP |
| airline2 | airline123 | AIRLINE_REP |
| baggage1 | baggage123 | BAGGAGE_HANDLER |
| baggage2 | baggage123 | BAGGAGE_HANDLER |
| — | — | PASSENGER (OAuth2 via GitHub) |

> Staff users log in via username and password at `/login`. Passengers authenticate via GitHub OAuth2. Passenger accounts are created automatically on first login — they are not pre-seeded.

---

## How to Run

### 1. Start databases
```bash
docker-compose up -d
```

### 2. Start services (in order)
```bash
# Discovery Server
cd discovery-server && mvn spring-boot:run

# All microservices (separate terminals)
cd auth-service && mvn spring-boot:run
cd airline-service && mvn spring-boot:run
cd flight-service && mvn spring-boot:run
cd passenger-service && mvn spring-boot:run
cd booking-service && mvn spring-boot:run
cd baggage-service && mvn spring-boot:run

# API Gateway
cd api-gateway && mvn spring-boot:run

# Web Application
cd web-app && mvn spring-boot:run
```

Or use the provided script: `.\start-all.ps1`

### React Client — Development Mode

```bash
.\start-all.ps1
cd react-client
pnpm dev
```

| URL | Content |
|---|---|
| `http://localhost:5173` | React client (dev) |
| `http://localhost:8090` | SSR web application |

### React Client — Production Mode

```bash
mvn clean package -Pfrontend
.\start-all.ps1 -Prod
```

| URL | Content |
|---|---|
| `http://localhost:8090/app` | React client (production build) |
| `http://localhost:8090/web` | SSR web application (Part 2) |

### Service URLs

| Service | Port |
|---|---|
| Discovery Server (Eureka) | http://localhost:8761 |
| API Gateway | http://localhost:8080 |
| Web Application | http://localhost:8090 |
| Auth Service | http://localhost:8086 |
| Booking Service | http://localhost:8083 |

---

## How to Test

```bash
# Unit + integration tests for all modules
mvn test

# Coverage report
mvn verify
# Open: <module>/target/site/jacoco/index.html
```

API Gateway endpoints can be tested via the provided `api.http` file.

---

## Videos

- [API Gateway demo via api.http — microservices interaction (≤ 2 min)](https://www.youtube.com/watch?v=56hAvysoMqY)
- [Web Application demo — all user stories backoffice/frontoffice (≤ 4 min)](https://www.youtube.com/watch?v=aMo-EhnJHPw)
- [React Client demo — Part 3 (≤ 3 min)](https://www.youtube.com/watch?v=3jy4SxXdMYU)

---

## Self-Assessment — Part 3 (React Client)

| Topic | % |
|---|---|
| Component Design & Reusability | 85% |
| State Management (local state, context) | 85% |
| API Integration & Error Handling | 80% |
| React/TypeScript Best Practices | 85% |
| Passenger Authentication & Session Management | 90% |
| Staff Authentication & Session Management | 90% |
| Passenger User Experience | 80% |
| Airport Administrator User Experience | 80% |
| Creativity Component (complexity and usefulness) | 85% |
| Documentation (`REACT_CLIENT.md` completeness) | 90% |
| Production Build & Maven Integration | 85% |
| Demonstration Video | 90% |

---

## Self-Assessment — Part 2

| Topic | % |
|---|---|
| Architecture Consistency with Part 1 | 80% |
| Microservices Design Quality | 85% |
| API Design & RESTfulness | 85% |
| API Gateway & Service Discovery | 90% |
| Authentication Implementation | 85% |
| Authorization (RBAC & MBAC) | 80% |
| Web Application Quality | 80% |
| User Stories Coverage | 90% |
| Data Modeling & Persistence | 85% |
| Testing Quality | 75% | 
| Logging & Observability | 70% | 
| Code Quality & Organization | 80% |
| Complexity of Additional User Stories | 80% |
| DevOps & Setup | 85% |
| Demonstration videos | 95% |

---

## Conclusions

### Learning outcomes

During this project, we learned how to design and implement a distributed system using a microservices architecture. The project also helped consolidate concepts such as service discovery, API gateways, database per service, JWT authentication, authorization rules and server-side rendered web applications. In Part 3, we extended this knowledge to React and TypeScript, learning how to integrate a modern frontend with a secured API Gateway using token-based authentication.

### Challenges

The main challenges were related to secure communication between services while preserving the microservices architecture. It was necessary to ensure that requests passed through the API Gateway, that the required X-Api-Key header was validated, and that protected endpoints received valid JWT tokens.

Another challenge was handling different authentication flows. Staff users authenticate with username and password, while passengers authenticate through GitHub OAuth2. In Part 3, replicating both flows in the React client, including the OAuth2 callback and session management without persistent storage, required coordination between the frontend and the existing backend.

### Difficulties

One of the main difficulties was debugging communication problems between the web application, API Gateway and microservices. Some errors were caused by routing configuration, service discovery, missing headers or incorrect token propagation.

We also had some difficulties ensuring that the implementation stayed consistent with the architecture planned in Part 1, especially when changes were needed during development.

In Part 3, handling OAuth2 authentication across two different redirect ports (the React client runs on port 5173 in development and the SSR web application on port 8090) was also a challenge. Since GitHub OAuth2 requires a registered callback URL, this meant creating two separate OAuth2 applications on GitHub, one for each port.

We also had a CORS configuration issue: CORS was initially set up on each microservice individually, but once it was also added to the API Gateway, the two configurations conflicted and the CORS header was sent twice, which caused the browser to block the requests. The issue was resolved by keeping CORS configuration only at the API Gateway level.


### Time spent

The project was developed throughout the time, starting with the architecture definition and API specification, followed by the implementation of the microservices, the API Gateway, Service Discovery, authentication, the SSR web application, testing and documentation.

Overall, the estimated time spent was approximately **45–60 hours per team member** across all three parts.

### Positive aspects

A positive aspect of the project was that the final system follows a real microservices structure, with separate modules, independent services, service discovery and an API Gateway. The use of JWT authentication and OAuth2 also made the project more realistic and closer to a real-world application. The React client complemented this by providing a modern, role-aware interface that communicates directly with the API Gateway.

During development we also improved the setup by replacing hardcoded microservice ports with service discovery, making the system consistent with the intended architecture.

### Not positive aspects

A less positive aspect was the complexity of configuring and debugging the full system, since several services, databases and security mechanisms had to work together. Small configuration errors could cause problems that were sometimes difficult to identify.

Another limitation was that the amount of time required to implement the base structure of the project left little time for testing and for implementing more advanced features. 