# BankEase Phase 2 + 3

BankEase is a simulated net-banking application with customer account management, internal transfers, bill payments, illustrative loan services, simulated deposits, transaction history, and ADMIN operations. No banking network, payment gateway, email, or SMS provider is connected. This project makes no banking certification or regulatory-compliance claim.

## Project layout

- `frontend/`: React, Vite, JavaScript, Tailwind CSS, React Router, shadcn-style controls, and Fetch API.
- `backend/`: Java 17, Spring Boot, Spring Security, JWT, Spring Data JPA, Hibernate, and Maven.
- PostgreSQL/Neon is configured through environment variables. No database URL, password, JWT signing key, or credentials are committed.

## Requirements

- Node.js 20.19+ or 22.12+ and npm
- Java 17+ and Maven 3.9+
- Neon PostgreSQL database for a persistent local run
- OpenSSL to generate a local JWT secret

## Start the backend

Set these variables in the PowerShell terminal that will run Spring Boot. Copy the JDBC URL, username, and password from your Neon connection details; never commit them.

```powershell
$env:DATABASE_URL_M = "jdbc:postgresql://<neon-host>/<database>?sslmode=require"
$env:DATABASE_USERNAME_M = "<neon-user>"
$env:DATABASE_PASSWORD_M = "<neon-password>"
$env:JWT_SECRET_M = (openssl rand -base64 32)
$env:FRONTEND_ORIGIN = "http://localhost:5173"
mvn -f backend/pom.xml spring-boot:run
```

The API listens on `http://localhost:8080`. Hibernate's `ddl-auto=update` is retained from the existing setup. For production use reviewed database migrations and managed secret storage instead.

To enable the OTP development simulation, start the backend with the `dev` profile:

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
mvn -f backend/pom.xml spring-boot:run
```

The `dev` profile exposes a locally returned, short-lived OTP and requires one verified OTP for each new sensitive action. No code is sent externally. Do not enable this profile in a deployed environment. In other profiles OTP enforcement is disabled unless `OTP_REQUIRED=true` is explicitly set.

Configurable backend limits: `TRANSFER_LIMIT_SINGLE` (default 5000.00), `DAILY_DEBIT_LIMIT` (10000.00), `BILL_PAYMENT_LIMIT` (2500.00), `INVESTMENT_LIMIT` (15000.00), and `DEMO_CREDIT_LIMIT` (5000.00).

All displayed and simulated monetary amounts are in Indian rupees (INR). New accounts receive a simulated ₹100,000.00 opening balance by default, configurable with `INITIAL_ACCOUNT_BALANCE`. On startup, existing active accounts are backfilled only if their balance is exactly zero and they have no ledger entries. Each opening credit is recorded in the ledger and audit log; accounts with any prior activity or a nonzero balance are not modified. The backfill is idempotent. Set `INITIAL_ACCOUNT_BALANCE=0.00` to disable opening credits and backfills.

## Start the frontend

In a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

The frontend is served at `http://localhost:5173`. The API defaults to `http://localhost:8080`; override it with `VITE_API_BASE_URL` in `frontend/.env.local` if needed.

For production, deploy the Spring Boot backend to a Java-capable hosting service; pushing its source to GitHub alone does not run the API. Set `VITE_API_BASE_URL` in Vercel to the deployed backend's HTTPS base URL (without a trailing slash), then redeploy the frontend. On the backend host, set `FRONTEND_ORIGIN` to the exact Vercel origin, such as `https://bankease-inky.vercel.app` (no trailing slash). These are different URLs: the frontend calls the backend, and the backend allows requests from the frontend origin.

## Authentication and ownership

Send the returned JWT as `Authorization: Bearer <token>` for protected routes. Customer endpoints derive ownership from the authenticated principal; the client cannot set account ownership, balances, account numbers, or roles. Registration always creates `CUSTOMER`. ADMIN users must be provisioned through a trusted operator process; there is no public role-promotion endpoint. Financial write endpoints require an `Idempotency-Key` header of 8 to 100 characters. Keep the same key when retrying the same request.

## API reference

All JSON request and response bodies use `application/json`, except CSV statement downloads. Monetary values are decimal numbers; send at most two fractional digits. An error response contains `timestamp`, `status`, `error`, `message`, and optional field errors.

| Method | Path | Access | Behavior |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Create customer and zero-balance checking account; return customer, account, JWT. |
| `POST` | `/api/auth/login` | Public | Validate password and return customer, account, JWT. |
| `GET` | `/api/dashboard/summary` | Customer | Customer-scoped total balance, accounts, recent ledger entries, bills, loans, investments, and notice. |
| `GET` | `/api/accounts/me` | Customer | Account number, type, balance, and status for the signed-in customer. |
| `GET` | `/api/accounts/me/statement?accountNumber=...&from=YYYY-MM-DD&to=YYYY-MM-DD` | Customer | Account-owned ledger statement; dates are optional. |
| `GET` | `/api/accounts/me/statement.csv?accountNumber=...&from=...&to=...` | Customer | Download the same account-owned statement as CSV. |
| `GET` | `/api/beneficiaries` | Customer | List the signed-in customer's beneficiaries. |
| `POST` | `/api/beneficiaries` | Customer | Add an existing, active BankEase account by number and nickname. |
| `DELETE` | `/api/beneficiaries/{id}` | Customer | Remove only the signed-in customer's beneficiary. |
| `POST` | `/api/transfers` | Customer | Immediate internal transfer or non-executing scheduled simulation; requires `Idempotency-Key`. |
| `GET` | `/api/transfers` | Customer | List the customer's transfers. |
| `GET` | `/api/transfers/{reference}` | Customer | Read an owned transfer. |
| `GET` | `/api/transactions` | Customer | List the customer's ledger entries. |
| `GET` | `/api/transactions/{reference}` | Customer | Read ledger entries visible to the customer for a reference. |
| `POST` | `/api/bill-payments` | Customer | Simulate electricity, water, gas, mobile, or broadband payment; requires `Idempotency-Key`. |
| `GET` | `/api/bill-payments` | Customer | List payment history. |
| `GET` | `/api/bill-payments/{reference}/receipt` | Customer | Retrieve an owned payment receipt. |
| `GET` | `/api/loans/products` | Customer | List illustrative products, rates, tenure, and eligibility requirements. |
| `POST` | `/api/loans/estimate` | Customer | Calculate illustrative eligibility and EMI. |
| `POST` | `/api/loans/applications` | Customer | Submit a simulated loan application. |
| `GET` | `/api/loans/applications` | Customer | List the customer's loan applications. |
| `GET` | `/api/investments/products` | Customer | List simulated FD/RD rates, terms, and maturity formulas. |
| `POST` | `/api/investments` | Customer | Open simulated fixed or recurring deposit; requires `Idempotency-Key`. |
| `GET` | `/api/investments` | Customer | List the customer's simulated investments. |
| `GET` | `/api/customers/me` | Customer | Read the signed-in customer's profile. |
| `PUT` | `/api/customers/me/password` | Customer | Change password with current and new password. |
| `POST` | `/api/security/otp` | Authenticated, `dev` profile | Generate a local OTP simulation. Response explicitly says no message was sent. |
| `POST` | `/api/security/otp/verify` | Authenticated, `dev` profile | Verify and consume the local OTP. |
| `GET` | `/api/admin/overview` | ADMIN | Counts for customers, accounts, transfers, bills, pending loans, and audits. |
| `GET` | `/api/admin/customers` | ADMIN | Latest customer profiles. |
| `GET` | `/api/admin/accounts` | ADMIN | Latest account overview. |
| `GET` | `/api/admin/transfers` | ADMIN | Latest transfers. |
| `GET` | `/api/admin/bill-payments` | ADMIN | Latest simulated bill payments. |
| `GET` | `/api/admin/audit` | ADMIN | Latest audit events. |
| `GET` | `/api/admin/loans` | ADMIN | Latest loan applications. |
| `PATCH` | `/api/admin/loans/{id}/decision` | ADMIN | Approve or reject a pending loan; rejection requires a reason. |
| `POST` | `/api/admin/demo-credits` | ADMIN | Add bounded simulated test funds; requires `Idempotency-Key`. Not a customer deposit feature. |

### Example requests

Register (passwords must be at least 12 characters):

```json
{
  "name": "Jordan Rivers",
  "email": "jordan@example.test",
  "phone": "+1 555 010 2040",
  "password": "use-a-unique-12-character-passphrase"
}
```

Immediate transfer, with a saved beneficiary ID and an idempotency key:

```http
POST /api/transfers
Authorization: Bearer <token>
Idempotency-Key: 8f431dcc-34b5-48a5-b518-9a9dafec98f2
Content-Type: application/json
```

```json
{
  "senderAccountNumber": "123456789012",
  "beneficiaryId": 42,
  "amount": 125.50,
  "type": "IMMEDIATE",
  "remarks": "Shared expenses"
}
```

Example transfer response:

```json
{
  "reference": "TRF-EXAMPLE",
  "senderAccountNumber": "123456789012",
  "receiverAccountNumber": "987654321098",
  "amount": 125.50,
  "type": "IMMEDIATE",
  "status": "COMPLETED",
  "message": "Transfer completed successfully.",
  "createdAt": "2026-11-03T12:00:00Z",
  "scheduledFor": null
}
```

Bill payment body: `{"accountNumber":"123456789012","category":"ELECTRICITY","billReference":"ELEC-2026-01","amount":48.25}`. Loan estimate body: `{"productCode":"PERSONAL","amount":10000.00,"tenureMonths":24,"monthlyIncome":4000.00}`. Loan application uses those fields plus `purpose`. Investment body: `{"accountNumber":"123456789012","type":"FIXED_DEPOSIT","amount":500.00,"tenureMonths":12}`; for `RECURRING_DEPOSIT`, `amount` is the monthly contribution. OTP verify body: `{"code":"123456"}`. Admin decision body: `{"status":"REJECTED","reason":"Does not meet the illustrative criteria."}`.

Registration returns `token`, `tokenType`, a customer DTO (id/name/email/phone/role/status/createdAt), and an account DTO (accountNumber/accountType/balance/accountStatus). Password hashes are never returned.

Add beneficiary request and response:

```json
{"accountNumber":"987654321098","nickname":"Riley"}
```

```json
{"id":42,"nickname":"Riley","accountNumber":"987654321098","accountType":"CHECKING","accountStatus":"ACTIVE","createdAt":"2026-11-03T12:00:00Z"}
```

Bill payment response:

```json
{"reference":"BILL-EXAMPLE","category":"ELECTRICITY","billReference":"ELEC-2026-01","accountNumber":"123456789012","amount":48.25,"status":"PAID_SIMULATED","simulated":true,"paidAt":"2026-11-03T12:00:00Z"}
```

Loan estimate response:

```json
{"productCode":"PERSONAL","annualInterestRate":11.5,"tenureMonths":24,"estimatedEmi":468.40,"eligible":true,"reason":"Illustrative eligibility criteria met.","illustrative":true}
```

Loan application request adds `purpose`, for example `{"productCode":"PERSONAL","amount":10000.00,"tenureMonths":24,"purpose":"Education costs","monthlyIncome":4000.00}`. Its response includes `id`, `reference`, product fields, amount, tenure, purpose, estimatedEmi, `status` (`PENDING` initially), and decision metadata.

Investment response includes `reference`, `type`, `investedAmount`, `monthlyContribution`, `annualInterestRate`, `tenureMonths`, `maturityAmount`, `maturityDate`, and `status` (`ACTIVE_SIMULATED`). The request is shown above; include the `Idempotency-Key` header.

OTP issue response in `dev`:

```json
{"notice":"DEVELOPMENT SIMULATION ONLY. No message was sent.","verificationCode":"123456"}
```

OTP verification returns `{"verified":true}`. One verified code authorizes one new sensitive action for five minutes; retries with a previously successful idempotency key return the original result without re-executing the action.

Admin loan decision returns the updated loan application DTO. Demo-credit request is `{"accountNumber":"123456789012","amount":100.00}` with `Idempotency-Key`; the response contains `reference`, `accountNumber`, `amount`, `balanceAfter`, and `simulated:true`.

All transfers, bill payments, investments, OTPs, loan offers, eligibility results, and admin demo credits are simulations. Scheduled transfers are stored but never run automatically. Recurring deposit principal is debited as a single simulated amount equal to monthly contribution multiplied by term; maturity figures use the formula shown by the product API.

## Verification

```powershell
mvn -f backend/pom.xml test
cd frontend
npm run lint
npm run build
```

Backend integration tests use H2 to exercise auth, hashing, owner isolation, role checks, transfer double-entry/idempotency, simulated bill payment, loan decisions, investments, and dev-profile OTP enforcement. Neon persistence requires the configured variables above.