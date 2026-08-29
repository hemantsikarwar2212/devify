# 🚀 Usage & Deployment Guide — Devify Backend

This guide outlines setup requirements, environment configuration, Google console setups, building procedures, and API specifications.

---

## 1. Prerequisites

To run this backend, ensure your environment meets the following requirements:
*   **Java**: JDK 17 or higher
*   **Build Tool**: Apache Maven 3.6+
*   **Database**: PostgreSQL 14+ (Local database name: `devify`)
*   **IDE**: VS Code or IntelliJ IDEA with Lombok plugin installed

---

## 2. Local Environment Setup

The application reads database secrets, JWT signers, and mail credentials from environment variables. 

### Step 1: Initialize `.env`
In the [devify-backend root](file:///d:/devify/main/backend/devify-backend/src/), create a new `.env` file containing the following variables:

```env
# Database Settings
DB_url=jdbc:postgresql://localhost:5432/devify
DB_username=your_postgres_username
DB_password=your_postgres_password

# Authentication (Access Token Key - must be at least 256 bits/32 bytes long)
jwt_secret=your_strong_access_signing_key_32_bytes_long

# Mail configuration
MAIL_USERNAME=your_gmail_address@gmail.com
MAIL_PASSWORD=your_gmail_app_password

# Federated Authentication (Google Developer console details)
GOOGLE_CLIENT_ID=your_google_client_id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=GOCSPX-your_google_client_secret

# Devify Host routing
APP_BASE_URL=http://localhost:8080
APP_FRONTEND_URL=http://localhost:5173
OAUTH2_REDIRECT_URI=http://localhost:5173/oauth2/redirect
```

---

## 3. Configuring Google Developer Credentials

To enable Google OAuth2 login:

1.  Open the [Google Cloud Console](https://console.cloud.google.com/).
2.  Create a new Project (or select an existing project).
3.  Navigate to **API & Services** -> **OAuth Consent Screen**:
    *   Configure the application name, support email, and developer email.
    *   Add standard scopes: `.../auth/userinfo.email`, `.../auth/userinfo.profile`, `openid`.
4.  Navigate to **Credentials** -> **Create Credentials** -> **OAuth Client ID**:
    *   Select **Web Application** as application type.
    *   Add **Authorized Javascript Origins**: `http://localhost:8080` & `http://localhost:5173`
    *   Add **Authorized Redirect URIs**: `http://localhost:8080/login/oauth2/code/google`
5.  Copy the generated **Client ID** and **Client Secret** into your `.env` file.

---

## 3.5. Configuring GitHub Developer Credentials

To enable GitHub OAuth2 login:

1.  Log in to your GitHub account and navigate to **Settings** -> **Developer Settings** -> **OAuth Apps**.
2.  Click **Register a new application** (or **New OAuth App**).
3.  Configure the details:
    *   **Application Name**: `Devify Backend`
    *   **Homepage URL**: `http://localhost:8080` (or your frontend landing client path)
    *   **Authorization callback URL**: `http://localhost:8080/login/oauth2/code/github`
4.  Click **Register Application**.
5.  Generate a new **Client Secret**.
6.  Copy the generated **Client ID** and **Client Secret** into your `.env` file under `GITHUB_CLIENT_ID` and `GITHUB_CLIENT_SECRET`.

---

## 4. Building and Running the Application

### 📋 Build & Compile
To clean compile the project and download all Maven dependencies:
```powershell
mvn clean compile
```

### 📋 Run the Application
Start the Spring Boot web application locally (the application runs on port `8080` by default):
```powershell
mvn spring-boot:run
```

### 📋 Running Automated Tests
Run unit tests, integration workflows, and API controllers slice tests:
```powershell
mvn clean test
```

---

## 5. API Endpoint Specifications

The following endpoints are exposed for client applications:

### 🌐 Direct Authentication API

#### 1. Registration
*   **Route**: `POST /users` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "name": "Alex Mercer",
      "email": "alex@example.com",
      "password": "StrongPassword123!"
    }
    ```
*   **Success Response** (HTTP 201 Created):
    ```json
    {
      "id": 1,
      "name": "Alex Mercer",
      "email": "alex@example.com",
      "role": "USER",
      "enabled": false,
      "emailVerified": false
    }
    ```

#### 2. Verify Email
*   **Route**: `GET /auth/verify?token=<VerificationToken>` (PermitAll)
*   **Success Response** (HTTP 200 OK): `"Email verified successfully"`

#### 3. Login
*   **Route**: `POST /auth/login` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "email": "alex@example.com",
      "password": "StrongPassword123!"
    }
    ```
*   **Success Response** (HTTP 200 OK):
    ```json
    {
      "accessToken": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ...",
      "refreshToken": "48b6dc42-1e96-419b-bfab-8c9e0132b49e"
    }
    ```

#### 4. Refresh Token Rotation
*   **Route**: `POST /auth/refresh` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "refreshToken": "48b6dc42-1e96-419b-bfab-8c9e0132b49e"
    }
    ```
*   **Success Response** (HTTP 200 OK): Returns a new access token and a rotated refresh token UUID.

#### 5. Logout
*   **Route**: `POST /auth/logout` (PermitAll)
*   **Request Payload**:
    ```json
    {
      "refreshToken": "48b6dc42-1e96-419b-bfab-8c9e0132b49e"
    }
    ```
*   **Success Response** (HTTP 200 OK): `"Logged out successfully"`

---

### 🌐 Social OIDC Authentication API

#### 1. OAuth2 Consent Redirection
*   **Route**: `GET /oauth2/authorization/google`
*   **Description**: Point the client browser to this endpoint. Spring Security will generate the authorization request and redirect the browser to Google's consent screen.

#### 2. Success Landing Target
*   **Landing Route**: `http://localhost:5173/oauth2/redirect?token=<JWT>&refresh_token=<UUID>`
*   **Description**: Configured in environment variables (`OAUTH2_REDIRECT_URI`). On successful authentication, the backend will perform a `302 Redirect` to this frontend page, appending the new tokens as query parameters.

---

### 🌐 Session Management API (Requires Bearer Token)

#### 1. List Active Sessions
*   **Route**: `GET /auth/sessions` (Bearer JWT required)
*   **Success Response** (HTTP 200 OK):
    ```json
    [
      {
        "id": 12,
        "createdAt": "2026-08-29T21:00:00",
        "expiresAt": "2026-09-13T21:00:00",
        "revoked": false
      }
    ]
    ```

#### 2. Revoke Device Session
*   **Route**: `POST /auth/logout-device` (Bearer JWT required)
*   **Request Payload**:
    ```json
    {
      "sessionId": 12
    }
    ```
*   **Success Response** (HTTP 200 OK): `"Session logged out successfully"`

#### 3. Remote Logout (Logout All Devices)
*   **Route**: `POST /auth/logout-all` (Bearer JWT required)
*   **Success Response** (HTTP 200 OK): `"Logged out from all devices"`
