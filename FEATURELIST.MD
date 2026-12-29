# FitTracker — Complete Feature List

> **Status audited against the backend codebase on 2026-09-05, last updated 2026-09-19.**
>
> Legend:
> `[x]` done and verified in this repo · `[~]` partial, see note · `[ ]` not started
> `📱` lives in the mobile app (`~/Work/FitTracker`) — **not verifiable from this repo**
>
> **Backend scorecard:** 33 endpoints, 13 entities, 11 migrations, 8 modules, 108 tests (93 unit + 15
> Testcontainers integration, real PostgreSQL).
> Auth, Exercises, Workout Plans, Workout Sessions, Nutrition, Progress, Water and Dashboard are working.
> Notifications has **no code at all**; Analytics is partly served by the dashboard. The
> refresh-token theft-detection bug that shipped past the original mock-only suite is fixed and
> now has a regression test that runs against a real database.

## 1. Authentication & Onboarding

- [ ] Splash Screen 📱
- [ ] Onboarding 📱
- [x] Login — `POST /api/v1/auth/login`
- [x] Signup — `POST /api/v1/auth/register`
- [ ] Forgot Password
- [ ] Reset Password
- [ ] Email Verification
- [x] Logout — `POST /api/v1/auth/logout`, revokes the refresh token
- [x] Session Persistence — `refresh_tokens` table, 30-day expiry
- [x] Access Token — 15-min HS512 JWT carrying `sub`, `email`, `role`
- [x] Refresh Token — rotates on every use; theft detection (revoke-all-sessions on replay of an already-rotated token) runs in its own `REQUIRES_NEW` transaction so it survives the throw that follows it, verified against real PostgreSQL
- [x] Secure Authentication State — BCrypt passwords, refresh tokens stored only as SHA-256 hashes, stateless sessions

### Profile Setup

- [x] Name — `users.full_name`
- [ ] Age
- [ ] Gender
- [ ] Height
- [x] Current Weight — `GET /api/v1/weight-logs/trend` → `latestWeightKg`
- [ ] Target Weight
- [ ] Activity Level
- [ ] Fitness Goal
- [ ] Training Experience
- [ ] Preferred Workout Days

> The `users` table has only `id, email, password_hash, full_name, role, organization_id, is_active`.
> Every other profile field needs a new migration.

### Fitness Goals

- [ ] Lose Weight
- [ ] Build Muscle
- [ ] Maintain Weight
- [ ] Improve Strength
- [ ] Improve Endurance
- [ ] General Fitness

> No goal entity or enum exists.

---

# 2. Dashboard

Everything below comes from one request: `GET /api/v1/dashboard?date=` (7 fixed queries).

- [x] Daily Workout — `workout.planDayLabel` / `restDay` for that weekday, plus `activeSessionId`
- [x] Calories — `nutrition.kcal`
- [x] Protein — `nutrition.protein`
- [x] Carbohydrates — `nutrition.carbs`
- [x] Fats — `nutrition.fat`
- [x] Water Intake — `water.totalMl` / `progressPercent`
- [ ] Steps — needs wearable integration (§22)
- [x] Current Weight — `weight.latestWeightKg`
- [x] Workout Streak — `workout.currentStreakDays`
- [ ] Quick Actions 📱 — client-side navigation
- [~] Weekly Summary — `workout.sessionsLast7Days` only; no weekly macro rollup

### Dashboard Analytics

- [x] Workout Completion — `workout.completedToday`
- [~] Daily Calorie Progress — the total is returned; there is no goal to measure it against
- [~] Daily Protein Progress — same; goals need the profile fields in §1
- [x] Weight Trend — `weight.change30Days`, plus `GET /weight-logs/trend`
- [~] Weekly Activity Summary — `sessionsLast7Days` (rolling window, not calendar week)
- [x] Streak Tracking — consecutive completed days; today not being logged yet does not break it

---

# 3. Workout Module

## Workout Management

- [~] Create Workout — only via `PUT /api/v1/workout-plans/active`, which creates-or-replaces the single active plan. There is no multi-plan create.
- [x] Edit Workout — same endpoint, wholesale replace of all 7 days
- [ ] Delete Workout
- [ ] Duplicate Workout
- [ ] Workout Templates
- [x] Schedule Workout — `workout_plan_days.day_of_week`, one row per weekday
- [x] Save Workout — the `PUT` above
- [ ] Favorite Workout

## Exercise Database

- [x] Exercise List — `GET /api/v1/exercises`, paginated
- [x] Exercise Search — `?query=`, case-insensitive name match
- [x] Exercise Filter — `query`, `muscleGroup` and `equipment` combine with AND
- [x] Muscle Group Filter — `?muscleGroup=CHEST`
- [x] Equipment Filter — `?equipment=Dumbbell`, case-insensitive
- [ ] Difficulty Filter — no `difficulty` column at all
- [x] Exercise Instructions — `exercises.description`, seeded for all 13
- [ ] Exercise Images
- [ ] Exercise Videos

### Muscle Groups

- [x] Chest
- [x] Back
- [x] Shoulders
- [x] Biceps
- [x] Triceps
- [ ] Forearms — missing from the `MuscleGroup` enum
- [~] Legs — modelled as `QUADS` + `HAMSTRINGS`, not a single `LEGS`
- [x] Glutes
- [x] Calves
- [x] Core
- [x] Cardio

> Enum also has `FULL_BODY`, which is not on this list.

---

# 4. Active Workout / Workout Session

- [x] Start Workout — `POST /api/v1/workout-sessions`, pre-creates every set row
- [ ] Pause Workout — no `PAUSED` status
- [x] Resume Workout — start is idempotent; returns the existing ACTIVE session
- [x] Finish Workout — `PATCH /api/v1/workout-sessions/{id}/finish`
- [x] Cancel Workout — `PATCH /api/v1/workout-sessions/{id}/cancel`, only valid on an `ACTIVE` session, verified end to end including that cancelling twice is rejected
- [x] Workout Duration — `durationSeconds` computed on each history row; null while ACTIVE
- [ ] Calories Burned
- [x] Track Weight — `set_logs.weight`
- [x] Track Reps — `set_logs.reps`
- [ ] Track Duration — per-set, for timed exercises
- [ ] Track Distance
- [ ] Set Types — no warm-up / drop set / failure
- [ ] Rest Timer
- [x] Previous Performance — sets are pre-filled from your last completed session for that exercise
- [ ] Personal Record (PR)
- [ ] Workout Notes
- [x] Volume Tracking — `totalVolume` (sum of weight × reps over completed sets) on each history row

## Workout History

- [x] Workout History — `GET /api/v1/workout-sessions`, paginated, newest first, with `status` / `from` / `to` filters
- [ ] Workout Calendar
- [x] Workout Details — `GET /api/v1/workout-sessions/{sessionId}`
- [ ] Workout Comparison
- [x] Previous Workout Performance — `GET /api/v1/exercises/{id}/last-session`, plus a pre-formatted `"42.5 kg × 8"` label on each session
- [ ] Personal Records

---

# 5. Nutrition Module

## Nutrition Tracking

- [x] Daily Calories — summed in SQL by `GET /dashboard?date=`
- [x] Protein — same
- [x] Carbohydrates — same
- [x] Fat — same
- [ ] Fiber — no column
- [x] Nutrition Summary — `GET /api/v1/dashboard?date=` returns the day's totals

## Meals

- [x] Breakfast
- [x] Lunch
- [x] Dinner
- [x] Snacks
- [ ] Pre-Workout Meal
- [ ] Post-Workout Meal

> `MealType` is a fixed four-value enum. The four rows are created automatically the first time
> a date is requested, and `UNIQUE (user_id, date, meal_type)` keeps that idempotent.

## Food Database

- [x] Food Database — `food_items`, 12 seeded
- [x] Food Search — `GET /api/v1/food-items?query=`
- [ ] Custom Food — no `POST /food-items`
- [~] Serving Size — a display string (`"100 g"`), not a quantity you can scale
- [x] Nutrition Information
- [x] Calories
- [x] Protein
- [x] Carbohydrates
- [x] Fat
- [ ] Fiber

## Meal Plans

- [ ] Daily Meal Plan
- [ ] Weekly Meal Plan
- [ ] Create Meal Plan
- [ ] Save Meal Plan
- [ ] Favorite Meal Plan
- [x] Repeat Meal Plan — `POST /api/v1/meals/copy` copies one day to another; idempotent (a target that already has items is left untouched rather than appended to)

---

# 6. Water Tracking

- [x] Daily Water Goal — `PUT /api/v1/water-logs/goal`; stored on `users.daily_water_goal_ml`, defaults to 3000
- [x] Add Water — `POST /api/v1/water-logs`, append-only so each drink is its own row
- [x] Remove Water — `DELETE /api/v1/water-logs/{id}` deletes a specific entry, no guessing what to subtract
- [x] Water Progress — `totalMl` / `goalMl` / `progressPercent` (capped at 100) / `goalReached`
- [x] Water History — `GET /api/v1/water-logs/history?from=&to=`, daily totals with empty days filled as zero
- [ ] Water Reminders — needs the notification infrastructure in §10

> Every mutating call returns the whole recalculated day, so one tap is one round trip.

---

# 7. Progress Tracking

## Body Metrics

- [x] Weight — `POST /api/v1/weight-logs` (upsert per day), `GET /weight-logs`, `GET /weight-logs/trend`, `DELETE /weight-logs/{id}`
- [ ] Body Fat %
- [ ] Muscle Mass
- [ ] BMI — needs a height field on `users`
- [ ] Body Measurements

## Body Measurements

- [ ] Chest
- [ ] Waist
- [ ] Hips
- [ ] Arms
- [ ] Thighs
- [ ] Calves
- [ ] Custom Measurements

## Progress Photos

- [ ] Upload Progress Photo
- [ ] Progress Photo History
- [ ] Before / After Comparison
- [ ] Photo Timeline

> Body weight shipped in V10. Body fat, muscle mass and measurements are additive columns/tables
> from here. Progress photos still need file upload / object storage, which is not configured.

---

# 8. Analytics

## Workout Analytics

- [~] Total Workouts — `GET /workout-sessions` reports `totalElements`; no all-time counter
- [~] Workout Consistency — `sessionsLast7Days` on the dashboard
- [x] Workout Streak — `dashboard.workout.currentStreakDays`
- [x] Training Volume — `totalVolume` per session in workout history
- [ ] Muscle Distribution
- [ ] Strength Progression
- [ ] 1RM Tracking
- [ ] Personal Records

## Nutrition Analytics

- [ ] Calorie Adherence
- [ ] Protein Adherence
- [ ] Macro Distribution
- [ ] Weekly Nutrition Summary

## Body Analytics

- [x] Weight Chart — `GET /weight-logs?from=&to=` returns points oldest-first, ready to plot
- [ ] Body Fat Chart
- [ ] Muscle Mass Chart
- [ ] BMI Chart
- [ ] Measurement Progress

> Nothing built. Most workout and nutrition analytics are derivable from data you already store —
> these are query problems, not schema problems. Body analytics need section 7 first.

---

# 9. Profile & Settings

## Profile

- [~] Personal Information — `GET /api/v1/users/me` reads it; there is **no update endpoint**
- [ ] Fitness Goals
- [ ] Body Information
- [ ] Training Preferences

## Settings

- [ ] Dark / Light Theme 📱
- [ ] Units
- [ ] Weight Unit
- [ ] Height Unit
- [ ] Notification Settings
- [ ] Privacy Settings
- [ ] Change Password
- [ ] Change Email
- [ ] Delete Account
- [ ] Export Data
- [x] Logout — `POST /api/v1/auth/logout`

---

# 10. Notifications

- [ ] Workout Reminder
- [ ] Meal Reminder
- [ ] Water Reminder
- [ ] Weight Tracking Reminder
- [ ] Rest Day Reminder
- [ ] Goal Reminder
- [ ] Streak Reminder
- [ ] Personal Record Notification

> No push infrastructure, no scheduled jobs, no device-token storage.

---

# 11. Offline Support

- [ ] Offline Workout Tracking 📱
- [ ] Offline Nutrition Tracking 📱
- [ ] Offline Progress Tracking 📱
- [ ] Local Data Storage 📱
- [ ] Sync Queue 📱
- [ ] Background Sync 📱
- [ ] Conflict Resolution 📱 — will need backend support (updated-at / version columns) when built
- [ ] Network Status 📱
- [ ] Retry Failed Requests 📱

### Local Storage

- [ ] MMKV for Preferences 📱
- [ ] MMKV for Session Data 📱
- [ ] SQLite for Larger Structured Offline Data 📱

---

# 12. Backend / Cloud

## Authentication

- [x] User Registration
- [x] Login
- [x] Logout
- [ ] Password Reset
- [ ] Email Verification
- [x] JWT Authentication — stateless, verified per request with no DB lookup
- [x] Access Token
- [x] Refresh Token — rotation and theft detection both verified against real PostgreSQL (see §1)

## User

- [~] User Profile — read-only
- [ ] Fitness Profile
- [ ] Fitness Goals
- [ ] Preferences

## Workout

- [~] Workout CRUD — read and update only; no create-many, no delete
- [x] Exercise Database
- [x] Workout Sessions
- [x] Workout History — paginated list endpoint
- [ ] Personal Records
- [ ] Workout Templates

## Nutrition

- [x] Food Database
- [x] Meals
- [ ] Meal Plans
- [x] Nutrition Tracking — items logged with a snapshot, totals aggregated by the dashboard
- [x] Water Tracking

## Progress

- [~] Body Metrics — body weight done; body fat, muscle mass, measurements not started
- [ ] Progress Photos
- [ ] Analytics
- [ ] Progress History — weight history done

---

# 13. Future Gym Management

> These features are planned for future versions. The initial FitTracker version should remain focused on the personal fitness experience.

## Organization / Gym

- [ ] Create Organization
- [ ] Gym Profile
- [ ] Gym Settings
- [ ] Gym Branding
- [ ] Gym Logo
- [ ] Multiple Branches

## Owner Dashboard

- [ ] Owner Dashboard
- [ ] Member Overview
- [ ] Trainer Overview
- [ ] Revenue Overview
- [ ] Attendance Overview
- [ ] Membership Overview
- [ ] Reports
- [ ] Gym Settings

---

# 14. Trainer Management

- [ ] Trainer Profiles
- [ ] Trainer Dashboard
- [ ] Assigned Members
- [ ] Assign Workout
- [ ] Assign Diet
- [ ] Track Member Progress
- [ ] Member Notes
- [ ] Trainer-Member Communication

---

# 15. Member Management

- [ ] Member Profiles
- [ ] Member Dashboard
- [ ] Assigned Trainer
- [ ] Assigned Workout
- [ ] Assigned Diet
- [ ] Progress Tracking
- [ ] Attendance
- [ ] Membership Status

---

# 16. Staff Management

### Roles

- [ ] Super Admin — not in the `Role` enum
- [x] Owner — every self-registered user is assigned `OWNER` today
- [ ] Manager — enum has `ADMIN` instead
- [x] Trainer — defined in the enum, never assigned
- [x] Nutritionist — defined in the enum, never assigned
- [x] Receptionist — defined in the enum, never assigned
- [x] Member — defined in the enum, never assigned

### Permissions

- [~] Role-Based Access Control — one endpoint enforced so far: `POST /exercises` requires `OWNER`/`ADMIN` (`@PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")`), verified against real JWTs for all six roles by `ExerciseAuthorizationIntegrationTest`. Every other write endpoint is still "authenticated is enough."
- [ ] Permission Management
- [ ] Feature-Level Permissions
- [ ] Organization-Level Permissions

---

# 17. Membership Management

- [ ] Membership Plans
- [ ] Create Membership
- [ ] Assign Membership
- [ ] Membership Status
- [ ] Start Date
- [ ] Expiry Date
- [ ] Renewal
- [ ] Freeze Membership
- [ ] Cancel Membership
- [ ] Membership History

---

# 18. Attendance

- [ ] Member Check-In
- [ ] Member Check-Out
- [ ] QR Check-In
- [ ] Attendance History
- [ ] Attendance Calendar
- [ ] Attendance Analytics
- [ ] Daily Attendance
- [ ] Monthly Attendance

---

# 19. Payments & Billing

- [ ] Payments
- [ ] Membership Payments
- [ ] Invoices
- [ ] Receipts
- [ ] Refunds
- [ ] Subscription Payments
- [ ] Auto-Renewal
- [ ] Payment History
- [ ] Revenue Reports

---

# 20. Communication

- [ ] Gym Announcements
- [ ] Push Notifications
- [ ] Trainer-Member Messages
- [ ] Owner-Staff Communication
- [ ] Broadcast Messages
- [ ] System Notifications

---

# 21. AI Features

- [ ] AI Fitness Coach
- [ ] AI Workout Generator
- [ ] AI Workout Recommendations
- [ ] AI Nutrition Recommendations
- [ ] AI Meal Plan Generator
- [ ] AI Progress Analysis
- [ ] AI Goal Recommendations
- [ ] AI Exercise Recommendations
- [ ] AI Personalized Coaching

---

# 22. Wearables & Health Integrations

- [ ] Android Health Connect
- [ ] Apple Health
- [ ] Fitbit
- [ ] Garmin
- [ ] Step Synchronization
- [ ] Heart Rate
- [ ] Calories
- [ ] Sleep
- [ ] Activity Data
- [ ] Workout Synchronization

---

# 23. Multi-Tenant SaaS

## Tenant Architecture

- [ ] Organization / Tenant — no `organizations` table or entity
- [x] Organization ID — nullable `organization_id` column on `users`, `workout_plans`, `workout_sessions`, `meals`, each already indexed
- [~] User → Organization Relationship — the column exists but is **never written**; no foreign key
- [ ] Tenant Isolation — no query filters on `organization_id`
- [ ] Branch Management
- [ ] Organization Settings
- [ ] Organization Branding

> This section is deliberately *prepared, not built*. The reserved columns mean the future
> migration is additive (backfill → `NOT NULL` → add FK) rather than a redesign — which is the
> single best architectural decision in the codebase.

## Authentication & Authorization

- [x] JWT with User ID — the `sub` claim
- [ ] JWT with Organization ID
- [x] JWT with Role — the `role` claim
- [ ] RBAC — see §16
- [ ] Permissions
- [ ] Permission-Based Navigation 📱

## SaaS

- [ ] Multiple Gyms
- [ ] Multiple Branches
- [ ] Gym Subscription
- [ ] SaaS Billing
- [ ] Usage Limits
- [ ] Organization Plans
- [ ] Admin Dashboard
- [ ] Tenant Management
- [ ] Audit Logs — `created_at` / `updated_at` auditing exists via `Auditable`, but there is no audit *log*

---

# 24. Core Entities

## Build From Day One

- [ ] Organization — column only, no entity
- [x] User
- [x] Role — enum with all six future roles
- [x] Workout — `WorkoutPlan` → `WorkoutPlanDay` → `WorkoutPlanDayExercise`
- [x] Workout Session — `WorkoutSession` → `SetLog`
- [x] Exercise
- [x] Nutrition — `FoodItem`, `Meal`, `MealItem`
- [x] Progress — `WeightLog`

> **8 of 8.** Every "build from day one" core entity now exists.

## Add Later

- [ ] Attendance
- [ ] Membership
- [ ] Subscription
- [ ] Payment
- [ ] Invoice
- [ ] Notification
- [ ] Audit Log
- [ ] Gym Settings
- [ ] Branch
- [ ] Trainer-Member Assignment

---

# 25. Recommended Product Roadmap

## V1 — Personal FitTracker

- [~] Authentication — done except password reset and email verification
- [ ] Onboarding 📱
- [~] Profile — read-only, and missing every fitness field
- [x] Dashboard
- [x] Workout
- [x] Active Workout
- [x] Workout History
- [x] Exercise Database
- [x] Nutrition — logging plus daily aggregation
- [x] Water Tracking
- [~] Progress — body weight done; measurements and photos not started
- [~] Analytics — workout/nutrition/weight summaries done; muscle distribution, 1RM, PRs not started
- [~] Profile & Settings — logout only
- [ ] Offline Support 📱

> **V1 is roughly 70% complete on the backend.** What is left is Onboarding/Profile
> (goals, body info, training preferences), the remaining Progress metrics, deeper
> Analytics, and the Settings surface. Offline support is a mobile concern.

---

## V2 — Smart Fitness

- [ ] AI Coach
- [ ] AI Workout Recommendations
- [ ] AI Nutrition Recommendations
- [ ] Advanced Analytics
- [ ] Progress Photos
- [ ] Smart Notifications
- [ ] Wearable Integration
- [ ] Personalized Coaching

---

## V3 — Gym Management

- [ ] Organizations
- [ ] Gym Profile
- [ ] Owner Dashboard
- [ ] Trainer Management
- [ ] Member Management
- [ ] Staff Management
- [ ] Workout Assignment
- [ ] Diet Assignment
- [ ] Attendance
- [ ] Membership
- [ ] Payments
- [ ] Communication

---

## V4 — Multi-Tenant SaaS

- [ ] Multiple Gyms
- [ ] Multiple Branches
- [ ] RBAC
- [ ] Permissions
- [ ] Tenant Isolation
- [ ] SaaS Subscriptions
- [ ] Billing
- [ ] Usage Limits
- [ ] Admin Dashboard
- [ ] Reports
- [ ] Audit Logs
- [ ] Organization Branding

---

## V5 — Enterprise Fitness Platform

- [ ] Advanced AI
- [ ] Wearable Ecosystem
- [ ] Advanced Analytics
- [ ] Automated Coaching
- [ ] White Label
- [ ] Enterprise Organizations
- [ ] Public API
- [ ] Third-Party Integrations
- [ ] Advanced Reporting
- [ ] Enterprise Permissions

---

# 26. Architecture Principle

The main strategy is:

> **Build FitTracker as a personal fitness application today, but architect the foundation so it can evolve into a multi-tenant Gym Management SaaS tomorrow.**

### Do Now

- [~] Organization / Tenant Concept — reserved columns in place, no entity
- [~] User + Organization Relationship — column exists, never populated
- [x] Roles — full six-value enum, carried in the JWT
- [~] Permissions Structure — `@EnableMethodSecurity` now enforces something (see §16); still just the one endpoint, and still role-based rather than a real permission model
- [x] API Versioning — every route under `/api/v1`
- [x] DTO-Based APIs — records throughout; entities never leave a controller
- [x] Secure Authentication — BCrypt, hashed refresh tokens, stateless JWT, uniform error envelope
- [x] Modular Backend — `auth`, `user`, `exercise`, `workout`, `nutrition`, `common`, `security`
- [ ] Reusable Frontend Components 📱
- [x] Feature-Based Folder Structure — each module owns its controller/service/repository/entity/dto/mapper

> **9 of 10 architectural commitments are met or partly met.** Permissions moved from "not started" to
> "one endpoint proves the pattern" - the remaining gap is applying it everywhere else that needs it.

### Do Later

- [ ] Full Gym Management UI
- [ ] Multiple Organizations
- [ ] Branches
- [ ] Memberships
- [ ] Payments
- [ ] Attendance
- [ ] Staff Management
- [ ] SaaS Billing
- [ ] Advanced Multi-Tenant Infrastructure

---

# 27. Target Technology Stack

## Mobile App

- React Native
- Expo SDK 54
- Expo Router
- TypeScript
- NativeWind
- React Hook Form
- Zod
- Zustand
- TanStack React Query
- Axios
- MMKV
- React Native SVG

## Backend

- [x] Java 21
- [x] Spring Boot 3.x — 3.3.5
- [x] Spring Security — 6.x
- [x] Spring Data JPA
- [x] PostgreSQL — 16 via Docker
- [x] Flyway — 9 migrations
- [x] JWT — JJWT 0.12.6
- [x] BCrypt
- [x] MapStruct — 1.6.3
- [x] Lombok
- [x] Swagger / OpenAPI — springdoc 2.6.0
- [x] JUnit — 108 tests (93 unit + 15 Testcontainers integration)
- [x] Mockito
- [x] **Testcontainers** — `AbstractIntegrationTest` runs a real `postgres:16-alpine` container via `@ServiceConnection`. `AuthFlowIntegrationTest` exercises the actual HTTP stack (real filter chain, real transactions) and is what proved and then verified the fix for the refresh-token rollback bug below.
- [x] Docker — multi-stage Dockerfile + compose

## Future Infrastructure

- [ ] Redis
- [ ] RabbitMQ
- [ ] AWS
- [ ] Object Storage
- [ ] CI/CD — `.github/` has no workflow
- [ ] Monitoring
- [ ] Logging — SLF4J in-app only, nothing aggregated
- [x] Background Jobs — `RefreshTokenCleanupJob`, daily at 03:00, purges expired and long-revoked refresh tokens

---

# 28. API Architecture

Use versioned APIs:

`/api/v1/...`

Live endpoints — **33 of them**:

```text
[x] POST   /api/v1/auth/register
[x] POST   /api/v1/auth/login
[x] POST   /api/v1/auth/refresh
[x] POST   /api/v1/auth/logout
[x] GET    /api/v1/users/me
[x] GET    /api/v1/exercises
[x] POST   /api/v1/exercises
[x] GET    /api/v1/exercises/{exerciseId}
[x] GET    /api/v1/exercises/{exerciseId}/last-session
[x] GET    /api/v1/workout-plans/active
[x] PUT    /api/v1/workout-plans/active
[x] POST   /api/v1/workout-sessions
[x] GET    /api/v1/workout-sessions              <- history, paginated + filters
[x] GET    /api/v1/workout-sessions/active
[x] GET    /api/v1/workout-sessions/{sessionId}
[x] PATCH  /api/v1/workout-sessions/{sessionId}/finish
[x] PATCH  /api/v1/workout-sessions/{sessionId}/cancel
[x] PATCH  /api/v1/workout-sessions/{sessionId}/set-logs/{setLogId}
[x] GET    /api/v1/food-items
[x] GET    /api/v1/meals
[x] POST   /api/v1/meals/{mealId}/items
[x] DELETE /api/v1/meal-items/{mealItemId}
[x] POST   /api/v1/meals/copy
[x] POST   /api/v1/weight-logs                   <- upsert, one reading per day
[x] GET    /api/v1/weight-logs                   <- range, oldest-first
[x] GET    /api/v1/weight-logs/trend
[x] DELETE /api/v1/weight-logs/{weightLogId}
[x] GET    /api/v1/dashboard?date=               <- one request for the home screen
[x] POST   /api/v1/water-logs                    <- append one drink
[x] GET    /api/v1/water-logs?date=
[x] GET    /api/v1/water-logs/history?from=&to=
[x] DELETE /api/v1/water-logs/{waterLogId}
[x] PUT    /api/v1/water-logs/goal
```

Planned but not built:

```text
[ ] /api/v1/workouts          — actual path is /workout-plans, and only "active"
[ ] /api/v1/nutrition         — no aggregate endpoint
[ ] /api/v1/organizations
[ ] /api/v1/members
[ ] /api/v1/trainers
[ ] /api/v1/attendance
[ ] /api/v1/memberships
[ ] /api/v1/payments
```

---

# 29. Suggested Next Steps

Ordered by value per unit of effort, based on the audit above.

- [x] ~~**Exercise filters**~~ — done. `muscleGroup` + `equipment` on `GET /exercises`.
- [x] ~~**`GET /api/v1/workout-sessions`**~~ — done. Paginated history, 2 SQL queries per page.
- [x] ~~**Progress module**~~ — done. `weight_logs` + 4 endpoints, V10 applied.
- [x] ~~**`GET /api/v1/dashboard?date=`**~~ — done. Macros, workout, streak, weight and water in one call.
- [x] ~~**Water tracking**~~ — done. V11, 5 endpoints, wired into the dashboard.
- [x] ~~**Testcontainers**~~ — done. Real Postgres via `@ServiceConnection`; caught the same class of bug that shipped twice before it existed, plus a Testcontainers lifecycle bug of its own (see below).
- [x] ~~**Fix the refresh-token rollback**~~ — done, with the integration test that proves it: `AuthFlowIntegrationTest` reproduced the bug against real Postgres, then verified the fix.
- [x] ~~**First `@PreAuthorize`**~~ — done. `POST /exercises` locked to `ADMIN`/`OWNER`; `ExerciseAuthorizationIntegrationTest` proves both the allow and the deny side against real JWTs, for every role.
- [x] ~~**Cancel workout**~~ — done. `PATCH /workout-sessions/{id}/cancel` sets `ABANDONED`, guarded the same way `finish` is.
- [x] ~~**Refresh-token cleanup job**~~ — done. Daily `@Scheduled` job; the delete-boundary query is verified against real Postgres (`RefreshTokenCleanupIntegrationTest`).

Every defect and gap identified in the original audit is now closed. What remains is new feature work,
not cleanup - see the roadmap in §25 for what that looks like.

### Known defects to fix

- ~~Refresh-token theft detection is rolled back by its own exception~~ — fixed; see §1 and §27
- ~~`POST /exercises` returns 500 instead of 409 on a duplicate name~~ — fixed. `existsByNameIgnoreCase` checked up front, plus a `DataIntegrityViolationException` catch as a race-condition safety net; both paths verified against the real `ux_exercises_name` constraint (`ExerciseCatalogIntegrationTest`).
- ~~Completed sessions can still be finished again and have their set logs edited~~ — fixed. `finishSession` and `updateSetLog` both reject any session that isn't `ACTIVE` with a 409.
- ~~Workout plan days are returned in arbitrary order, not calendar order~~ — fixed. Sorted by `DayOfWeek.getValue()` before mapping, verified through a real save-then-fetch round trip (`WorkoutPlanIntegrationTest`).
- ~~`POST /meals/copy` duplicates food when called twice~~ — fixed. A target meal that already has items is left untouched rather than appended to.
