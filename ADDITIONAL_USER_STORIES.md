# Additional User Stories

This document defines two additional complex user stories for the Airport Management System, focused on the **Baggage Lost & Found** lifecycle.

## User Story 13: Passenger Lost Baggage Reporting
**Role:** Passenger  
**Description:** As a Passenger, I want to report a missing baggage item associated with one of my flights so that the airport can initiate a search.
- Requires cross-service validation: The system must verify that the passenger actually had a valid `BaggageClaim` and was on the specified flight before allowing the report.

---
\
## User Story 14: Lost & Found Recovery Management
**Roles:** Baggage Handler, Airport Administrator  
**Description:** As a Baggage Handler, I want to link a lost-and-found report to a recovered item so that the passenger is notified their missing baggage has been found. As an Airport Administrator, I want to view all lost-and-found reports and update their status throughout the recovery lifecycle.

**Status lifecycle:** `REPORTED` → `INVESTIGATING` → `MATCHED` → `RESOLVED` / `CLOSED`

**Complexity justification:** Involves two distinct roles with different responsibilities over the same resource, cross-service item validation (baggage-service ItemRepository), RBAC enforcement at endpoint level (`BAGGAGE_HANDLER` for matching, `AIRPORT_ADMIN` for status management), and MBAC scoping (passengers only see their own reports).
