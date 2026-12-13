# Banking Web Application

A Spring Boot REST API banking application with a browser-based UI.

## Tech Stack

- **Backend:** Java 21, Spring Boot 3.2.5, Spring JDBC
- **Database:** MySQL
- **Frontend:** HTML + CSS + Vanilla JavaScript (served as static content)
- **Build:** Maven

## Project Structure

```
src/
├── com/bank/
│   ├── controller/       # REST controllers + GlobalExceptionHandler
│   │   └── dto/          # Request DTOs
│   ├── dao/              # Data access layer (JdbcTemplate)
│   ├── entity/           # User, Account, Transaction entities
│   ├── exception/        # Custom exceptions
│   ├── service/          # Business logic
│   └── main/             # Spring Boot entry point
└── main/resources/
    ├── application.properties
    └── static/index.html  # Browser UI
```

## Database Setup

Create a MySQL database and run the following SQL:

```sql
CREATE DATABASE banking_db;
USE banking_db;

CREATE TABLE users (
    user_id   INT AUTO_INCREMENT PRIMARY KEY,
    username  VARCHAR(100) NOT NULL UNIQUE,
    email     VARCHAR(150) NOT NULL UNIQUE,
    password  VARCHAR(255) NOT NULL,
    role      VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER'
);

CREATE TABLE accounts (
    account_no          INT AUTO_INCREMENT PRIMARY KEY,
    user_id             INT NOT NULL,
    account_holder_name VARCHAR(150) NOT NULL,
    account_type        VARCHAR(50),
    balance             DOUBLE NOT NULL DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE transactions (
    transaction_id   INT AUTO_INCREMENT PRIMARY KEY,
    from_account     INT NOT NULL,
    to_account       INT NOT NULL DEFAULT 0,
    transaction_type VARCHAR(50) NOT NULL,
    amount           DOUBLE NOT NULL,
    transaction_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (from_account) REFERENCES accounts(account_no)
);
```

## Configuration

Set the database connection through environment variables:

```properties
DB_URL=jdbc:mysql://localhost:3306/banking_db
DB_USERNAME=root
DB_PASSWORD=your_password
```

## Running the App

```bash
mvn spring-boot:run
```

The application defaults to the local database URL and `root` user shown above.
Set `DB_PASSWORD` in your environment; do not commit database credentials.

Open **http://localhost:8080** in your browser.

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user + create account |
| POST | `/api/auth/login` | Login |
| POST | `/api/auth/change-password` | Change password |
| GET | `/api/accounts` | Get all accounts |
| GET | `/api/accounts/{accountNo}` | Get account by number |
| GET | `/api/accounts/user/{userId}` | Get account by user ID |
| POST | `/api/accounts/{accountNo}/deposit` | Deposit funds |
| POST | `/api/accounts/{accountNo}/withdraw` | Withdraw funds |
| POST | `/api/accounts/transfer` | Transfer between accounts |
| GET | `/api/accounts/{accountNo}/transactions` | Transaction history |
| DELETE | `/api/accounts/{accountNo}` | Delete account |

## Browser UI Features

- Register and login from the browser
- View account summary (balance, type, account number)
- Deposit, withdraw, and transfer funds
- View full transaction history
- Change account password
