# 🏥 Hospital Queue Management System — JavaFX + MySQL

## Project Structure
```
HospitalQMS/
├── pom.xml
├── database.sql                          ← Run this in MySQL first
└── src/main/
    ├── java/
    │   ├── module-info.java
    │   └── com/hospital/qms/
    │       ├── MainApp.java              ← Entry point
    │       ├── db/
    │       │   ├── DatabaseConnection.java
    │       │   └── QueueDAO.java
    │       ├── model/
    │       │   ├── Department.java
    │       │   └── QueueTicket.java
    │       └── controller/
    │           └── MainController.java
    └── resources/com/hospital/qms/
        ├── MainView.fxml
        └── styles.css
```

---

## ✅ Setup Steps

### Step 1 – MySQL Database
1. Open **XAMPP** and start MySQL (or your standalone MySQL)
2. Open **phpMyAdmin** or MySQL Workbench
3. Run the file `database.sql` — this creates the database and tables

### Step 2 – Configure DB credentials
Open `src/main/java/com/hospital/qms/db/DatabaseConnection.java`
and update these lines if your MySQL has a password:
```java
private static final String USER     = "root";   // your MySQL username
private static final String PASSWORD = "";        // your MySQL password
```

### Step 3 – Open in IntelliJ IDEA
1. **File → Open** → select the `HospitalQMS` folder
2. IntelliJ will detect the `pom.xml` — click **Load Maven Project**
3. Wait for dependencies to download

### Step 4 – Run the App
- Right-click `MainApp.java` → **Run 'MainApp.main()'**
- OR use Maven: `mvn javafx:run`

---

## 🖥️ Features

| Tab | What it does |
|-----|-------------|
| **Patient Registration** | Issue queue tickets with name, department & priority |
| **Queue Display** | Live board showing who is being served + full waiting list |
| **Admin / Counter** | Staff call next patient, mark as served or skip |

### Priority Colours
- 🔴 **EMERGENCY** — red row
- 🟡 **URGENT** — yellow row  
- ⚪ **NORMAL** — white row

### Auto-refresh
The display board and tables refresh automatically every **10 seconds**.

---

## 🗄️ Database Tables

| Table | Purpose |
|-------|---------|
| `departments` | Clinic departments (pre-seeded: GEN, PHM, LAB, RAD, EMG, DEN) |
| `queue_tickets` | All issued tickets with status tracking |

---

## ⚠️ Requirements
- Java 17 or higher
- JavaFX 21
- MySQL 8.0 (via XAMPP or standalone)
- Maven 3.8+
- IntelliJ IDEA (recommended)
