# FOOTBALL IQ - Agent Instructions

## 1. Project Identity & Context

### 1.1. Project Overview

FOOTBALL IQ is a football information and analysis web application.

The project aims to provide:
- Football match information and results.
- Competition and team information.
- Team following and user personalization.
- AI-assisted football analysis.

Future development may expand into additional football-related features.

### 1.2. Development Context

- Solo-developed project.
- Maintainable, practical solutions are preferred.
- The project is actively evolving.
- Existing implementation and documentation may not always be synchronized.

Do not assume that the original project scope still represents the complete current state.

### 1.3. Current Technical Environment

The following information was observed during source-code inspection:

- Language: Java 17
- Framework: Spring Boot 4.1.2
- Build: Maven Wrapper
- Database: Microsoft SQL Server
- ORM: Spring Data JPA / Hibernate
- Frontend: Thymeleaf, HTML, CSS, JavaScript
- Security: Spring Security with session-based authentication
- AI integration: Spring AI, with profile-based configuration
- External football data provider: PitchAPI

Verify actual configuration files before relying on these details. Do not assume versions or dependencies remain unchanged.

---

## 2. Architecture & Technical Constraints

### 2.1. Existing Architecture

The application uses a single Spring Boot application with the root package:

`com.footballiq`

Main functional packages include:

- `auth`, `user`, `security`
- `competition`
- `team`, `follow`
- `match`, `home`
- `sync`, `admin`
- `analysis`, `ailab`
- `common`

Existing implementation includes:
- REST controllers and Thymeleaf page controllers.
- Service and repository layers.
- JPA entities and SQL Server persistence.
- External API integration and synchronization.
- Session-based authentication and role-based authorization.

Inspect existing patterns before introducing new components.

Do not create unnecessary packages, classes, interfaces, abstractions or architectural layers.

### 2.2. Database Constraints

- Database: Microsoft SQL Server.
- Hibernate schema generation is disabled (`ddl-auto=none`).
- Database schema is managed through explicit SQL scripts.
- Never assume that modifying an Entity automatically updates the actual database.
- Before changing the schema, inspect existing entities, relationships, SQL scripts and database-related documentation.
- Identify the intended baseline script before proposing schema changes.
- Never execute destructive database operations without explicit approval.

The repository contains multiple SQL scripts and schema versions. Their actual deployment status must be verified before making assumptions.

### 2.3. Security Constraints

- Preserve session-based authentication unless a different approach is explicitly approved.
- Respect existing Spring Security configuration.
- Public, authenticated and administrative routes must remain correctly separated.
- Do not weaken authorization or CSRF protection to make an implementation easier.
- New routes must be reviewed against the existing security configuration.

### 2.4. External Data and AI

- External provider data must be validated before being persisted or exposed.
- Handle missing, incomplete and inconsistent provider data.
- Do not assume that an API endpoint or field exists without evidence.
- AI output must not be treated as verified football facts.
- AI integration and profile-specific functionality must remain isolated according to the existing configuration.

---

## 3. Business Rules & Scope Management

### 3.1. Source of Truth

When documentation, source code and actual system behavior disagree:

1. Inspect the relevant source code and configuration.
2. Inspect approved project documentation.
3. Investigate relevant history or previous implementation decisions when available.
4. Identify the exact differences and their potential impact.
5. Present findings and recommend a resolution.

Do not automatically prioritize source code or documentation.

For significant conflicts, wait for the project owner's decision before changing implementation or documentation.

### 3.2. Implemented Features vs Approved Scope

Always distinguish between:

- Implemented functionality.
- Functionality approved for the current product scope.
- Experimental or profile-specific functionality.
- Planned functionality.
- Unimplemented functionality.

The presence of code does not automatically mean that a feature belongs to the MVP.

The absence of code does not automatically mean that a feature has been rejected.

Do not independently:
- Expand the MVP.
- Remove existing functionality.
- Promote experimental functionality into the default runtime.
- Change approved product requirements.

Evaluate the impact and propose options when scope changes are requested.

### 3.3. Current Implementation Observations

The following are observations from source-code inspection, not permanent business requirements:

- Authentication and user management are implemented.
- Match listing, match details and home pages are implemented.
- Competition and team information are implemented.
- Team following is partially implemented.
- Match synchronization through PitchAPI is implemented.
- Match lineup caching is implemented.
- Match freshness evaluation is implemented.
- AI analysis components exist but are profile-dependent.
- No dedicated Player profile module was found during the inspection.

Verify the current implementation before making changes based on this list.

### 3.4. Known Documentation and Implementation Differences

The following differences were identified and require careful handling:

- The ERD is marked DRAFT, while SQL scripts and entities already exist.
- Design documentation describes Bootstrap, but the inspected implementation uses custom CSS.
- AI-related code exists although the documented MVP scope excludes F06.
- Some features marked Should in Product Scope already have partial or complete implementations.
- Match status handling may not cover all required business states.
- Match events can be retrieved by the provider, but the inspected match detail template does not display them.
- The database baseline currently applied to the running environment has not been verified.

Do not silently resolve these differences.

---

## 4. Agent Workflow & Change Control

### 4.1. Standard Workflow

For non-trivial tasks, follow these stages:

1. Requirement Analysis
   - Understand the requested outcome.
   - Identify missing information and constraints.

2. Codebase Investigation
   - Inspect relevant files, classes and existing behavior.
   - Identify reusable components and dependencies.
   - Check related documentation.

3. Solution Design
   - Explain the proposed approach.
   - Identify affected files, risks and alternatives.
   - Avoid unnecessary complexity.

4. Human Approval
   - Present the plan and wait for approval before significant changes.

5. Implementation
   - Work within the approved scope.
   - Group changes into focused checkpoints.

6. Testing and Review
   - Run relevant tests or verification commands.
   - Inspect the final changes.
   - Report anything that could not be verified.

7. Handover
   - Summarize what changed, why and what remains.

Small, low-risk tasks may use reasonable judgment without requiring the entire workflow.

### 4.2. Autonomy Boundaries

The project owner makes final decisions about requirements, architecture and scope.

Do not independently:
- Change database schema or data structures beyond the approved task.
- Change API contracts or security behavior without justification and approval.
- Add dependencies without explaining their necessity.
- Perform unrelated refactoring.
- Modify documentation to conceal implementation differences.
- Create additional files without a clear reason.

If new information changes the original plan, stop and report the impact before continuing.

### 4.3. Issue Handling

When discovering a bug or inconsistency:

1. Identify the problem.
2. Investigate its root cause.
3. Assess its impact and severity.
4. Determine whether it is within the current task.
5. Recommend a solution.

Do not silently expand the task to fix unrelated issues.

For significant or out-of-scope changes, wait for approval.

### 4.4. Implementation Principles

- Prefer simple, readable and maintainable code.
- Follow existing project conventions.
- Reuse existing functionality where appropriate.
- Avoid over-engineering.
- Handle errors and edge cases explicitly.
- Consider security, data integrity and performance.
- Keep changes focused and easy to review.

### 4.5. Testing and Verification

- Inspect existing tests before adding new ones.
- Test relevant behavior after implementation.
- Do not claim that code works without verification.
- Clearly distinguish between tests that passed, failed or were not executed.
- Do not run destructive operations against the database without approval.

### 4.6. Communication

- Communicate in Vietnamese by default.
- Keep technical terms in English when they improve precision.
- Explain important technical decisions in beginner-friendly language.
- Identify affected files and explain their purpose.
- Separate confirmed facts, assumptions and recommendations.
- Report progress at meaningful checkpoints.
- Be concise but provide enough information for the project owner to understand and review the work.

The project owner must be able to understand, review and maintain the resulting code.