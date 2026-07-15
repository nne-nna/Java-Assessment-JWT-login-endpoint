# jwt-auth-service

A minimal login endpoint (`POST /login`) that checks email and password against a small
in-memory user list and issues a JWT, plus a `JwtAuthFilter` that validates that token on
every request to a protected `GET /profile` endpoint. The token carries 3 extra pieces of
data beyond the username: `userId`, `role`, and `sessionId`, and the filter extracts all
three back out and exposes them as request attributes for controllers to use.

## Tech stack

- Java 17
- Spring Boot 3.3.4
- Spring Security (stateless, filter-based, no sessions)
- JJWT 0.12.5 (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`)
- Lombok (no manual getters or setters anywhere in the code)
- Maven

## Project structure

```
src/main/java/com/assessment/jwtauth/
├── JwtAuthApplication.java        Main class
├── controller/
│   ├── AuthController.java        POST /login
│   └── ProfileController.java     GET /profile (protected)
├── security/
│   ├── JwtUtil.java                Builds and parses the JWT, including the custom claims
│   ├── JwtAuthFilter.java          Validates the token on every request, sets attributes
│   └── SecurityConfig.java         Stateless filter chain, /login is public, rest requires auth
└── dto/
    ├── LoginRequest.java
    └── LoginResponse.java
```

## How the pieces fit together

1. `POST /login` in `AuthController` checks the email and password against two hardcoded
   users (see the Test Accounts section below).
2. If they match, `JwtUtil.generateToken(...)` builds the token. The username goes in the
   standard `sub` claim. Three custom claims go in alongside it: `userId`, `role`, and
   `sessionId`. `sessionId` is a random UUID generated fresh every time someone logs in,
   this is the extra piece of data the task specifically asks for.
3. `JwtAuthFilter` runs on every incoming request. If there's a valid
   `Authorization: Bearer <token>` header, it verifies the signature, reads all the claims
   back out, and stores `userId`, `role`, and `sessionId` as request attributes.
4. `GET /profile` in `ProfileController` reads those attributes straight off the request
   and returns them, proving the round trip works: claims go in at login, come back out
   at any later request, without the controller ever touching the raw token itself.
5. `SecurityConfig` makes `/login` public and requires a valid token for everything else.
   Sessions are disabled entirely (`STATELESS`), since the JWT itself carries all the
   identity information needed on each request.

## Test accounts (hardcoded in `AuthController`)

| Email | Password | Role |
|---|---|---|
| admin@xbs.com | password123 | ADMIN |
| staff@xbs.com | password456 | STAFF |

## Setup

Clone the repo, then either open it in IntelliJ as a Maven project (it will detect the
pom.xml and import automatically), or run from a terminal:

```bash
mvn spring-boot:run
```

The service starts on port **8082**. No environment variables or external setup needed,
the signing key is hardcoded for this demo (in a real service it would come from an
environment variable or secret manager, never committed to source).

## Testing on Postman

**Request 1: Log in**
- Method: `POST`
- URL: `http://localhost:8082/login`
- Headers: `Content-Type: application/json`
- Body (raw, JSON):
```json
{
  "email": "admin@xbs.com",
  "password": "password123"
}
```
- Expected response (200 OK):
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkB4YnMuY29tIi..."
}
```
- **Copy the full token string from the response**, you need it for the next step.

**Request 2: Call the protected endpoint with the token**
- Method: `GET`
- URL: `http://localhost:8082/profile`
- Headers: `Authorization: Bearer <paste the token from Request 1 here>`
- Body: none
- Expected response (200 OK):
```json
{
  "userId": 1,
  "role": "ADMIN",
  "sessionId": "3f2a9c1e-6b4d-4a2f-9e11-7a8b9c0d1e2f"
}
```
Note the `sessionId` will be a different random value every time you log in again, since
a fresh one is generated on each `/login` call.

**Request 3: Call /profile with no token at all**
- Method: `GET`
- URL: `http://localhost:8082/profile`
- Headers: none
- Body: none
- Expected response: `401 Unauthorized` or `403 Forbidden` depending on Spring Security's
  default handling, since there's no token for the filter to validate. This confirms the
  endpoint is actually protected and not silently open.

**Request 4: Log in with the wrong password**
- Method: `POST`
- URL: `http://localhost:8082/login`
- Headers: `Content-Type: application/json`
- Body:
```json
{
  "email": "admin@xbs.com",
  "password": "wrongpassword"
}
```
- Expected response: an error, since the password check in `AuthController` fails before
  a token is ever generated.

**How to set this up in Postman step by step:**
1. Create a new request, set method to POST, paste the login URL in.
2. Go to the Body tab, select raw, and change the type dropdown from Text to JSON.
3. Paste the login JSON in, click Send.
4. Copy the token value from the response (without the surrounding quotes).
5. Create a second request, set method to GET, paste the profile URL in.
6. Go to the Authorization tab, set Type to Bearer Token, and paste the token into the
   Token field. Postman will add the `Authorization: Bearer ...` header for you
   automatically, so you don't need to type it into the Headers tab yourself.
7. Click Send and check the response matches the shape above.

**Tip for testing repeatedly:** in Postman, under the Tests tab of the login request, you
can add a small script to save the token automatically into a Postman variable, so you
don't have to copy and paste it by hand every time:
```javascript
const response = pm.response.json();
pm.environment.set("jwt_token", response.token);
```
Then in the profile request's Authorization tab, use `{{jwt_token}}` instead of pasting
the raw token each time.