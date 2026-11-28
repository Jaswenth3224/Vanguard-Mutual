# Vanguard Mutual Insurance — Microservices Project

A Spring Boot 3 / Java 17 Maven multi-module demo based on the supplied requirements.

## Services and ports

| Service | Port | Purpose |
|---|---:|---|
| Eureka Server | 8761 | Service registration and discovery |
| API Gateway | 8080 | Single API entry point, JWT validation and routing |
| Auth Service | 8084 | Issues JWT access tokens |
| Policy Service | 8081 | Policy creation, coverage validation and deduction |
| Claim Service | 8082 | Claim submission, validation and payout orchestration |
| Settlement Service | 8083 | Records payout and deducts policy coverage |

Use `http://localhost:8080` for client API requests.

## Requirements

- JDK 17 or newer
- Maven 3.9+
- Docker Desktop with Docker Compose, or MySQL 8
- Talend API Tester / Postman

## 1. Extract and open

1. Extract the ZIP to `C:\Vanguard-Mutual-Insurance`.
2. In Eclipse: **File → Import → Existing Maven Projects**.
3. Select the extracted root folder and finish.
4. Wait for Maven dependencies to download.

## 2. Start MySQL

In PowerShell/Command Prompt at the project root:

```bash
docker compose up -d
```

Demo database credentials:
- Database: `insurance_db`
- Username: `root`
- Password: `vanguard123`
- Port: `3306`

For an existing MySQL installation, create `insurance_db` and set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables in each service terminal. Defaults are in each service's `application.properties`.

## 3. Start all six services

Run each command from the project root in a **separate terminal**. Start in this order:

Terminal 1:
```bash
mvn -pl eureka-server spring-boot:run
```
Terminal 2:
```bash
mvn -pl auth-service spring-boot:run
```
Terminal 3:
```bash
mvn -pl policy-service spring-boot:run
```
Terminal 4:
```bash
mvn -pl claim-service spring-boot:run
```
Terminal 5:
```bash
mvn -pl settlement-service spring-boot:run
```
Terminal 6:
```bash
mvn -pl api-gateway spring-boot:run
```

Open `http://localhost:8761` in Chrome. Wait until AUTH-SERVICE, POLICY-SERVICE, CLAIM-SERVICE, SETTLEMENT-SERVICE and API-GATEWAY appear.

## 4. Test using Talend API Tester

Base URL: `http://localhost:8080`

### A. Login as adjuster

- Method: `POST`
- URL: `http://localhost:8080/auth/login`
- Header: `Content-Type: application/json`
- Body:
```json
{"username":"adjuster","password":"adjuster123"}
```
Copy `accessToken` from the response. Add this header to subsequent adjuster requests:
`Authorization: Bearer YOUR_ADJUSTER_TOKEN`

### B. Create a policy

- Method: `POST`
- URL: `http://localhost:8080/policy`
- Headers: `Content-Type: application/json`, `Authorization: Bearer YOUR_ADJUSTER_TOKEN`
- Body:
```json
{
  "holderName": "Ravi Kumar",
  "policyType": "HEALTH",
  "coverageLimit": 100000,
  "expiryDate": "2027-12-31"
}
```
Copy the returned `id` (usually `1`). Remaining coverage begins at 100000.

### C. Login as policyholder

- Method: `POST`
- URL: `http://localhost:8080/auth/login`
- Header: `Content-Type: application/json`
- Body:
```json
{"username":"policyholder","password":"policy123"}
```
Copy `accessToken`. Add:
`Authorization: Bearer YOUR_POLICYHOLDER_TOKEN`

### D. Submit a claim

- Method: `POST`
- URL: `http://localhost:8080/claim`
- Headers: `Content-Type: application/json`, `Authorization: Bearer YOUR_POLICYHOLDER_TOKEN`
- Body (replace policyId with the ID returned in step B):
```json
{
  "policyId": 1,
  "claimant": "Ravi Kumar",
  "amount": 25000,
  "description": "Hospital treatment claim"
}
```
The Claim Service calls Policy Service through Eureka and LoadBalancer. Expected status is `VALIDATED` when policy is active, unexpired and has enough remaining coverage. Otherwise status is `REJECTED` with a reason in `remarks`.

### E. Execute payout

- Method: `POST`
- URL: `http://localhost:8080/claim/1/payout`
- Header: `Authorization: Bearer YOUR_ADJUSTER_TOKEN`
- Replace `1` with the claim ID from step D.
- Expected: claim status `PAID`, with settlement ID in `remarks`.

Claim Service calls Settlement Service through Eureka/LoadBalancer. Settlement Service deducts the payout from Policy Service before saving the settlement.

### F. Verify saved data

- `GET http://localhost:8080/policy/1` — remaining coverage should now be 75000.
- `GET http://localhost:8080/claim/1` — claim should be `PAID`.
- `GET http://localhost:8080/claim` — list claims.
- `GET http://localhost:8080/settlement/1` — settlement details (adjuster token required).

Add a valid Bearer token to every request.

## Security test expectations

- Missing token: `401 Unauthorized`
- Invalid/expired token: `401 Unauthorized`
- Policyholder creating a policy or executing a payout: `403 Forbidden`
- Adjuster token: permitted for adjuster operations
- Policyholder token: can submit claims and read policy/claim data

Demo credentials (classroom use only):

| Role | Username | Password |
|---|---|---|
| Policyholder | `policyholder` | `policy123` |
| Adjuster | `adjuster` | `adjuster123` |

## Build

From the root folder:
```bash
mvn clean package
```

## Notes

- This is a college/demo implementation, not production insurance or payment software.
- Demo users are hard-coded. Production must use a user database, password hashing, secret rotation and stronger authorization.
- Set a private random `JWT_SECRET` of at least 32 bytes, identically in Auth Service and API Gateway.
- Payout is a simulated database record; no bank transfer occurs.
- For simplicity, the three business services share one MySQL database with separate tables. Production microservices should normally own separate databases and use robust transaction/idempotency patterns.
- Eureka plus Spring Cloud LoadBalancer provides service discovery and client-side balancing. The project is configured for one instance per service by default.
- The project files are generated here, but have not been run against your local Windows, Eclipse, Maven and MySQL setup. Run `mvn clean package` and follow the startup sequence to verify on your computer.
