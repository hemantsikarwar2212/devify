# 🛡️ Devify Authentication Workspace

Devify is a modular, secure, and reusable authentication starter framework built with **Spring Boot 3.4.2** and **Spring Security 6.x**. It allows developers to drop in username/password registration, email verification, session-backed token rotation, and Google/GitHub OAuth2 logins into any Spring Boot application instantly.

---

## 📂 Workspace Structure

```
devify/
 ├── docs/                          # Architecture and Usage documentation
 │    ├── beginners_guide.md        # 🔰 Concepts explained with analogies
 │    ├── hld.md                    # 📐 High-Level architecture and flows
 │    ├── lld.md                    # 📐 Class package diagrams and database schemas
 │    └── how_to_use.md             # 🚀 Setup, developer credentials, and API routes
 ├── main/
 │    └── backend/
 │         ├── devify-auth-starter/ # 📦 Reusable Spring Boot Auto-Configuration Starter
 │         └── devify-backend/      # 📦 Sample Consumer Host Application
 └── README.md                      # This landing guide
```

---

## 🚀 Quick Start Guide

### 1. Build and Publish the Starter
First, compile and install the starter library module to your local Maven repository cache:
```bash
cd main/backend/devify-auth-starter
mvn clean install
```
This runs 96 test cases verifying JWT verification, OAuth callback mapping, sliding sessions, and OpenTelemetry trace propagation.

### 2. Run the Consumer Backend App
Next, configure the `.env` settings file (refer to the [How To Use Guide](file:///d:/devify/docs/how_to_use.md)) and start the host application:
```bash
cd ../devify-backend
mvn spring-boot:run
```
This starts the web server on port `8080` with secure-by-default endpoints.

### 3. Run Consumer Integration Tests
Verify endpoint policies, dynamic public paths matching, and role permissions:
```bash
mvn clean test
```

---

## 📖 Project Documentation Index

*   **For Beginners**: If you are new to backend coding, start with the [🔰 Beginner's Guide](file:///d:/devify/docs/beginners_guide.md) to understand JWT tokens and OAuth2 flows through analogies.
*   **High-Level Design**: Refer to the [📐 High-Level Design (HLD)](file:///d:/devify/docs/hld.md) for system boundaries and data sequence diagrams.
*   **Low-Level Design**: Refer to the [📐 Low-Level Design (LLD)](file:///d:/devify/docs/lld.md) for package layouts, class specs, and database tables.
*   **API & Developer Setup**: Refer to the [🚀 Usage & Deployment Guide](file:///d:/devify/docs/how_to_use.md) for configuring Google/GitHub credentials and checking route request payloads.
