# Grand Palace Hotel - Booking & Front Desk System

**COMP603 / ENSE600: Program Design & Construction / Software Construction**  
**Assignment 2 (Project 2) - CJLU 2026**

A Java Swing desktop application for hotel reservations and front-desk operations, backed by an embedded Apache Derby database through a JDBC DAO layer. It extends Project 1 by replacing the console interface with a graphical UI and migrating persistence from CSV files to a relational database while keeping the same domain model and business rules.

---

## Requirements

- JDK 17 or newer (`java -version`)
- Apache Maven 3.8+ (or the included Maven wrapper: `mvnw.cmd` on Windows, `./mvnw` on macOS/Linux)

No external database server is required. Apache Derby runs in embedded mode inside the application JVM, creates the schema automatically on first launch, and seeds initial rooms and staff accounts.

---

## Build and Run

### Run the pre-built JAR

A shaded JAR including Apache Derby is available in `target/`:

```
java -jar target/hotel-booking-gui.jar
```

### Build from source

```
mvn clean package
java -jar target/hotel-booking-gui.jar
```

Or compile and run directly with Maven:

```
mvn clean compile exec:java
```

(Replace `mvn` with `mvnw.cmd` or `./mvnw` if Maven is not installed globally.)

### Run tests

```
mvn test
```

Runs 46 JUnit 4 tests covering database schema initialization, JDBC DAOs, service-layer business rules, and off-screen GUI rendering.

---

## Default Login Accounts

| Role | Username | Password | Permissions |
| :--- | :--- | :--- | :--- |
| Receptionist | `reception` | `reception123` | Guests, rooms, bookings (reserve, check-in, check-out, cancel), billing and payments |
| Duty Manager | `manager` | `manager123` | All receptionist features, plus seasonal rate configuration and occupancy/revenue reports |

---

## Screens and Controls

| Screen | Description |
| :--- | :--- |
| Dashboard | Summary of sellable rooms, occupancy, today's arrivals, outstanding balance, and arrival/departure lists |
| Guests | Search guests, register new guests, update guest details, and view booking history |
| Rooms | View room inventory, rates, and status; mark rooms out of service or available; check availability by date range |
| Bookings | Create reservations, check in, check out, cancel bookings, and open guest bills |
| Payments | View bookings with outstanding balances, inspect payment ledgers, and record payments |
| Rates (Manager) | Configure seasonal surcharge percentages with a live quotation preview |
| Reports (Manager) | View occupancy, revenue, average daily rate, and sold nights by room class for a selected period |

Date fields support standard `yyyy-MM-dd` dates as well as shortcuts: `today`, `tomorrow`, `+3`, and `-1`.

---

## Data Storage

The embedded Derby database is created in a `data/` directory next to the application executable (or project root when run via Maven):

```text
data/
  hoteldb/      Derby database files
  derby.log     Derby runtime log
```

The active data directory is shown in the status bar.

- **Custom data directory:** Pass a directory path as the first argument, e.g. `java -jar target/hotel-booking-gui.jar demo-data`.
- **Reset data:** Close the application, delete the `data/` folder, and restart to recreate the schema and seed data (9 rooms and 2 staff accounts).

---

## Architecture

### Package Structure

```text
com.cjlu.hotel
├── app/        Application bootstrap, data-directory resolution, initial data seeding
├── db/         Embedded Derby lifecycle (Database), ConnectionSource, SchemaInitializer
├── dao/        DAO interfaces, DaoFactory, and jdbc/ implementations
├── model/      Domain entities (Person, Staff, Guest, Room hierarchy, Booking, Payment, pricing)
├── service/    Business logic (Auth, Guest, Room, Booking, Pricing, Report)
├── gui/        Swing UI (MainFrame, NavigationMediator, ShellPanel, screens, custom components)
└── ui/         Console UI retained from Project 1, sharing the same service and database layers
```

Layer boundaries are kept strict: `gui` and `ui` depend only on `service` and `model`; `service` depends on `dao` interfaces; `java.sql` is confined to `db/` and `dao/jdbc/`.

### Design Patterns

| Pattern | Usage |
| :--- | :--- |
| Singleton | `Database` manages a single embedded Derby instance per JVM |
| Factory | `DaoFactory` instantiates JDBC DAOs; `Room.create` constructs concrete `Room` subclasses |
| DAO | `GuestDao`, `RoomDao`, `BookingDao`, `PaymentDao`, `StaffDao`, `SettingsDao` with `dao/jdbc/` implementations |
| Mediator | `NavigationMediator` coordinates screen transitions in `MainFrame` without direct coupling between panels |
| Strategy & Decorator | `PricingStrategy` (`StandardPricing`) wrapped by `LongStayPricing` and `SeasonalSurchargePricing` |
| Value Object | `OccupancyReport` encapsulates aggregated reporting metrics |

---

## Key Changes from Project 1

- **Swing GUI:** Added seven role-aware screens with a shared shell layout and status bar.
- **Embedded Database:** Replaced CSV persistence with Apache Derby across six relational tables with primary keys, unique constraints, and foreign keys.
- **JDBC DAO Layer:** Isolated all SQL inside `dao/jdbc/` behind existing repository/DAO contracts, preserving service-layer logic.
- **Persistent Settings:** Seasonal surcharges are stored in the database and retained across restarts.
- **Bug Fixes:** Room status updates on check-in/check-out now persist reliably, and guests registered without an email address are preserved across restarts.
- **Automated Test Suite:** Added 46 JUnit 4 tests across schema, DAO, service, and GUI snapshot layers.

---

## Test Overview

| Test Class | Scope |
| :--- | :--- |
| `DatabaseSchemaTest` | Schema creation (6 tables), foreign-key constraints, idempotent seeding |
| `GuestDaoTest` | Insert, update, lookup by document, search by name/phone/ID, delete |
| `RoomDaoTest` | Ordering, counts by room class, status persistence |
| `BookingDaoTest` | Multi-table joins, guest/room queries, payment persistence across restarts |
| `GuestServiceTest` | Field validation, duplicate document detection, update rules |
| `RoomServiceTest` | Date overlap checks, check-out day availability, out-of-service rooms, cancellations |
| `PricingServiceTest` | Base rates, 7-night discount, seasonal surcharge, surcharge persistence |
| `BookingServiceTest` | Booking lifecycle, room status sync, settled-bill check-out rule, cancellation fees |
| `GuiSnapshotTest` | Off-screen rendering check for all GUI screens (outputs to `target/gui-snapshots/`) |

---

## Troubleshooting

| Issue | Resolution |
| :--- | :--- |
| `java: command not found` | Install JDK 17+ and ensure `java` is on your `PATH`. |
| `UnsupportedClassVersionError` | Current Java runtime is older than Java 17; upgrade to JDK 17+. |
| `Unable to access jarfile` | Build the JAR first with `mvn clean package`. |
| Window fails to open | A desktop GUI session is required; headless environments exit with an error message. |
| Unexpected data after moving files | Check the data path in the status bar; the database resolves relative to the program directory. |
| Reset to initial state | Stop the application, delete `data/`, and launch again. |
