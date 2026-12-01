# Event Registration and Check-in Hub (JAVA-P055)

A Java Swing desktop app for managing college events: event CRUD, participant registration,
duplicate prevention, capacity with an automatic waiting list, check-in/check-out by reference
number, and attendance reports. All data is stored in MySQL using JDBC.

## Features

| Screen | What it does |
|---|---|
| **Dashboard** | Totals for events, registrations, confirmed, waiting and check-ins. Also shows upcoming events and recent registrations. |
| **Events** | Create, view, update and delete events. Event IDs are generated automatically (EVT1001, EVT1002, …). |
| **Registrations** | Register a participant. Each registration gets a reference such as REG1014. The app rejects duplicates and registrations after the deadline. When an event is full, new participants go to the waiting list. Cancelling a confirmed seat promotes the next person in the queue. |
| **Check-in** | Look up a reference number, then check in or check out. Invalid actions are blocked, for example checking in someone who is waiting or checking out twice. |
| **Reports** | Event-wise table with registrations, confirmed, waiting, checked-in and attendance %. Select an event to see its participants. |

Statuses: **Registered** (blue), **Waiting** (orange), **Checked In** (green), **Checked Out** (grey).

## Project structure

```
pom.xml                         Maven build (MySQL driver + FlatLaf)
database.sql                    Schema, constraints and sample data
src/main/java/com/eventhub/
├── Main.java                   Starts the app, checks the DB connection
├── db/DatabaseConnection.java  JDBC connection, configurable credentials
├── model/                      Event, Participant, Registration
├── service/                    EventService, RegistrationService (all logic + SQL)
└── ui/                         MainFrame, BasePage, Theme and the 5 screens
```

## 1. Prerequisites

- **JDK 17 or newer**
- **MySQL Server 8.0.16+** (needed for `CHECK` constraints), plus MySQL Workbench or the `mysql` command line
- **IntelliJ IDEA** (Community is fine). It includes Maven, so you don't need to install Maven separately.

## 2. Database setup

Start MySQL, then run the script.

**Option A: MySQL Workbench.** Open `database.sql` and click the lightning bolt ⚡ to run it.

**Option B: terminal.**
```bash
mysql -u root -p < database.sql
```

This creates `event_registration_db` with three tables (`events`, `participants`, `registrations`)
and some sample data. ⚠️ Running the script again resets all data.

## 3. Configure database credentials

No passwords are written in the code. `DatabaseConnection` reads these settings:

| Setting | Default |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/event_registration_db?useSSL=false&allowPublicKeyRetrieval=true` |
| `DB_USER` | `root` |
| `DB_PASSWORD` | *(empty)* |

Set them in **one** of these ways:

- **Config file (easiest):** copy `db.properties.example` to `db.properties` in the project folder and
  set `DB_PASSWORD`. The app reads it on start-up. Keep `db.properties` private (it's in `.gitignore`).
- **IntelliJ:** Run ▸ Edit Configurations ▸ `Main` ▸ *Environment variables*:
  `DB_USER=root;DB_PASSWORD=yourPassword`
- **VM options:** `-DDB_PASSWORD=yourPassword`
- **Terminal (macOS/Linux):** `export DB_PASSWORD=yourPassword`
  **Terminal (Windows):** `set DB_PASSWORD=yourPassword`

## 4. Open in IntelliJ IDEA

1. **File ▸ Open…** and select this folder (the one containing `pom.xml`). Open it as a Maven project.
2. Wait for IntelliJ to download the dependencies (bottom status bar).
3. Check **File ▸ Project Structure ▸ SDK**. It should be JDK 17 or newer.

## 5. Run the application

**In IntelliJ:** open `src/main/java/com/eventhub/Main.java`, click the green ▶ next to `main`,
then add the environment variables from step 3 to that run configuration.

**From a terminal (needs Maven installed):**
```bash
DB_PASSWORD=yourPassword mvn compile exec:java
```

If MySQL can't be reached, a dialog explains the error and what to check.

### Quick demo using the sample data

1. **Dashboard:** see the totals.
2. **Registrations:** register someone for *AI & ML Workshop*. It's full (capacity 3), so they're added to the waiting list as #3.
3. Cancel **REG1004** and confirm. The app reports that **REG1007** (Vihaan) moved from waiting to confirmed.
4. Register **aarav.sharma@example.com** for *Tech Symposium* again. This is rejected as a duplicate.
5. Try to register for *Annual Cultural Fest*. This is rejected because the deadline has passed.
6. **Check-in:** type `REG1001` and press Enter. Click **Check In**, then **Check Out**.
7. Type `REG1008` (waiting). The Check In button stays disabled and the panel explains why.
8. **Reports:** *Annual Cultural Fest* shows 75.0% attendance (3 checked in ÷ 4 confirmed).

## Java concepts used (and where)

| Concept | Where |
|---|---|
| **Classes and objects / encapsulation** | `Event`, `Participant`, `Registration`: private fields with getters |
| **Inheritance and abstraction** | All screens extend the abstract class `BasePage` and implement `refreshData()` |
| **Polymorphism** | `MainFrame` stores the screens as `BasePage` and calls `refreshData()` on any of them |
| **HashMap** | `RegistrationService.registrationsByRef`: finds a registration instantly by reference (`REG1001`) |
| **HashSet** | `RegistrationService.registeredKeys`: `"eventId|email"` keys detect duplicate registrations |
| **Queue (LinkedList)** | `RegistrationService.waitingLists`: one FIFO queue per event. `add()` joins the back and `poll()` promotes the front |
| **synchronized** | `register()`, `cancelRegistration()`, `checkIn()` and others. Only one thread at a time can take a seat, so capacity can never overflow |
| **JDBC + PreparedStatement** | Every query in `EventService` and `RegistrationService`. `?` placeholders prevent SQL injection |
| **try-with-resources** | Connections, statements and result sets close automatically |
| **Exception handling** | Services throw `IllegalArgumentException` with friendly messages. The UI catches them and shows a dialog |
| **Database constraints** | Primary keys, foreign keys with `ON DELETE CASCADE`, `UNIQUE(email)`, `UNIQUE(event_id, participant_id)`, `CHECK(capacity > 0)` and `CHECK(deadline <= event date)` |
| **Swing** | `JFrame`, `CardLayout` for page switching, `JTable` with `DefaultTableModel`, `JSpinner`, `JComboBox`, plus custom painting for rounded cards, status pills and icons |

## Viva explanation (short)

> The project has three layers. The **model** classes (`Event`, `Participant`, `Registration`)
> hold data. The **service** classes contain all business rules and SQL. The **UI** classes only
> display data and call the services.
>
> MySQL is the single source of truth. After every change, `RegistrationService` reloads the
> registrations into a **HashMap** (fast lookup by reference), a **HashSet** (duplicate check on
> event + email) and one **Queue** per event (the waiting list in arrival order).
>
> When someone registers, the synchronized `register()` method checks the deadline and duplicates,
> then counts the confirmed seats. If a seat is free the status is **REGISTERED**, otherwise
> **WAITING**. When a confirmed participant cancels, `queue.poll()` returns the first waiting
> person, who is promoted to REGISTERED.
>
> Check-in is only allowed from REGISTERED, and check-out only from CHECKED_IN.
> Attendance % = checked-in ÷ confirmed × 100. A participant who checked out still counts as
> attended.

**Common viva questions**

- *Why `synchronized`?* Without it, two registrations running at the same time could both see "1 seat left" and both get confirmed.
- *Why a Queue for the waiting list?* Fairness: first come, first served (FIFO).
- *Why HashSet and also a UNIQUE constraint?* The HashSet gives a fast, friendly check in Java. The database constraint is the final safety net.
- *Why PreparedStatement?* It prevents SQL injection, handles quoting and dates, and is faster when reused.
- *What happens when an event is deleted?* `ON DELETE CASCADE` deletes its registrations automatically.
- *What does cancelling do?* It deletes the registration row. Participants who already attended can't cancel.

## Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user 'root'` | Set `DB_PASSWORD` in `db.properties` (step 3), then run `mvn compile exec:java` so the latest code is used |
| `Unknown database 'event_registration_db'` | Run `database.sql` |
| `Communications link failure` | MySQL server isn't running, or it uses a different port (change `DB_URL`) |
| `No suitable driver` | Dependencies weren't loaded. In IntelliJ, open the Maven tool window and click ⟳ Reload |
| App looks like plain old Swing | FlatLaf wasn't loaded. Reload Maven dependencies |
