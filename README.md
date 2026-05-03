# 🏥 Hospital Appointment & Prescription System

A multi-client Java socket application for managing hospital appointments and prescriptions.

---

## 📋 Project Description

This is a **Final Course Project** for Advanced Programming.  
It implements a **Hospital Appointment & Prescription Management System** using:
- Java Sockets for client-server communication
- Multithreading for handling multiple clients simultaneously
- JavaFX for the graphical user interface
- CSV files for data storage (no database needed)

---

## ✨ Features

### Patient Features
- Register and login as a patient
- View all available doctors
- Book appointments with doctors
- View all my appointments
- Cancel appointments
- View prescriptions issued by doctors

### Doctor Features
- Register and login as a doctor
- View all assigned appointments
- Confirm pending appointments
- Mark appointments as completed
- Write prescriptions for patients
- View patient medical information

---

## 🏗️ Project Structure
HospitalSystem/
│
├── common/ # Shared classes (OOP concepts)
│ ├── Manageable.java # Interface
│ ├── Person.java # Abstract class
│ ├── Patient.java # Extends Person
│ ├── Doctor.java # Extends Person
│ ├── Appointment.java # Implements Manageable
│ ├── Prescription.java # Implements Manageable
│ └── Repository.java # Generic class <T>
│
├── server/ # Server-side code
│ ├── HospitalServer.java # Main server (multithreaded)
│ ├── ClientHandler.java # Handles each client in own thread
│ └── data/ # CSV data storage
│ ├── users.csv
│ ├── appointments.csv
│ └── prescriptions.csv
│
├── client/ # Console client
│ └── HospitalClient.java
│
├── gui/ # JavaFX GUI client
│ ├── LoginScreen.java
│ ├── PatientDashboard.java
│ └── DoctorDashboard.java
│
└── README.md


---

## 🎯 OOP Concepts Demonstrated

| Concept | Where Used |
|---|---|
| **Encapsulation** | Private fields + getters/setters in all classes |
| **Abstraction** | `Person` is abstract with abstract `getInfo()` |
| **Inheritance** | `Patient` and `Doctor` both extend `Person` |
| **Polymorphism** | `getInfo()` overridden differently in Patient vs Doctor |
| **Interface** | `Manageable` interface implemented by all entities |
| **Generics** | `Repository<T extends Manageable>` |
| **Multithreading** | `ClientHandler implements Runnable` + `ExecutorService` |
| **File Handling** | CSV read/write for persistent data storage |
| **Data Structures** | `LinkedHashMap`, `List`, `Optional` |
| **Exception Handling** | Try-catch throughout client and server |

---

## 🚀 How to Run

### Requirements
- Java JDK 17 or higher
- JavaFX SDK 21 (for GUI version)

### Download JavaFX
👉 https://gluonhq.com/products/javafx/

---

### Step 1 - Compile (Console Version)

**Windows:**
```bash
javac -d out common\*.java server\*.java client\*.java


Step 2 - Compile (GUI Version)
Windows:
javac --module-path "C:\javafx-sdk-21\lib" --add-modules javafx.controls,javafx.fxml -d out common\*.java server\*.java client\*.java gui\*.java


Step 3 - Start the Server (Terminal 1)Expected output:

text

╔══════════════════════════════════════╗
║   Hospital Appointment Server v1.0   ║
╠══════════════════════════════════════╣
║  Patients: 2     Doctors: 3          ║
╠══════════════════════════════════════╣
║  Listening on port 9090              ║
╚══════════════════════════════════════╝

Step 4 - Start the GUI Client (Terminal 2)
java --module-path "C:\javafx-sdk-21\lib" --add-modules javafx.controls,javafx.fxml -cp out gui.LoginScreen

Step 4 (Alternative) - Start Console Client
Bash

java -cp out client.HospitalClient



👤 Demo Accounts
Patient Accounts
Name	Email	Password	ID
David Brown	david@email.com	pass123	P001
Emma Wilson	emma@email.com	pass456	P002
Doctor Accounts
Name	Email	Password	ID	Specialization
Dr. Alice Smith	alice@hospital.com	doc123	D001	Cardiology
Dr. Bob Johnson	bob@hospital.com	doc456	D002	Neurology
Dr. Carol White	carol@hospital.com	doc789	D003	General Practice


## How the System Works

CLIENT                          SERVER
  │                               │
  │──── LOGIN|email|password ────▶│
  │◀─── LOGIN_OK|PATIENT|P001 ────│
  │                               │
  │──── BOOK|P001|D001|date|time ▶│
  │◀─── BOOK_OK|A1000 ────────────│
  │                               │
  │──── MY_APPOINTMENTS|P001 ────▶│
  │◀─── APPOINTMENTS|A1000,... ───│
