# CashFlow IQ 💹

> Smart AI-powered financial tracking — built with Core Java + JDBC + MySQL backend and a React dark-mode frontend.

![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![React](https://img.shields.io/badge/React-18-blue?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue?style=flat-square)
![JWT](https://img.shields.io/badge/Auth-JWT-green?style=flat-square)
![AI](https://img.shields.io/badge/AI-Gemini%202.0-purple?style=flat-square)

---

## Features

- **JWT Authentication** — Secure register/login with SHA-256 password hashing
- **AI Quick-Add** — Type natural language like *"Spent ₹350 on pizza yesterday"* and AI fills the form
- **AI Financial Advisor** — Personalized spending recommendations via Gemini
- **Time-Series Analytics** — Day / Week / Month / Year charts with SQL aggregation
- **Security Scanner** — Detects XSS, SQL injection, phishing URLs, typosquatting
- **PDF Statement** — Download branded in-memory PDF report for any date range
- **Reminders & Lending** — Track who owes you and who you owe with due dates
- **Transaction History** — Search, filter, paginate all transactions

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Core Java 21, JDBC, DAO Pattern |
| Database | MySQL 8.0 |
| Auth | JWT (jjwt 0.12.5) + SHA-256 |
| PDF | OpenPDF 1.3.43 |
| AI | Google Gemini 2.0 Flash (free) |
| Frontend | React 18, Tailwind CSS, Recharts |

---

## Setup

### Prerequisites
- Java 21 JDK
- MySQL 8.0
- Node.js 18+

### 1. Database
```sql
mysql -u root -p < src/main/resources/schema.sql
mysql -u root -p < src/main/resources/migration_v2.sql
mysql -u root -p < src/main/resources/migration_v3.sql
```

### 2. Backend config
Edit `src/main/java/com/expenseiq/util/DBConnection.java` and set your MySQL password.

Get a free Gemini API key from https://aistudio.google.com/apikey

### 3. Run backend
```powershell
.\mvn.bat clean package -q
$env:GEMINI_API_KEY = "AIzaSy..."
java -jar target\cashflowiq-backend-2.0.0.jar
```

### 4. Run frontend
```powershell
cd frontend
npm install
npm start
```

Open http://localhost:3000

---

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login, get JWT |
| GET | `/api/analytics/summary` | Dashboard summary |
| GET | `/api/analytics/timeseries?range=week` | Time-series chart data |
| GET | `/api/transactions` | All transactions |
| POST | `/api/transactions` | Add transaction |
| POST | `/api/ai/parse` | NL text → transaction |
| GET | `/api/ai/advisory` | AI spending advice |
| GET | `/api/v1/reports/download` | Download PDF statement |
| GET | `/api/reminders` | List reminders |
| POST | `/api/reminders` | Add reminder |

---

## License
MIT
