# Homexa — Database Entity & Relationship Documentation

## 1. Persistence Design Overview

Homexa models **13 JPA entity classes** inheriting identity (`id`) and audit timestamps (`createdAt`, `updatedAt`) from `BaseEntity` (`@MappedSuperclass`). All monetary figures use `java.math.BigDecimal` with explicit precision and scale (`precision = 12..14, scale = 2`) to eliminate floating-point rounding drift in Indian Rupee (`₹`) calculations.

## 2. Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| CUSTOMER_PROFILES : "1:1"
    USERS ||--o| PROVIDER_PROFILES : "1:1"
    USERS ||--o{ NOTIFICATIONS : "receives"

    SERVICE_CATEGORIES ||--o{ SERVICES : "categorizes"
    PROVIDER_PROFILES ||--o{ SERVICES : "publishes"

    CUSTOMER_PROFILES ||--o{ BOOKINGS : "places"
    PROVIDER_PROFILES ||--o{ BOOKINGS : "fulfills"
    SERVICES ||--o{ BOOKINGS : "booked_for"
    BOOKINGS ||--o| REVIEWS : "rated_by"

    CUSTOMER_PROFILES ||--o{ QUOTATION_REQUESTS : "submits"
    QUOTATION_REQUESTS ||--o{ QUOTATIONS : "receives"
    PROVIDER_PROFILES ||--o{ QUOTATIONS : "bids"

    QUOTATIONS ||--o| CONSTRUCTION_PROJECTS : "awards"
    CUSTOMER_PROFILES ||--o{ CONSTRUCTION_PROJECTS : "owns"
    PROVIDER_PROFILES ||--o{ CONSTRUCTION_PROJECTS : "executes"
    CONSTRUCTION_PROJECTS ||--o{ PROJECT_MILESTONES : "tracks_8_stages"
    CONSTRUCTION_PROJECTS ||--o{ PROJECT_EXPENSES : "records"
```

## 3. Entity Catalog

| Entity Class | Table Name | Key Relationships & Validations |
| :--- | :--- | :--- |
| `User` | `users` | Unique `email`, BCrypt `passwordHash`, `Role` enum (`CUSTOMER`, `PROVIDER`, `ADMIN`), `active` flag, 1:1 with `CustomerProfile` / `ProviderProfile`, 1:N `Notification` |
| `CustomerProfile` | `customer_profiles` | Extends `ProfileEntity` (1:1 `User`), stores `address`, `city`, `pincode`, `preferredContactTime`; 1:N `Booking`, `QuotationRequest`, `ConstructionProject` |
| `ProviderProfile` | `provider_profiles` | Extends `ProfileEntity` (1:1 `User`), stores `businessName`, `specialization`, `experienceYears`, `location`, `basePrice` (`BigDecimal`), `AvailabilityStatus`, `approved`, `offersConstruction`, `averageRating`, `reviewCount` |
| `ServiceCategory` | `service_categories` | Unique `name` and `slug`, `iconName`, `constructionCategory`, `active`; 1:N `Service` |
| `Service` | `services` | Many-to-One `ProviderProfile` & `ServiceCategory`, `price` (`BigDecimal`), `priceUnit`, `estimatedDurationHours` |
| `Booking` | `bookings` | Unique `bookingReference`, Many-to-One `CustomerProfile`, `ProviderProfile`, `Service`; `BookingStatus` enum, `quotedPrice` (`BigDecimal`), 1:1 `Review` |
| `QuotationRequest` | `quotation_requests` | Unique `requestReference`, Many-to-One `CustomerProfile`, `ConstructionType`, `areaSqFt`, `estimatedBudget` (`BigDecimal`), `expectedCompletionDate`, 1:N `Quotation` |
| `Quotation` | `quotations` | Many-to-One `QuotationRequest` & `ProviderProfile`, `quotedAmount` (`BigDecimal`), `estimatedDurationDays`, `QuotationStatus` |
| `ConstructionProject` | `construction_projects` | Unique `projectCode`, 1:1 `acceptedQuotation`, Many-to-One `CustomerProfile` & `ProviderProfile`, `estimatedCost` (`BigDecimal`), `ProjectStatus`, 1:N `ProjectMilestone` & `ProjectExpense` |
| `ProjectMilestone` | `project_milestones` | Many-to-One `ConstructionProject`, `sequenceOrder` (1..8), `title`, `MilestoneStatus`, `targetDate`, `completedDate` |
| `ProjectExpense` | `project_expenses` | Many-to-One `ConstructionProject`, `title`, `category`, `amount` (`BigDecimal`), `expenseDate` |
| `Review` | `reviews` | 1:1 `Booking` (unique FK), Many-to-One `CustomerProfile` & `ProviderProfile`, `rating` (1..5), `comment` |
| `Notification` | `notifications` | Many-to-One `User` (`recipient`), `title`, `message`, `NotificationType`, `readFlag` |

## 4. Database Profiles

- **`demo` (`application-demo.properties`)**: H2 file-based database at `./data/homexa-demo` using `Hibernate ddl-auto=update`. `DemoDataInitializer` seeds 12 categories, 22 providers, 4 customers, sample bookings, quotations, reviews, projects, milestones, and expenses when the database is empty.
- **`cloud` (`application-cloud.properties`)**: Connects to Neon PostgreSQL via `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` with `sslmode=require`, HikariCP pool limits, and `ddl-auto=update` (never wipes existing records).
