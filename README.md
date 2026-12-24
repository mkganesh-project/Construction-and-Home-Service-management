# Homexa — Home Services and Construction Management System

Homexa is a full-stack Java 21 web platform built with **Vaadin Flow 25**, **Spring Boot 4.0.10**, **Spring Security**, **Spring Data JPA / Hibernate**, **JDBC**, **H2**, and **Neon PostgreSQL**. It connects Indian homeowners with verified home service technicians and residential construction contractors, featuring end-to-end service booking workflows and an 8-stage construction project & expenditure management module.

---

## Technology Stack

- **Language:** Java 21 LTS (100% Java backend and frontend UI via Vaadin Flow Java APIs)
- **Frontend UI:** Vaadin Flow 25 (`Lumo` built-in stylesheet + Java `getStyle()` styling, Vaadin Icons, Java-generated SVG charts)
- **Backend Framework:** Spring Boot 4.0.10 (Embedded Apache Tomcat)
- **Security:** Spring Security 7 with BCrypt password hashing & role-based access (`CUSTOMER`, `PROVIDER`, `ADMIN`)
- **Persistence:** Hibernate ORM, Spring Data JPA, Spring JDBC (`JdbcTemplate`), Jakarta Bean Validation
- **Databases:**
  - `demo` profile: File-based H2 database (`./data/homexa-demo`) for offline college demonstrations
  - `cloud` profile: Neon PostgreSQL over SSL (`sslmode=require`)
- **Build & Testing:** Apache Maven & JUnit 5

---

## Project Structure

```
src/main/java/com/homexa
├── HomexaApplication.java
├── config/          # DemoDataInitializer (@Profile("demo"))
├── dto/             # RegistrationRequest, BookingRequestDto, QuotationRequestDto, summaries
├── entity/          # BaseEntity, ProfileEntity, User, CustomerProfile, ProviderProfile,
│                    # ServiceCategory, Service, Booking, QuotationRequest, Quotation,
│                    # ConstructionProject, ProjectMilestone, ProjectExpense, Review, Notification
├── enums/           # Role, BookingStatus, ConstructionType, MilestoneStatus, ProjectStatus, etc.
├── exception/       # HomexaException hierarchy
├── repository/      # Spring Data JPA repositories with JOIN FETCH queries
├── security/        # SecurityConfiguration, HomexaUserDetails, SecurityService
├── service/         # AdminService, BookingService, CatalogService, ConstructionService,
│                    # NotificationService, UserService
├── ui/              # Public Vaadin Flow views + components/, customer/, provider/, admin/
└── util/            # FormatUtils (₹ INR formatting), SvgChartUtils, ThemePalette
```

---

## Running Homexa (Demo Mode — Offline H2 Database)

1. Ensure **Java 21 LTS** and **Apache Maven 3.9+** are installed.
2. Run the application using the default `demo` profile:

```bash
mvn spring-boot:run
```

Or run the packaged executable JAR:

```bash
mvn clean package -DskipTests
java -jar target/homexa-1.0.0.jar --spring.profiles.active=demo
```

3. Open in your browser: `http://localhost:8080`
4. Persistent H2 data files are stored locally under `./data/homexa-demo.*`, so bookings, projects, and registrations survive restarts.

---

## Demonstration Login Credentials (`demo` profile only)

> All seeded accounts, providers, bookings, and testimonials in `demo` mode are **fictional demonstration data**. These credentials are only seeded when the `demo` profile is active.

| Role | Email | Password |
| :--- | :--- | :--- |
| **Customer (Homeowner)** | `aarav.sharma@homexa.demo` | `Customer@123` |
| **Service Provider / Contractor** | `vikram.patel@homexa.demo` | `Provider@123` |
| **Administrator** | `admin@homexa.demo` | `Admin@123` |

---

## Connecting Neon PostgreSQL (`cloud` profile)

The `cloud` profile connects strictly to Neon PostgreSQL via environment variables without deleting existing data or silently falling back to H2.

1. Create a database in [Neon Console](https://console.neon.tech) and copy your host, database name, username, and password.
2. Set the required environment variables (PowerShell example):

```powershell
$env:DB_URL="jdbc:postgresql://<your-neon-host>.neon.tech/<dbname>?sslmode=require&channelBinding=require"
$env:DB_USERNAME="<your_neon_user>"
$env:DB_PASSWORD="<your_neon_password>"
```

3. Start Homexa with the `cloud` profile:

```bash
java -jar target/homexa-1.0.0.jar --spring.profiles.active=cloud
```

---

## Running Automated Tests

```bash
mvn test
```

---

## Additional Documentation

- [Database Entity & Relationship Documentation](docs/DATABASE_ARCHITECTURE.md)
- [System Architecture & Workflow](docs/SYSTEM_ARCHITECTURE.md)
- [Java & OOP Concepts for Academic Viva](docs/OOP_CONCEPTS_VIVA.md)
