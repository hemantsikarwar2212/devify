# 🔰 Beginner's Guide to Devify Authentication

Welcome to Devify! If you are new to backend development, security, or Spring Boot, this guide will walk you through the core concepts of this project in a simple, friendly way.

---

## 🧭 What is Devify?

Imagine you are building a new website. Before users can do anything, you need to build:
1.  A registration form (Sign Up).
2.  A verification email to make sure they entered a real email address.
3.  A login form (Sign In).
4.  A way to change passwords or reset them if forgotten.
5.  Social login buttons (like "Sign in with Google" or "Sign in with GitHub").

Building all of this securely takes a lot of time and code. **Devify** solves this! 

Devify is a **reusable authentication starter**. This means it is a packaged Java library. Instead of writing authentication code, you simply add the Devify dependency to your Spring Boot project, configure a few lines in your settings file, and all of these login features will work instantly!

---

## 🧩 Key Architecture Concepts Made Simple

Devify is split into two modules:
*   **`devify-auth-starter` (The Engine)**: This contains the core code, models, controllers, and database entities. It compiles into a standard `.jar` library.
*   **`devify-backend` (The Application)**: This is a sample host app. It imports the engine as a dependency. It represents your application where you write your own business logic (like selling products, blogging, etc.).

### ⚙️ What is a "Spring Boot Starter"?
Spring Boot has a feature called **Auto-Configuration**. When your application starts, Spring searches the libraries on its classpath. 
When it finds Devify, it automatically registers all Devify controllers (routes like `/auth/login`), imports its database entities (like users and sessions), and sets up its security filter chains. You do not need to copy a single file to make it work!

---

## 🔒 Authentication Concepts Explained

### 🎫 1. Access Tokens (JWT)
*   **What it stands for**: JSON Web Token.
*   **Analogy**: Think of a JWT like a **Movie Ticket**. When you buy a ticket, the cinema signs it with a secret key. When you enter the screen, the ticket collector does not call the box office or search database archives; they simply look at the signature on your ticket. If the signature is valid, you get in!
*   **How it works**: When a user logs in, Devify signs a JWT using a secret key (`devify.jwt.secret`) and hands it to the client. The client sends this ticket in the `Authorization: Bearer <token>` header on every request. It expires quickly (e.g., 15 minutes) for security.

### 🔑 2. Refresh Tokens & Sliding Sessions
*   **Analogy**: If your Movie Ticket (Access Token) expires after 15 minutes, you don't want to make the user enter their username and password again. That would be a terrible user experience! Instead, the server also gives you a **VIP Ticket Exchange Pass** (Refresh Token).
*   **How it works**: Before the access token expires, the client sends the refresh token to `/auth/refresh`. The server checks the database to make sure this exchange pass has not been stolen or revoked. If valid, the server revokes the old pass, and issues a brand-new access token and a brand-new refresh token.

### 🤝 3. OAuth2 & OIDC (Social Login)
*   **What it stands for**: Open Authorization & OpenID Connect.
*   **Analogy**: Imagine checking into a hotel and instead of showing your ID and filling out forms, you show them your verified Google profile card.
*   **How it works**: When you click "Login with Google", the browser redirects to Google's secure login screen. Once you log in there, Google sends a verified identity card (ID Token) back to Devify. Devify reads your name and email from it, registers you in the database if you're new, and signs a Devify Access Token to log you in.

### 👤 4. The Profile Endpoint (`/auth/me`): "Who Am I?"
*   **Analogy**: Once inside a building with your badge, you can stop at any info desk and ask: *"What are my account details?"*
*   **How it works**: Your frontend (React, Vue, iOS) presents your Access Token to `GET /auth/me`. The server reads the identity from the token and returns your full profile (name, email, role, and verification status) so your app can display *"Welcome, Jane!"* and customize the UI.

### 🔐 5. Changing Passwords & Remote Logout
*   **Analogy**: Changing the front door lock and throwing away all old physical keys.
*   **How it works**: When an authenticated user calls `POST /auth/change-password` with their old and new password, Devify verifies their old password, securely hashes the new one, and **automatically revokes every active refresh token session** across all laptops, phones, and tablets. If an attacker had an open session somewhere, they are instantly locked out and forced to log in with the new password!

### 🌐 6. CORS (Cross-Origin Resource Sharing)
*   **Analogy**: Security guards at the border deciding which foreign delivery trucks are allowed inside.
*   **How it works**: Modern web development separates the frontend (`http://localhost:5173` running Vite/React) from the backend (`http://localhost:8080`). Browsers block cross-domain requests by default. Devify automatically allows standard frontend development servers (`5173`, `3000`, etc.) with full credentials support so you never get stuck on `CORS header missing` errors.

---

## 🛡️ Anti-Hijack & Security Policies

### 🔗 1. Account Linking Policy
What happens if someone registers locally with `alex@example.com` but hasn't verified their email, and then logs in using Google with the same email?
*   If we link them immediately, a hacker could register a local account with your email address, wait for you to log in via Google, and gain access to your account!
*   To prevent this, Devify uses a **hijack protection rule**: we only link a social login (Google/GitHub) to a local account if the local account's email has already been **verified** by email confirmation. If not, the login is blocked.

### 🍪 2. Transient Cookie Delivery (Solution A)
*   Historically, social logins redirected users to the frontend with tokens in the URL parameters: `http://frontend/redirect?token=JWT`.
*   This is dangerous! URLs get saved in browser history, bookmarked, and leaked in server referer logs.
*   Devify uses **Solution A**: on successful social login, tokens are written into temporary, secure cookies (`access_token` and `refresh_token`) that last for only 60 seconds. The browser is redirected cleanly to `http://frontend/redirect` without URL parameters. The frontend app extracts the tokens from the transient cookies, stores them in memory, and discards/deletes the cookies immediately.

---

## 🚀 How to Add Devify to Your Project

### 1. Declare the Dependency
Add the starter to your Maven project's `pom.xml`:
```xml
<dependency>
    <groupId>io.github.hemantsikarwar2212</groupId>
    <artifactId>devify-auth-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

### 2. Configure Settings
Add credentials and public overrides to your `application.properties`:
```properties
# JWT Key (must be 32 characters or longer)
devify.jwt.secret=mySuperStrongSecretKeyAtLeast32BytesLong!

# Public Paths (Unlock specific endpoints from secure-by-default rules)
devify.security.public-paths=/api/public/**
```

### 3. Run and Enjoy!
Start your Spring Boot app. Any endpoint not starting with `/auth/` or not matched in `devify.security.public-paths` will automatically require authentication, ensuring your application is **secure by default**!
