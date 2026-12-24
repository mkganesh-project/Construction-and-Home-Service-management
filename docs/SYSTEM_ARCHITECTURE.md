# Homexa — System Architecture & Workflow Documentation

## 1. Layered Architecture

Homexa follows a clean MVC / Layered Spring Boot architecture:

1. **Presentation Layer (`com.homexa.ui.*`)**:
   - Pure Java Vaadin Flow 25 views, reusable `AppLayout` (`MainLayout`), `BookingDialog`, `ProjectDetailsPanel`, and `UiFactory`.
   - Zero custom HTML, CSS, or JavaScript source files; styling uses Vaadin's built-in `Lumo` stylesheet and Java `getStyle().set(...)` APIs with `ThemePalette` tokens.
   - Route security enforced via `@AnonymousAllowed` and `@RolesAllowed` (`CUSTOMER`, `PROVIDER`, `ADMIN`).
2. **Security Layer (`com.homexa.security`)**:
   - `SecurityConfiguration` configures Spring Security 7 with `VaadinSecurityConfigurer.vaadin()`, `BCryptPasswordEncoder`, and `HomexaUserDetailsService`.
   - `SecurityService` wraps Vaadin's `AuthenticationContext` to resolve the authenticated `User` and enforce ownership checks.
3. **Business Service Layer (`com.homexa.service`)**:
   - Transactional singleton Spring services (`BookingService`, `ConstructionService`, `CatalogService`, `UserService`, `AdminService`, `NotificationService`) encapsulate all state transition rules, conflict checks, and financial calculations.
4. **Persistence Layer (`com.homexa.repository`)**:
   - Spring Data JPA repositories with explicit `JOIN FETCH` queries prevent N+1 queries and lazy-loading issues (`spring.jpa.open-in-view=false`).
   - `AdminService` additionally uses `JdbcTemplate` for aggregated SQL analytics across categories.

## 2. Core Workflows

### Service Booking Workflow
```
PENDING ──(Provider Accepts)──▶ CONFIRMED ──(Provider Starts)──▶ IN_PROGRESS ──(Provider Completes)──▶ COMPLETED ──▶ Review Allowed
   │                                │
   ├──(Provider Rejects)──▶ REJECTED│
   └──(Customer Cancels)───────────┴──▶ CANCELLED
```
- **Conflict Prevention**: `BookingService.createBooking` blocks overlapping active bookings (`PENDING`, `CONFIRMED`, `IN_PROGRESS`) for the same provider, date, and time slot.
- **State Validation**: `BookingStatus.canTransitionTo(...)` validates every transition and throws `InvalidStateTransitionException` on invalid jumps.

### Construction Management Workflow
1. Customer submits a `QuotationRequest` with title, `ConstructionType`, area (`sq.ft`), location, estimated budget (`₹`), and target completion date.
2. Approved contractors submit `Quotation` bids with quoted cost (`₹`) and completion duration (days).
3. Accepting a quotation marks the request `AWARDED`, rejects sibling bids, creates a `ConstructionProject`, and automatically initializes **8 standardized milestones**:
   1. Site inspection
   2. Planning and design
   3. Foundation
   4. Structural construction
   5. Electrical and plumbing
   6. Interior and finishing
   7. Final inspection
   8. Project completion
4. `ConstructionService.calculateProjectSummary` computes:
   - **Overall Completion %** from completed and in-progress milestone weights.
   - **Total Recorded Expenditure** via repository `SUM` query on `ProjectExpense`.
   - **Remaining Budget** = `estimatedCost - totalExpenditure`.
