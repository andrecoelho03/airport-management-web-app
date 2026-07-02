# React Client 

## React Component Diagram

![React Component Diagram](./component-diagram.png)

---

## Key Architectural Decisions

### State Management

Authentication state is held in a single React Context (`AuthContext`) and kept in `sessionStorage`, not `localStorage`. This mean that when the browser is closed it clears the session, while still surviving page refreshes within the same tab.

No external state library was introduced. Component-local `useState` / `useReducer` handles all per-card data loading, which keeps each card self-contained and independently refreshable without re-fetching the whole dashboard.

### Authentication

Two login paths coexist on the same `/login` page:

- **Staff** - username + password sent to `POST /api/auth/login`. The API Gateway exposes this endpoint without requiring an `X-Api-Key` header (made publicly accessible). On success the JWT is stored in the session and attached as `Authorization: Bearer <token>` to the subsequent request.
- **Passenger** - GitHub OAuth2. The user is redirected to the GitHub authorization URL; after authorization GitHub redirects to `/oauth2/callback`, which exchanges the code for a token via the backend and stores the resulting session exactly like the staff flow.

### Communication with the API Gateway

All API calls are centralised in service modules under `react-client/src/services/`. Each module reads the token from the session and attaches it as an `Authorization: Bearer` header. The base URL is controlled through the `VITE_API_GATEWAY_URL` environment variable so the same build can target different gateway addresses.

### Per-Card Refresh

Each dashboard card owns its own loading state via `useReducer`. A `needsRefresh` boolean flag triggers re-fetches: setting it to `true` fires the `useEffect`, which fetches new data and resets the flag. This pattern lets the user refresh individual cards without touching the others.

### Production Build & Maven Integration

The `react-client` is not a Maven module. Instead, the `web-app` module exposes a `frontend` Maven profile that uses `frontend-maven-plugin` to install Node/pnpm, run `pnpm install`, and run `pnpm build` inside `react-client/`. The compiled static assets are copied to `web-app/src/main/resources/static/app/` so Spring Boot serves them at `http://localhost:8090/app`.

---

## Creativity Component: Next Flight Countdown (`CountdownCard`)

**Target role:** Passenger

**What it does:**  
The `CountdownCard` shows a live, ticking countdown (hours : minutes : seconds) to the passenger's next scheduled departure. It queries the passenger's journeys, fetches the corresponding flight details, and picks the flight with the earliest `scheduleDeparture` whose status is `SCHEDULED`, `BOARDING`, or `DELAYED`. The countdown updates every second via `setInterval` and displays the flight number, route (origin -> destination), scheduled departure time, and current status badge. A Refresh button allows the passenger to re-fetch the data on demand.

**Why it is useful:**  
This card surfaces the passenger, how long until their flight leaves, and keeps updating in real time. It uses only the existing `/journeys` and `/flights/{id}` endpoints from Part 2, with no new backend changes.

**Complexity highlights:**
- Uses `useReducer` for state transitions (loading / none / ready / error) and big amount of `useState`.
- Fetches the flight for each journey in parallel with `Promise.all`.
- Manages a `setInterval` inside a `useEffect` which is cleaned afterwards.
- The interval is started only when data is in `ready` state and is cleared on unmount or state change.

---

## Extra Component: Baggage & Lost and Found (`BaggageCard`)

**Target role:** Passenger

**What it does:**  
The `BaggageCard` gathers all baggage-related information for the passenger in a single card. It displays each baggage claim with its associated items and flight, and cross-references the lost and found reports. This way, if any item from a claim has been reported as lost, it is highlighted with its current status. This gives the passenger a clear overview of their luggage and any potential issues.

**Why it is useful:**  
Instead of navigating separate sections for baggage and lost & found, the passenger sees everything in one place. If a bag or item is missing and has been reported, it appears directly alongside the claim it belongs to, making it immediately actionable.

**Complexity highlights:**
- Loads baggage claims and lost & found reports in parallel with `Promise.all`, then fetches each claim's items and flight in parallel.
- Cross-references baggage items against lost and found reports to highlight matches.
- Uses `useReducer` for loading state management, consistent with the rest of the dashboard.
