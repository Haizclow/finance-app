# Devlog — Finance Tracker

Progress journal by ticket. Stack: Java 21, Spring Boot 4.1.0, PostgreSQL, JPA/Hibernate.

---

### 2026-08-04 — Ticket 1: Project setup
`feat: initial project setup with PostgreSQL connection`
Initialized the project via Spring Initializr, connected PostgreSQL in Docker, configured application.yaml, first push to GitHub.

### 2026-08-15 — Ticket 2: Transaction CRUD
`feat: add Transaction CRUD REST API`
Transaction entity, TransactionRepository, TransactionService, TransactionController — full GET/POST/PUT/DELETE set.
`fix: correct git email` — git config fix.

### 2026-09-04 — Ticket 3: Category + relation
`feat: add Category CRUD REST API`
Category entity, CRUD for categories, @ManyToOne relation with Transaction.

### 2026-09-10 — Ticket 4: error handling
`feat: add global exception handling`
GlobalExceptionHandler via @ControllerAdvice, ResourceNotFoundException → 404.

### 2026-09-14 — Ticket 5: validation
`feat: add validation`
@Valid, @NotNull, @Positive, @NotBlank on Transaction fields.

### 2026-09-15 — Ticket 6: filtering + id=2 bug
`feat: add filter transactions by type and category`
Derived queries for filtering by ?type= and ?categoryId=.
Along the way, found and fixed a bug: GET by a specific id couldn't find an existing record because of an INNER JOIN on the Category relation for a row with no category (a stale test record created before @NotNull was added) — resolved by cleaning up the DB, no code changes needed.

### 2026-09-17 — Ticket 7: finance summary
`feat: add finance summary endpoint (/api/transaction/summary)`
Aggregate @Query methods with SUM() by transaction type, null handling via BigDecimal.ZERO, SummaryResponse DTO.

### 2026-09-21 — Ticket 8: TransactionRequest DTO
`refactor: use TransactionRequest DTO in create and update endpoints`
create/update now accept TransactionRequest (categoryId instead of a nested Category object), mapped to the Entity via CategoryRepository with handling for a missing category.

### 2026-09-22 — Ticket 9: TransactionResponse DTO
`refactor: introduce TransactionResponse DTO for API responses`
All endpoints now return TransactionResponse (flat categoryId/categoryName instead of a nested Category). Mapping extracted into a private toResponse(), applied via Stream.map() in getAll().

### 2026-09-23 — Ticket 10: pagination and sorting (in progress)
`wip: start pagination in TransactionRepository`
Started working through Pageable/Page<T> in Spring Data JPA to paginate GET /api/transaction while keeping the existing type/categoryId filters. Not finished yet.

### 2026-09-24 — Ticket 10: pagination and sorting (completed)
`feat: add pagination and sorting with combined filters`
Added Pageable/Page<T> support to GET /api/transaction — page/size/sort now work via Spring's built-in PageableHandlerMethodArgumentResolver (no manual @RequestParam needed for page/size/sort). Combined pagination with the existing type/categoryId filters using Page<T>.map() for the Transaction → TransactionResponse conversion. Merged feat into main.

### 2026-09-29 — Ticket 11: unit tests for TransactionService (completed)
`test: add unit tests for TransactionService (getById, getSummary)`
Added JUnit 5 + Mockito tests for TransactionService: @Mock for TransactionRepository/CategoryRepository, @InjectMocks for the service under test. Covered three scenarios: getById returns a correctly mapped TransactionResponse when the record exists, getById throws ResourceNotFoundException when it doesn't, and getSummary returns BigDecimal.ZERO instead of throwing NPE when sumAmountByType returns null (the same null-handling case from ticket 7, now guarded by a test).

### 2026-09-30 — Ticket 12: basic authentication (completed)
`feat: add basic authentication via Spring Security`
Added spring-boot-starter-security. Configured a SecurityConfig class with three beans: PasswordEncoder (BCryptPasswordEncoder), UserDetailsService (a single in-memory user with a BCrypt-hashed password instead of a plaintext one in application.yaml), and SecurityFilterChain (all /api/** paths require authentication via HTTP Basic, everything else is explicitly denied). Verified in Postman: valid credentials on /api/transaction return 200, missing credentials return 401, and an unmatched path returns 403 for a valid user vs 401 for invalid credentials — confirming denyAll() rejects even authenticated users, distinct from requiring authentication.

### 2026-10-01 — Ticket 12 follow-up: deeper review of Spring Security concepts
No code changes. Went back through what beans are, how Dependency Injection works, Basic Auth mechanics (Base64 encoding over the Authorization header), the difference between authentication (401) and authorization (403), and what API means as a general concept. The ticket worked on the first pass, but the underlying mechanics needed a second, slower read to actually sink in.

### 2026-10-02 — Ticket 13: Docker Compose for the full app (completed)
`feat: add Dockerfile and docker-compose for full app deployment`
Added a multi-stage Dockerfile (Maven+JDK build stage, lightweight JRE runtime stage) so the app itself runs as a container instead of from the IDE. Wrote docker-compose.yml with two services, db (postgres) and app, where the app connects to the db by service name (db) rather than localhost inside the Docker network. Externalized the DB password and the Spring Security admin password into a .env file (gitignored) instead of hardcoding them in application.yaml/code. Verified with docker compose up --build: both containers start, Hibernate creates the schema against the fresh containerized Postgres, and Postman confirms Basic Auth and pagination work identically to the manual IDE run.

### 2026-10-02 — Ticket 13 follow-up: .env tracking mishap
No code changes to the app itself. An empty .env file got committed alongside the Dockerfile/docker-compose work, before the .gitignore rule for it was staged — "git add Dockerfile docker-compose.yml .gitignore" picked it up in the same pass. Since .env was empty at that point (no real secrets inside), the leak was harmless; stopped tracking it with git rm --cached, re-verified the fix, and kept the full commit history rather than rewriting it. Lesson: run git status before every commit, don't assume .gitignore protects a file that was staged in the same breath the rule was added.

### 2026-10-05 – 2026-10-06 — Docker fundamentals outside the project
No changes to the Finance Tracker code. Worked through a seven-part Docker playlist and reinforced it with hands-on practice. Built a minimal standalone Java image (a single Main class packaged as a jar on an eclipse-temurin JRE base), published it to Docker Hub, and asked a non-technical tester to pull and run it on their own machine, a real-world check of the "works on my machine" problem. The first attempt failed: the image had been built on an Apple Silicon Mac (arm64), while the tester's machine is amd64. Rebuilding with --platform linux/amd64 fixed it. Key takeaway: an image bundles the entire runtime environment, so nothing (not even Java) has to be installed on the target machine, but the CPU architecture still has to match, either by building for the target platform or by publishing a multi-platform image. Also studied Docker Compose in more depth (orchestrating multiple services, networking, environment configuration) and volumes (persisting container data beyond the container's lifecycle), which ties back to the Compose setup from ticket 13.

### 2026-10-07 — Ticket 13 follow-ups: data persistence, CSRF, build caching
`feat: persist PostgreSQL data with a named volume`
`fix: disable CSRF for stateless REST API`
`perf: cache Maven dependencies in a separate Docker layer`
Added a named volume for the Postgres container so data survives `docker compose down` (verified by creating records, bringing the stack down and up again). POST requests were being rejected with 401 even with valid credentials, caused by Spring Security's default CSRF protection; since the API is stateless and clients send credentials explicitly (no browser session cookies), CSRF protection was disabled. Reordered the Dockerfile so Maven dependencies are downloaded in their own layer (`mvn dependency:go-offline` right after copying pom.xml), which cut rebuilds after code changes from a few minutes to about 10 seconds.

### 2026-10-08 — Ticket 14: admin password from environment, DB healthcheck (completed)
`fix: read admin password from app.admin.password instead of hardcoding it`
`feat: pass admin password via env and add db healthcheck`
Found that ADMIN_PASSWORD from .env had no effect: spring.security.user.* only configures the default user that Spring Boot auto-creates, and that user is not created once a custom UserDetailsService bean exists. Confirmed experimentally (changed the variable, the old password was still accepted). This corrects the ticket 13 entry, where the admin password was described as externalized while it was still hardcoded in SecurityConfig. Moved the password to a custom property, app.admin.password, read via @Value, with a default in application.yaml for local IDE runs; docker-compose passes APP_ADMIN_PASSWORD from .env, and Spring's relaxed binding maps it to the same property, with environment variables taking precedence over application.yaml. Added a pg_isready healthcheck to the db service and depends_on with condition: service_healthy on app, so the app waits for Postgres to accept connections rather than just for the container to start. Verified: new password returns 200 and the old one 401 in Docker, the IDE run still uses the yaml default, and data survives docker compose down/up thanks to the named volume.

### 2026-10-09 — Ticket 15: Category DTOs (completed)
`refactor: added private modification`
`refactor: add DTO to category`
Brought the category endpoints in line with the transaction ones: CategoryController now accepts CategoryRequest and returns CategoryResponse instead of exposing the Category entity. Mapping lives in CategoryService via a private toResponse(), applied with Stream.map() in getAll(); create() maps the saved entity, so the generated id ends up in the response. POST returns 201. While reviewing, noticed that fields in SummaryResponse, TransactionRequest and TransactionResponse had no access modifier (package-private), so made them private in a separate commit. Verified in Postman: GET returns the list in response format, POST returns 201 with the new id, empty name returns 400. Done solo, with review only at the end.

### 2026-10-12 — Java theory: inheritance (outside the project)
No changes to the Finance Tracker code. Read a JavaRush article on inheritance as part of the parallel Java theory track. The main point is the "is-a" test: inherit only when the subclass truly is a kind of the parent, otherwise use composition. Also covered why Java allows only single inheritance of implementation (inherited parts stay isolated anyway, plus name conflicts like the diamond problem), and how interfaces with default methods resolve it explicitly via InterfaceName.super.method(). The most practical takeaway: inheriting a data-access class instead of wrapping it exposes the parent's whole API, so callers can bypass the control layer. This is the same reason TransactionService holds the repository as a dependency instead of extending it.

### 2026-10-14 — Ticket 16: unit tests for CategoryService (completed)
`test: add unit tests for CategoryService`
Added JUnit + Mockito tests for CategoryService: getAll maps every category from the repository to a response (id, name, list size), and returns an empty list rather than null when the repository is empty. For create, the service builds its own Category entity internally, so stubbing save() with a specific instance would never match; used any(Category.class) instead. Checking only the returned response turned out to have a blind spot: the stubbed save() returns a prebuilt entity, so the test would still pass if the service stopped copying the name from the request. Closed it with an ArgumentCaptor on save(), asserting that the entity passed in carries the request's name and no id yet, and that save() is called exactly once.

### 2026-10-15 — Ticket 17: delete tests for TransactionService (completed)
`test: add delete tests for TransactionService`
Added two unit tests for TransactionService.delete. Since the method is void, both rely on verify instead of assertions on a return value: when the transaction exists, the repository's delete() is called exactly once with the same entity returned by findById; when it doesn't, assertThrows wraps the service call and verify(never()) confirms nothing was deleted. Noticed that never() checks can pass vacuously: verifying delete() with a specific instance, or verifying the wrong method (e.g. deleteById when the service actually calls delete), would stay green even on broken code. Used any(Transaction.class) for the negative case and checked the service implementation to make sure the verified method is the one actually called.

### 2026-10-16 — Ticket 18: Category CRUD (endpoints done)
`feat: add category update/delete/getById endpoints`
Completed the category API so it matches the transaction one: GET /api/category/{id}, PUT /api/category/{id} and DELETE /api/category/{id}, all going through CategoryRequest/CategoryResponse, with ResourceNotFoundException → 404 for a missing id, validation on PUT, and 204 on delete. Done solo after the chat session ended and verified in Postman. Still open from this ticket: deleting a category that transactions reference fails at the database level (foreign key), and that case isn't handled yet.

### 2026-10-28 — Ticket 19: block deleting a category in use (completed)
`feat: add CategoryInUse exception in CategoryService`
Finished the open part of ticket 18. Deleting a category that transactions still reference failed at the database level with DataIntegrityViolationException (foreign key violation), but the client got 403 instead of an error status: the unhandled exception was forwarded to /error, which falls outside /api/** and hits denyAll(). Considered the options: unlinking transactions isn't viable because Transaction.category is @NotNull and toResponse() reads category.getName(), and cascade deleting would silently wipe financial history, so deletion is now forbidden. CategoryService checks transactionRepository.existsByCategoryId() before deleting and throws CategoryInUseException, mapped to 409 Conflict in GlobalExceptionHandler. Added a unit test asserting the exception and verify(never()) on delete; along the way Mockito's strict stubs flagged unused stubbings (UnnecessaryStubbingException) when the service call wasn't executed. Verified in Postman: category in use → 409 with a message, unused category → 204, repeated delete → 404. Still open: any other unhandled exception is also masked as 403 by the /error + denyAll() combination.

### 2026-10-29 – 2026-10-30 — Code cleanup
`chore: stop tracking .DS_Store files`
`style: reformat code and optimize imports`
`test: clean up test names and unused setup`
No behavior changes. Five .DS_Store files under src/ were still tracked because they had been committed before the .gitignore rule existed; removed them from the index with git rm --cached. Reformatted the codebase and dropped unused imports. Renamed tests to describe the scenario they check (typos fixed, and getSummary's test now says the sum is null rather than zero, which is the actual case it guards), and removed an unused Transaction object from the category delete test.

### 2026-11-02 — Ticket 20: combined transaction filters (completed)
`fix: apply type and categoryId filters together in transaction list`
GET /api/transaction?type=EXPENSE&categoryId=1 returned every expense from every category: getAll used if / else if, so once type was set the categoryId branch was never reached and the second filter was silently ignored. This corrects the ticket 10 entry, which described the filters as combined. Added a derived query findByTypeAndCategoryId (parameters bound by position, in the same order as the fields in the method name) and rewrote the branching into four cases ordered from most to least specific, since the first matching condition wins. A first rewrite dropped the type-only branch, which would have sent ?type=EXPENSE to findAll; caught it by tracing the request through the conditions. Added a unit test for the both-filters case that verifies the new repository method is called once and findByType, findByCategoryId and findAll(Pageable) never are. Noted that derived queries don't scale for this: every new optional filter doubles the number of combinations, which is what Specification is for.

### 2026-11-03 – 2026-11-05 — Ticket 21: honest error statuses + service refactoring (completed)
`fix: permit /error so errors aren't masked as 403`
`refactor: extract find-or-throw helpers and unify naming`
Any error Spring Boot renders through its /error path came back as 403: GET /api/transaction/abc should be 400 (path variable can't be converted to Long), but the error dispatch to /error fell under anyRequest().denyAll(). Permitted /error before denyAll() (matchers are evaluated top-down and the first match wins; Spring Security also refuses to start with matchers after anyRequest()). Opening it is safe because the default error body only carries timestamp, status, error and path, with stack traces and exception messages excluded unless server.error.include-* is turned on. Verified: /abc returns 400, requests without credentials still get 401. In the second part, extracted the repeated findById(...).orElseThrow(...) into private findTransactionOrThrow / findCategoryOrThrow helpers in both services, and unified small inconsistencies (HttpStatus.CREATED instead of 201, request instead of t, .toList(), parameter naming in the repository). Ran the unit tests before and after: all green, which is exactly what makes a refactor like this safe to do.

### 2026-11-06 — Ticket 22: Flyway migrations (completed)
`build: manage database schema with Flyway migrations`
Replaced Hibernate's ddl-auto: update with Flyway. Took the dependencies from start.spring.io for Spring Boot 4.1 (spring-boot-starter-flyway plus flyway-database-postgresql, which Initializr only adds when the PostgreSQL driver is selected). Before writing the migration, inspected the schema Hibernate had generated via psql and found a concrete reason to switch: category.name was nullable in the database even though the entity has @NotBlank, because the table predated the annotation and update only adds tables and columns, never alters existing ones. Wrote V1__init.sql by hand with both tables, identity primary keys, NOT NULL on category.name, a named foreign key (fk_transactions_category instead of Hibernate's generated name) and a CHECK constraint on type. Switched ddl-auto to validate, so the app refuses to start if entities and schema drift apart. Recreated the database with docker compose down -v; Flyway applied V1 and recorded it in flyway_schema_history with a checksum, which is why an applied migration must never be edited: schema changes go into a new V2 file. Verified with Postman and the full test suite, noting that the Mockito unit tests never touch the database, so only contextLoads and real requests actually exercise the migration.

### 2026-11-09 – 2026-11-10 — Ticket 23: preparing the repo for collaboration (completed)
`chore: add pull request template and .env.example`
Another developer is joining the project, so the repo moved from solo pushes to main to a branch → PR → review flow. Added .env.example listing the two variables docker-compose.yml substitutes (DB_PASSWORD, ADMIN_PASSWORD) without values, and .github/pull_request_template.md with What / Why / How tested sections; GitHub only picks the template up from the default branch, so it didn't apply to the PR that introduced it. Went through the full cycle for the first time on these two safe files: branch, push, PR, review of Files changed, merge, branch deletion, then git fetch --prune locally. Two surprises along the way: git status showed .env.example as both staged and modified because IntelliJ was set to "Add silently" and staged the file on creation, so a later edit stayed outside the index (switched the setting to "Do not add"); and the new branch tracked origin/main, fixed with push -u to its own remote branch. Also deleted the stale feat branch, whose commits had long been merged. Protected main with a ruleset: pull request with one approval required, force pushes and deletion blocked, with the admin role on the bypass list as an emergency exit in case a review stalls. Invited the friend as a collaborator, set up a GitHub Projects board (Todo / In Progress / In review / Done) and opened his first two issues: a README "How to run" written while setting the project up from scratch, and unit tests for CategoryService.update. Closed the ticket with a kickoff call: walked through the stack, the REST API and the request path controller → service → repository → database, showed how to run the project with Docker Compose and test the endpoints in Postman, and went over the issue → branch → PR → review → merge workflow. His first clone surfaced a typical onboarding snag: running git status one directory above the cloned repo gives "not a git repository", which is worth covering in the README.

### 2026-11-10 — Git practice: Learn Git Branching (outside the project)
No changes to the Finance Tracker code. Worked through the local-repository levels of Learn Git Branching: commits and branches, merge vs rebase, moving HEAD with relative refs (^ and ~), reset vs revert, cherry-pick and interactive rebase. The visual model made one thing click that explains yesterday's cleanup: a branch is just a movable pointer to a commit, so deleting a merged branch removes the label, not the work. Next up are the remote-repository levels (fetch, pull, push, origin/main), which map directly onto the PR workflow the project now uses.

### 2026-11-10 – 2026-11-13 — Ticket 24: drop @Data from entities (completed)
`refactor: replace @Data on entities with getters/setters, drop setId`
Replaced @Data on Category and Transaction with class-level @Getter / @Setter. Besides accessors, @Data generates equals/hashCode and toString over all fields, which is risky for JPA entities: hashCode includes the id, which goes from null to a real value on save, so an entity added to a HashSet before saving can no longer be found in it; toString walks into related entities, which recurses with bidirectional relations and can trigger extra queries or LazyInitializationException with lazy loading. Nothing breaks in the current schema, but it would as relations grow. Also disabled the id setter with @Setter(AccessLevel.NONE): @Id sits on the field, so Hibernate writes the id directly through field access, and a public setId only made it possible to overwrite an entity's identity by mistake. That broke compilation in the tests, which prepared entities with setId; switched them to ReflectionTestUtils.setField. Before running them, predicted that verify(repository).delete(transaction) would stay green: without a generated equals, Object.equals compares references, and the mock hands the service the very instance passed to thenReturn. Verified with the full test suite and in Postman (POST still returns a generated id). Separately reviewed the second developer's first PR, a README with a Docker quick start, and requested changes, mainly the incomplete tech stack, which he fixed before merge.
### 2026-11-17 – 2026-11-20 — Ticket 25: CI for pull requests and main (completed)
`ci: run tests on pull requests and pushes to main`
Added a GitHub Actions workflow that runs `./mvnw -B test` for pull requests targeting `main` and for pushes to `main`. The job uses Java 21, Maven dependency caching, and a PostgreSQL 16 service with a health check, because the Spring context test needs a real database. To verify that the workflow actually catches a regression, opened a temporary PR with one deliberately incorrect assertion. GitHub Actions reported the test job as failed, as expected; closed that PR without merging it. The useful distinction: a green CI run means the tests passed for that exact commit, while a red run on a known-broken assertion proves the check is connected and doing its job.

### 2026-11-18 – 2026-11-23 — Mentoring: reviewing the first service-test PRs
No Finance Tracker feature code changes from me. Reviewed the second developer's tests for `CategoryService.update` and `TransactionService.update`. On the category PR, caught that `setId` no longer exists after ticket 24 and suggested `ReflectionTestUtils.setField`; also asked for the test to verify which category details were passed to `save`, not only that some category was saved. The PR was revised and approved. On the transaction update PR, discussed the tests in a call, requested changes, then reviewed the revised success and not-found cases and approved the PR. This was a useful shift from checking whether tests pass to checking whether they protect the promises the service makes.

### 2026-11-30 – 2026-12-02 — Unit tests for TransactionService.financeSummary (completed)
`test: cover TransactionService.financeSummary`
Added unit tests for the summary response: verified income and expense totals, balance calculation, and repository calls with both transaction types. Covered null aggregate results when both totals are missing and when only the expense total is missing. Used BigDecimal values created from strings to keep decimal values and scales predictable in assertions. Temporarily introduced an error in the summary calculation to confirm the tests catch it, then restored the code. Ran the TransactionService test class and the full test suite. No production code changes.

### 2026-12-07 – 2026-12-10 — Transaction date-range filtering (completed)
`feat: filter transactions by date range`
Added optional `from` and `to` ISO date parameters to GET /api/transaction. Built reusable Spring Data JPA Specifications for transaction type, category id, and inclusive date bounds, then combined only the supplied filters in one pageable repository query. An inverted date range returns 400 through InvalidDateRangeException. Verified the date boundaries, combined filters, pagination, and invalid-range response manually in Postman. Changed the host PostgreSQL port mapping to 5433 because a local PostgreSQL server was already using 5432; the app container still connects to the database at db:5432.