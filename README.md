# Day 1 – Design and Foundation

## 1. Problem Statement Understanding

Analysed the **OpenPath – Inclusive Learning Access Platform** problem statement to understand the challenges learners face in accessing educational resources based on language, learning level, accessibility requirements, and internet connectivity.

Identified the major requirements, including centralized resource discovery, accessibility verification, personalized filtering, structured learning paths, bookmarks, and learning progress tracking.

## 2. Major Problems and Proposed Solutions

Identified the key challenges mentioned in the problem statement and mapped them to the proposed OpenPath modules.

- **Limited Internet Connectivity:** File-size information and low-bandwidth suitability filters.
- **Language Barriers:** Language-based resource filtering.
- **Different Learning Levels:** Beginner, Intermediate, and Advanced classifications.
- **Accessibility Uncertainty:** Accessibility checklist and reviewer verification.
- **Scattered Learning Resources:** Centralized resource catalogue.
- **Unstructured Learning:** Ordered learning paths with prerequisites.
- **Lack of Progress Visibility:** Enrollment-based progress tracking and bookmarks.

## 3. Sustainable Development Goals (SDG) Alignment

Identified the project's contribution to the following UN Sustainable Development Goals:

- **SDG 4 – Quality Education:** Improving access to inclusive and organized educational resources.
- **SDG 10 – Reduced Inequalities:** Supporting learners with accessibility requirements, language barriers, and limited internet connectivity.
- **SDG 9 – Industry, Innovation and Infrastructure:** Developing a centralized digital platform for educational resource access.

## 4. System Actors and Responsibilities

Identified four actors and their responsibilities:

- **Learner:** Searches and filters resources, views details, bookmarks resources, enrolls in learning paths, and tracks progress.
- **Content Contributor:** Submits learning resources, provides metadata, completes accessibility information, and creates learning paths.
- **Content Reviewer:** Reviews submitted resources, verifies accessibility information, approves resources, or requests changes.
- **Admin:** Manages users, resources, learning paths, and platform-level settings. *(Additional implementation role.)*

## 5. System Architecture Design

Designed the overall system architecture using the following technologies:

- **Frontend:** React.js for user interfaces, role-based dashboards, and user interactions.
- **Backend:** Java Spring Boot for REST API development and business logic.
- **Database:** MySQL for storing users, resources, accessibility reviews, learning paths, enrollments, progress, and bookmarks.
- **Communication:** REST APIs using HTTP and JSON.
- **Security:** Spring Security and JWT-based authentication with role-based authorization.

## 6. System Diagrams

Prepared the initial system design diagrams to represent the platform structure and functionality.

- **System Architecture Diagram:** Represents frontend, backend, API communication, security components, and database interaction.
- **Use Case Diagram:** Represents the actions and interactions of Learner, Content Contributor, Content Reviewer, and Admin.
- **Entity Relationship (ER) Diagram:** Identifies database entities, attributes, primary keys, foreign keys, and relationships.

## 7. Database Design

Identified the following eight core database entities:

1. Users
2. Learning Resources
3. Accessibility Reviews
4. Learning Paths
5. Path Items
6. Enrollments
7. Progress
8. Bookmarks

Defined the initial database relationships to support resource submission, accessibility reviews, learning path creation, learner enrollment, progress tracking, and bookmarking.

## 8. GitHub Repository Setup

- Created and configured the project GitHub repository.
- Established the initial project structure with separate frontend and backend directories.
- Uploaded initial project-related files.
- Recorded contributions through Git commits to maintain version history and collaboration.

## 9. Day 1 Outcome

Successfully completed the initial design and foundation phase of the OpenPath project. Analysed the problem statement, identified major requirements and proposed solutions, aligned the project with relevant SDGs, defined system actors, designed the system architecture, prepared the Use Case and ER diagrams, and established 




# Day 2 – Core Implementation, API Integration, and Working Flow

## 1. User Registration, Login, and Role-Based Access

Implemented authentication and role-based access using **React**, **Spring Security**, and **JWT tokens**:

- **Registration & Login:** Users register as a **Learner** or **Content Contributor** and log in with their email and password. (Reviewer and Admin accounts are managed securely and not open for public self-registration.)
- **Role-Based Dashboards:** Each user is routed to their dedicated workspace (**Learner**, **Content Contributor**, **Content Reviewer**, or **Admin**).
- **Learner-to-Contributor Upgrade:** Existing learners can unlock Contributor features from their dashboard while keeping all existing enrollments, progress, and bookmarks.

## 2. Database Operations Through the Application

Connected the Spring Boot backend to **MySQL (`openpath_db`)** so every user action reads and writes real relational data:

- Persisted data across normalized tables (`users`, `user_roles`, `learning_resources`, `accessibility_reviews`, `learning_paths`, `path_items`, `enrollments`, `progress`, `bookmarks`, `resource_view_events`, `notifications`, `audit_logs`, and `platform_settings`).
- Populated multilingual sample data (**English, Telugu, Hindi, Tamil, and Kannada**), step-by-step technical courses (**HTML5, CSS3, JavaScript, Core Java, and Spring Boot**), pending submissions, and changes-requested records.

## 3. Working Frontend Forms and Dashboards

Built responsive React pages and forms connected directly to backend REST APIs:

- **Login & Register Pages:** Validates input fields and opens role-specific dashboards.
- **Learner Dashboard & Discovery:** Supports preferred language and internet connectivity (**Low, Moderate, or High**), filtering, bookmarking, learning-path enrollment, and lesson completion tracking.
- **Contributor Studio:** Provides resource submission forms with a 5-point accessibility checklist, resubmission after reviewer feedback, and an ordered learning-path builder.
- **Reviewer Dashboard & Reports:** Displays **Pending Review Queue**, **Changes Suggested**, and **Accepted / Approved** tabs with language filtering, checklist verification, review comments, and accessibility/SDG reports.
- **Admin Dashboard:** Manages user accounts, roles, resource/path moderation, platform settings, and audit logs.

## 4. API Endpoints – Use and Features

### A. Core API Endpoints Specified in Problem Statement (Section G)

| Method & Endpoint | Allowed Role | Use (Purpose) | Key Features & Status Codes |
| :--- | :--- | :--- | :--- |
| `POST /api/resources` | Contributor | Submit a new learning resource. | Validates URL, file size, and accessibility checklist; saves as `PENDING_REVIEW` (`201`, `400`). |
| `GET /api/resources?language=te&lowBandwidth=true&page=0` | Public / Authenticated | Search and discover approved courses. | Filters by language, topic, level, format, duration, and Low/Moderate/High connectivity (`200`, `400`). |
| `PATCH /api/resources/{id}/review` | Reviewer | Approve or request changes on a resource. | Updates checklist & status, records review decision, and notifies contributor (`200`, `403`). |
| `POST /api/learning-paths` | Contributor | Create an ordered learning path. | Saves sequence steps and blocks circular prerequisites (`201`, `400`, `422`). |
| `POST /api/learning-paths/{id}/enroll` | Learner | Enroll in a learning path. | Initializes per-lesson progress records and prevents duplicate enrollment (`201`, `409`). |
| `PATCH /api/enrollments/{id}/progress/{itemId}` | Enrolled Learner | Mark a learning step completed. | Verifies learner ownership and prerequisite completion order (`200`, `403`, `404`). |
| `POST /api/resources/{id}/bookmarks` | Learner | Bookmark a resource for later. | Saves personal bookmark and blocks duplicates (`201`, `409`). |
| `GET /api/reports/accessibility` | Reviewer | View accessibility & SDG analytics. | Summarizes approved coverage by language, format, low-bandwidth, and completions (`200`, `403`, `401`). |

### B. Additional API Endpoints Used in OpenPath

#### Auth, Profile & Role Upgrade
| Method & Endpoint | Allowed Role | Use & Features |
| :--- | :--- | :--- |
| `POST /api/auth/register` | Public | Registers a Learner or Contributor account (`201`). |
| `POST /api/auth/login` | Public | Authenticates credentials and returns a JWT token + user roles (`200`). |
| `GET /api/users/me` | Authenticated | Fetches the logged-in user's profile, roles, and preferences (`200`). |
| `PATCH /api/users/me/preferences` | Authenticated | Updates preferred language, connectivity mode, and study reminders (`200`). |
| `POST /api/users/me/become-contributor` | Learner | Upgrades a Learner to also hold Contributor permissions (`200`, `409`). |

#### Discovery, Review Queue, Bookmarks, Paths & Notifications
| Method & Endpoint | Allowed Role | Use & Features |
| :--- | :--- | :--- |
| `GET /api/resources/{id}` | Authenticated | Returns full resource metadata and records a view event (`200`, `404`). |
| `PUT /api/resources/{id}` | Contributor | Edits and resubmits a resource after reviewer feedback (`200`). |
| `GET /api/resources/mine` | Contributor | Lists all submissions created by the logged-in Contributor (`200`). |
| `GET /api/reviews/pending` | Reviewer | Lists resources waiting in the `PENDING_REVIEW` queue (`200`). |
| `GET /api/reviews` | Reviewer | Lists submissions filtered by status (`PENDING_REVIEW`, `CHANGES_REQUESTED`, `APPROVED`) and language (`200`). |
| `GET /api/bookmarks/mine` | Learner | Lists all resources bookmarked by the Learner (`200`). |
| `DELETE /api/resources/{id}/bookmarks` | Learner | Removes a resource from the Learner's bookmarks (`200`). |
| `GET /api/learning-paths` | Authenticated | Lists all `PUBLISHED` learning paths (`200`). |
| `GET /api/learning-paths/mine` | Contributor | Lists learning paths created by the Contributor (`200`). |
| `GET /api/learning-paths/{id}` | Authenticated | Returns ordered steps, prerequisites, and items inside a path (`200`). |
| `GET /api/enrollments/mine` | Learner | Lists the Learner's active/completed enrollments and step progress (`200`). |
| `GET /api/reports/accessibility/export` | Reviewer | Downloads the accessibility and platform metrics report as CSV (`200`). |
| `GET /api/notifications` & `PATCH /api/notifications/{id}/read` | Authenticated | Lists in-app review alerts and marks them as read (`200`). |

#### Admin Control Center
| Method & Endpoint | Allowed Role | Use & Features |
| :--- | :--- | :--- |
| `GET /api/admin/reports/overview` | Admin | Displays platform-wide user, resource, path, and activity counts (`200`). |
| `GET /api/admin/users` | Admin | Lists all registered users and their active/role state (`200`). |
| `PATCH /api/admin/users/{id}/status` | Admin | Activates or deactivates a user account (`200`). |
| `PATCH /api/admin/users/{id}/role` & `PUT /api/admin/users/{id}/roles` | Admin | Assigns primary role or multiple roles (e.g., Learner + Contributor / Reviewer) (`200`). |
| `GET /api/admin/resources` & `PATCH /api/admin/resources/{id}/status` | Admin | Views all resources and archives or restores content (`200`). |
| `GET /api/admin/learning-paths` & `PATCH /api/admin/learning-paths/{id}/status` | Admin | Views all learning paths and publishes or archives them (`200`). |
| `GET /api/admin/settings` & `PUT /api/admin/settings` | Admin | Reads and updates platform configuration rules such as bandwidth thresholds (`200`). |
| `GET /api/admin/audit-logs` | Admin | Inspects security and moderation audit history across the platform (`200`). |

## 5. How the Application Works (End-to-End Flow)

1. **Contributor Submits a Resource:** A Contributor (or upgraded Learner) fills in resource details, external link, file size, and the 5-item accessibility checklist. The backend saves it in MySQL as **`PENDING_REVIEW`**.
2. **Reviewer Verifies Accessibility:** A Reviewer opens the **Pending Review Queue**, filters by language, inspects the checklist, and either **Requests Changes (`CHANGES_REQUESTED`)** with comments (sending an in-app alert so the Contributor can fix and resubmit) or **Approves & Publishes (`APPROVED`)**.
3. **Contributor Organizes Learning Paths:** Contributors link approved resources into ordered steps with prerequisites (for example: *HTML5 → CSS3 → JavaScript → Core Java → Spring Boot*).
4. **Learner Discovers & Completes Lessons:** A Learner sets their **Connectivity** mode (`Low`, `Moderate`, or `High`) and **Language**, bookmarks materials, enrolls in a path, and marks steps completed in order.
5. **Reports & Admin Oversight:** Reviewers view and export accessibility/SDG coverage metrics, while the Admin manages user accounts, multi-roles, content moderation, and audit logs.

## 6. Input Validation and Error Handling

Implemented validation and standardized JSON errors across frontend and backend:

- **Validation (`400`):** Rejects empty titles, negative durations, invalid URLs, or bad query filters with field-level messages.
- **Security (`401` / `403`):** Blocks unauthenticated calls (`401`) and wrong-role actions (`403`), and ensures learners can update only their own enrollment progress.
- **Business Rules (`404` / `409` / `422`):** Handles missing records (`404`), duplicate enrollments/bookmarks/registrations (`409`), and circular learning-path prerequisites (`422`).

## 7. Verification and Git Progress

- Verified backend unit and integration tests (`mvn test`), frontend production build (`npm run build`), and Postman API requests against the live Spring Boot server and MySQL database.
- Saved development progress through incremental Git commits covering database schema updates, REST APIs, React dashboards, and verification fixes.

## 8. Day 2 Outcome

Completed a fully integrated, database-driven application connecting React forms and dashboards with Spring Boot REST APIs and MySQL, covering authentication, role-based access, validation, error handling, and end-to-end live workflows.the GitHub repository.




# Day 3 – Final Integration, Analytics, Documentation, and Demonstration

## 1. Working Java Spring Boot Backend and React Frontend

Finalized and verified the complete full-stack **OpenPath – Inclusive Learning Access Platform**:

- **Backend (`backend/`):** Built with **Java 21**, **Spring Boot 3.4.5**, **Spring Web**, **Spring Data JPA**, **Hibernate**, **Spring Security**, **JWT (`jjwt`)**, and **Bean Validation** running on port `8080` (`http://localhost:8080`).
- **Frontend (`frontend/`):** Built with **React 18**, **React Router 6**, **Axios**, **Bootstrap 5**, and **Recharts** running via Vite on port `5173` (`http://localhost:5173`), featuring an emerald-green theme, responsive mobile/desktop layout, and Vite `/api` proxying to Spring Boot.
- **Verification:** Passed backend automated tests (`mvn test` – `6/6` tests passing across `LearningPathCycleTest` and `OpenPathIntegrationTest`) and clean Vite production bundling (`npm run build`).

## 2. MySQL Database with Relationships and Constraints

Configured and populated the normalized **MySQL 8.0 (`openpath_db`)** schema (`database/schema.sql`) with primary keys, foreign keys, unique constraints, and performance indexes:

- **13 Normalized Tables:** `users`, `user_roles`, `learning_resources`, `accessibility_reviews`, `learning_paths`, `path_items`, `enrollments`, `progress`, `bookmarks`, `resource_view_events`, `notifications`, `audit_logs`, and `platform_settings`.
- **Integrity Rules Enforced:** Unique user emails (`uk_users_email`), one review record per resource (`uk_review_resource`), unique path step ordering (`uk_path_sequence`), role-junction mapping (`user_roles`), `NULL` file sizes preserved as `"Unknown"` instead of estimating, and cascading/restricted foreign keys (`ON DELETE CASCADE` / `RESTRICT`).

## 3. Authentication and Role-Based Authorization

Implemented stateless **JWT authentication** (`JwtService`, `JwtAuthenticationFilter`) and method/route-level **Role-Based Access Control (RBAC)** across four dedicated dashboards:

- **Public Registration (`POST /api/auth/register`):** Allows users to register as **Learner** or **Content Contributor** (Reviewer and Admin self-registration is blocked for security governance).
- **Dedicated Role Dashboards (`ProtectedRoute` & `@PreAuthorize`):**
  - **Learner (`/learner/dashboard`):** Resource discovery, connectivity filtering (`LOW`, `MODERATE`, `HIGH`), bookmarks, learning-path enrollment, sequential progress tracking, and one-click **Become a Contributor** upgrade (`POST /api/users/me/become-contributor`).
  - **Content Contributor (`/contributor/dashboard`):** Resource submission (`/contributor/submit`), resubmission on reviewer feedback, and ordered Learning Path Builder (`/contributor/paths/new`).
  - **Content Reviewer (`/reviewer/dashboard`):** Multilingual review workspace with tabs for *Pending Review Queue*, *Changes Suggested*, and *Accepted / Approved*, checklist auditing, comments, and SDG/Accessibility Reports (`/reviewer/reports`).
  - **Admin (`/admin/dashboard`):** Account activation/deactivation, primary & multi-role assignment, resource/path moderation, bandwidth settings, and audit logs.

## 4. Complete Primary Business Workflows

Delivered and verified end-to-end database-backed user journeys:

1. **Content Publication Workflow:** Contributor submits resource + 5-item accessibility checklist (`PENDING_REVIEW`) → Reviewer inspects queue by language and either requests changes with comments (`CHANGES_REQUESTED`, triggering contributor alerts) or approves (`APPROVED`) → Resource becomes searchable to Learners with verified accessibility badges.
2. **Guided Learning Workflow:** Contributor builds an ordered Learning Path with prerequisites (protected by DFS cycle detection) → Learner enrolls → Learner completes steps in prerequisite order while tracking live progress percentage and bookmarks.

## 5. Input Validation and Exception Handling

Implemented structured validation and error handling across frontend forms and `GlobalExceptionHandler`:

- **400 Bad Request:** Field-level validation errors (`fieldErrors`) for invalid URLs, missing titles, negative durations, or invalid filter enums.
- **401 Unauthorized / 403 Forbidden:** Blocks unauthenticated API calls, wrong-role actions, and progress updates by non-enrolled learners.
- **404 Not Found / 409 Conflict / 422 Unprocessable Entity:** Handles missing records (`404`), duplicate registrations/enrollments/bookmarks (`409`), missing review comments when requesting changes (`422`), and circular learning-path prerequisites (`422`).

## 6. Reports and Dashboards Based on Actual Application Records

Built live analytics backed directly by MySQL records (`ReportService` + `AdminService` + `AccessibilityReportsPage`):

- **SDG 4 & SDG 10 Accessibility Report (`GET /api/reports/accessibility` & `/export`):** Displays approved resource counts by language and format, verified accessibility percentage, low-bandwidth coverage, resource views (`resource_view_events`), path enrollments, and step completions—with one-click CSV export.
- **Honest Measurement Separation:** Distinguishes discovery views from path enrollments and completed lessons, and clearly labels accessibility as *Self-Reported* until verified by a Reviewer.
- **Admin Operational Dashboard (`GET /api/admin/reports/overview` & `/audit-logs`):** Tracks total users, resource statuses, published paths, and platform audit records.

## 7. Project Architecture, Setup Instructions, API Documentation & Test Credentials

### Logical Architecture
`React UI (5173) + Axios` → `Vite /api Proxy` → `Spring Security + JWT` → `REST Controllers + DTO Validation` → `Service Layer` → `Spring Data JPA / Hibernate` → `MySQL 8.0 (openpath_db)`

### Setup & Run Instructions
1. **Database (MySQL 8.0 on port `3306`):**
   - Configure `.env` (see `.env.example`) with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET`.
   - Import schema and seed data:
     ```bash
     mysql -u root -p < database/schema.sql
     mysql -u root -p < database/seed.sql
     ```
2. **Backend (Spring Boot on port `8080`):**
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. **Frontend (React + Vite on port `5173`):**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open **`http://localhost:5173`** in your browser.

### API Documentation & Postman Collection
- **OpenAPI / Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Postman Collection:** `postman/OpenPath.postman_collection.json` (50 requests organized into **Problem Statement Section G Core APIs** and **Additional Supporting APIs**, covering positive and negative `400`/`401`/`403`/`404`/`409`/`422` test cases).

### Seeded Test Credentials
Password for all demo accounts: **`OpenPath@123`**

| Role | Email | Dashboard Route |
| :--- | :--- | :--- |
| **Learner** | `learner@openpath.org` | `/learner/dashboard` |
| **Content Contributor** | `contributor@openpath.org` | `/contributor/dashboard` |
| **Content Reviewer** | `reviewer@openpath.org` | `/reviewer/dashboard` |
| **Admin** | `admin@openpath.org` | `/admin/dashboard` |

## 8. Final Demonstration with Test Data

Prepared rich seed and demonstration data (`database/seed.sql`) covering:
- **Multilingual Catalogue:** Approved, pending-review, and changes-requested resources across **English (`en`), Telugu (`te`), Hindi (`hi`), Tamil (`ta`), and Kannada (`kn`)**.
- **Technical Learning Path:** Ordered 5-step developer path (**HTML5 → CSS3 → JavaScript → Core Java → Spring Boot & MySQL**) demonstrating sequential prerequisites and completion tracking.
- **Reviewer Queue & Feedback:** Over 10 pending multilingual items ready for live approval/rejection plus pre-seeded `CHANGES_REQUESTED` records with reviewer feedback for live resubmission demos.

## 9. Day 3 Outcome

Completed the full-stack implementation, database constraints, security enforcement, validation/error handling, analytics reporting, Swagger/Postman documentation, README setup guide, and final demonstration with comprehensive test data—satisfying all OpenPath project deliverables.

## Project Design Diagrams

[Click here to view or download the Project Design Diagrams (DOCX)](Images.docx)
