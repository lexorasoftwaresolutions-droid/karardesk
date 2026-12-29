# Property Renewal Manager – API

Spring Boot 3.3 · Java 21 (LTS) · PostgreSQL · Flyway · MapStruct · Spring Security (JWT)

Serves the React front-end. Base path: `/api` (so the front-end's default `http://localhost:8080/api` works unchanged).

## Run locally

```bash
docker compose up --build          # PostgreSQL + API on http://localhost:8080/api
# or: start PostgreSQL yourself, then
BOOTSTRAP_ADMIN_PASSWORD='Admin@12345' JWT_SECRET='<32+ characters>' mvn spring-boot:run
mvn test                           # unit tests (no database needed)
```

On an empty database the app creates the first organization and an admin user from `BOOTSTRAP_ADMIN_USERNAME` /
`BOOTSTRAP_ADMIN_PASSWORD` (nothing is created if the password is not set). Log in with it, then create other users in the
Admin Panel.

## Configuration (environment variables – 12-factor, cloud friendly)

| Variable | Purpose | Default |
|---|---|---|
| `PORT` | HTTP port | 8080 |
| `DATABASE_URL` / `DATABASE_USERNAME` / `DATABASE_PASSWORD` | PostgreSQL | localhost |
| `JWT_SECRET` | token signing key, **32+ chars, always override** | dev value |
| `JWT_EXPIRATION_MINUTES` | token lifetime | 480 |
| `CORS_ALLOWED_ORIGINS` | comma-separated front-end origins | localhost:5173,3000 |
| `APP_TIME_ZONE` | business time zone for "today" and scheduler times | Asia/Kolkata |
| `EXPIRING_SOON_DAYS` | window for the dashboard "expiring soon" number | 60 |
| `BOOTSTRAP_*` | first organization / admin (see above) | – |

Cloud notes: stateless (JWT, no server session) so it scales horizontally; Docker image included; graceful shutdown;
health probes at `/api/actuator/health/liveness` and `/readiness`; schema managed by Flyway; all secrets via env.

## Package layout

```
controller/   REST controllers only          dto/request, dto/response   API shapes (records)
service/      interfaces                     entity/                     JPA entities (+ enums/)
service/impl/ implementations                repository/                 Spring Data repositories
mapper/       MapStruct mappers              security/                   JWT filter, DB user details, access rules
scheduler/    reminder scheduler             config/ exception/          wiring, error handling
```

## Security model (checked against the database on every request)

* The JWT only names the user. `DatabaseUserDetailsService` reloads role + module permissions from the DB per request, so
  removing access or deactivating a user takes effect immediately.
* `@PreAuthorize` on every controller method (rules in `AccessRules`): read needs the module permission
  (CLIENTS / PROPERTIES / AGREEMENTS / REMINDERS); create/change also needs role ADMIN or MANAGER (VIEWER is read-only);
  `/admin/**` and `PUT /settings/reminders` are ADMIN only. A unit test fails if an endpoint has no rule.

## Multi-user separation

Every user belongs to an **organization**. Every business row carries `organization_id`. `ADMIN`, `MANAGER`, and `VIEWER`
reads and writes remain scoped to their own organization; a supplied `organizationId` is ignored for these roles.
`SUPER_ADMIN` can read business data across organizations by default or narrow supported reads to one organization with
`?organizationId=<id>`. This applies to the dashboard, client/property/agreement/reminder lists, document checklists,
and read-only entity/document detail lookups. Super-admin writes still use the authenticated user's organization, and
organization-specific reminder settings remain scoped to the current organization. Users created by an admin share that
admin's organization data. Audit columns (`created_by/at`, `modified_by/at`) are filled automatically on every table
(`system` for scheduler/start-up work).

## Tables (3NF, one per function) – see `db/migration/V1__create_schema.sql`

`organizations` · `roles` · `permissions` · `app_users` · `user_permissions` · `client_types` · `clients` ·
`client_addresses` · `properties` · `agreements` · `reminder_settings` · `reminder_setting_days` · `reminders` ·
`code_sequences`. Agreement status is derived from dates (not stored); a property's client is not repeated on agreements.

## Endpoints (all responses `{ "data": ..., "message": "..." }`)

`POST /auth/login` · `GET /dashboard` · `GET|POST /clients`, `GET|PUT|DELETE /clients/{id}` ·
`GET|POST /properties`, `GET|PUT|DELETE /properties/{id}` · `GET /agreements?clientId&propertyId` (both required), `GET /agreements/expired`, `GET /agreements/expiring`, `GET /agreements/{id}`,
`POST /agreements` (`agreementType` NEW | RENEWAL) · `GET /reminders`, `POST /reminders/process-now` ·
`GET /documents/checklist`, `GET /clients/{id}/documents`, `GET /properties/{id}/documents`,
`PUT|GET|DELETE /clients/{id}/documents/{type}[/file]`, `PUT|GET|DELETE /properties/{id}/documents/{type}[/file]` ·
`GET|PUT /settings/reminders` · `GET|POST /admin/users` (`?organizationId=`), `PUT /admin/users/{id}` ·
`GET /admin/organizations` (admins and super admins), `POST /admin/organizations` (super admin only)

Business-data read endpoints accept an optional `organizationId` query parameter where organization filtering applies:
`GET /dashboard`, `/clients` and `/clients/{id}`, `/properties` and `/properties/{id}`, `/agreements` and
`/agreements/{id}` (including `/expired` and `/expiring`), `/reminders`, `/documents/checklist`, and client/property
document checklist and download endpoints. For `SUPER_ADMIN`, omitted or blank means all organizations and an explicit
ID selects one organization. `ADMIN`, `MANAGER`, and `VIEWER` always see their own organization's data, regardless of
the parameter. Reminder settings are not meaningfully aggregatable: `GET /settings/reminders` defaults to the current
organization, while a super admin may select one organization with `?organizationId=<id>`. Non-super-admins remain
scoped to their own organization, and reminder-setting writes stay scoped to the authenticated organization's settings.

## Reminders

A scheduler wakes every minute and runs each reminder day/time when it is due, so changes apply without restart. Each reminder
setting supports multiple lead-day/time pairs for its message template; each pair runs daily at its configured time. A unique
constraint prevents sending the same template twice for an agreement and lead time, even with several instances.
Delivery goes through `ReminderNotificationSender`.

### Organizations, roles and data separation
Roles: `SUPER_ADMIN` (platform: creates organizations/users across organizations and can read business data across them),
`ADMIN` (one organization: users, reminder settings, every module), `MANAGER` (changes records in the modules granted),
`VIEWER` (read only). Every business table carries `organization_id`; the role and organization are loaded from the database
on each request (the JWT only names the user). For business-data read endpoints that accept `organizationId`, a super admin
gets all organizations when it is omitted/blank and one organization when supplied. Other roles always remain scoped to their
own organization, even if they forge this parameter. Reminder settings are organization-specific: the super admin can select
one organization for a read, but an omitted/blank filter uses the super admin's own organization rather than aggregating.
Writes remain scoped to the authenticated organization's settings. Admins cannot
create users elsewhere, create or edit super admins.
Creating an organization also creates its default reminder settings; add its first admin with `POST /admin/users` and `organizationId`.
The first user created from `BOOTSTRAP_ADMIN_PASSWORD` is a `SUPER_ADMIN`; migration V4 promotes the earliest admin of an
existing installation to `SUPER_ADMIN`. Usernames are unique across the whole platform because login does not ask for an organization.

### Documents
Clients hold `OWNER_AADHAAR` and `OWNER_PAN`; properties hold `INDEX_II`. Only PDFs up to 5 MB are accepted (file name,
`%PDF-` signature and size are checked on the server). One document per type; uploading again replaces it. Tables
`documents` (metadata + audit) and `document_files` (bytes, PostgreSQL `bytea`), migration V3. Bytes live in the database so
instances stay stateless in any cloud; for very large volumes swap this for object storage behind `DocumentService`.
Downloads are sent inline with `Cache-Control: no-store`. The dashboard's *documents pending* = required documents
(2 per client, 1 per property) minus uploaded ones. Deleting a client or property removes its documents.

### Edit and delete rules
A client cannot be deleted while it still has properties, and a property cannot be deleted while it has agreements
(agreement history is kept); the API answers 400 with a readable message. A property cannot be moved to another client.
A client's PAN must stay unique inside the organization when editing.

### WhatsApp notification configuration
Per template (admin panel → reminder settings, stored in `reminder_settings`, migration V2 and V5): schedule, lead days,
on/off, country code (default 91), approved message template name and language. Template names must be unique within an
organization. Template placeholders are filled in this order:
`{{1}}` client name, `{{2}}` agreement number, `{{3}}` property, `{{4}}` days left, `{{5}}` end date.
With no template name a plain text message is sent (WhatsApp delivers that only inside the 24-hour customer window).

Per deployment (secrets, never stored in the database):

| Variable | Meaning |
|---|---|
| `WHATSAPP_PROVIDER` | `LOGGING` (default, log only) or `META_CLOUD` (WhatsApp Business Cloud API) |
| `WHATSAPP_PHONE_NUMBER_ID` | Phone number id from the Meta app |
| `WHATSAPP_BUSINESS_ACCOUNT_ID` | WhatsApp Business Account id, used to resolve a configured sender mobile number |
| `WHATSAPP_ACCESS_TOKEN` | Permanent access token (use the platform's secret store) |
| `WHATSAPP_API_VERSION` / `WHATSAPP_API_BASE_URL` | Default `v21.0` / `https://graph.facebook.com` |

When a sender mobile number is selected in reminder settings, the Meta access token must be able to read phone numbers in that WhatsApp Business Account and send messages from them.
The admin screen shows whether the server is really connected. A failed send marks that reminder FAILED with the reason.

## Known limits

- Editing only an address does not refresh the client's "modified by/at" audit fields (only the client row is audited).

* Run with more than one instance? Duplicate reminders are prevented by the DB constraint; add ShedLock if you also want a single scheduler.
* Code numbers (CL-0001, AG-0001) use a row lock per organization; the very first request of a brand-new sequence could race.
