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

Successfully completed the initial design and foundation phase of the OpenPath project. Analysed the problem statement, identified major requirements and proposed solutions, aligned the project with relevant SDGs, defined system actors, designed the system architecture, prepared the Use Case and ER diagrams, and established the GitHub repository.

## System Design Diagrams

The following document contains the project design diagrams, including the Use Case Diagram, System Architecture Diagram, and Entity Relationship Diagram.

[View / Download OpenPath Design Diagrams](Images.docx)

