# Back2U

Students waste time asking around campus for lost items because there is no single place to see what has been lost or found.

## Team

One-person team, so all roles are held by one person.

| Name | Roles |
|---|---|
| Hzkiyas Kebede (Hzk-bk) | Product Owner, Tech Lead, Developer, QA/DevOps |

## MVP features

| # | Feature | Delivered in |
|---|---|---|
| 1 | Register and log in with email and password | Sprint 1 |
| 2 | Browse the list of lost and found items | Sprint 1 |
| 3 | Post a lost or found item | Sprint 1 |
| 4 | Open item details | Sprint 1 |
| 5 | Edit or delete my own post | PR #15 |
| 6 | Mark an item as returned | PR #16 |

## Features

- **Accounts:** register and log in with email and password. Input is validated, and the session is kept after a restart.
- **My items:** a list of the items I posted, with search by title and a switch to hide returned items.
- **Post an item:** lost or found, with title, description, category, location (required for a found item) and date.
- **Details, edit and delete:** open an item, change it, or delete it after a confirmation that names the item.
- **Returned items:** mark an item as returned and reopen it later. Returned items show a strike-through and a label.
- **Server-side review:** every new item starts as *Pending*. A Cloud Function then sets it to *Confirmed*, or to *Rejected* with a reason, using the rule "at most 5 new items per user per 24 hours, and no duplicate title from the same user within 24 hours". The app cannot confirm an item itself, because the access rules forbid it.
- **Usable by everyone:** screens scroll in landscape and with a large font, buttons are named for screen readers, and every screen has loading, empty and error states.

| Log in | Register | New item |
|:---:|:---:|:---:|
| <img src="docs/screenshots/login.png" width="220" alt="Login screen"> | <img src="docs/screenshots/register.png" width="220" alt="Register screen"> | <img src="docs/screenshots/new-item-form.png" width="220" alt="New item form"> |

| Confirmed item | Rejected item with reason | Item details | Search and returned item |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/list-confirmed.png" width="170" alt="List with a confirmed item"> | <img src="docs/screenshots/list-rejected.png" width="170" alt="List with a rejected item and its reason"> | <img src="docs/screenshots/item-detail.png" width="170" alt="Item details"> | <img src="docs/screenshots/list-search-returned.png" width="170" alt="Search and a returned item"> |

## Features

- **Accounts:** register and log in with email and password. Input is validated, and the session is kept after a restart.
- **My items:** a list of the items I posted, with search by title and a switch to hide returned items.
- **Post an item:** lost or found, with title, description, category, location (required for a found item) and date.
- **Details, edit and delete:** open an item, change it, or delete it after a confirmation that names the item.
- **Returned items:** mark an item as returned and reopen it later. Returned items show a strike-through and a label.
- **Server-side review:** every new item starts as *Pending*. A Cloud Function then sets it to *Confirmed*, or to *Rejected* with a reason, using the rule "at most 5 new items per user per 24 hours, and no duplicate title from the same user within 24 hours". The app cannot confirm an item itself, because the access rules forbid it.
- **Usable by everyone:** screens scroll in landscape and with a large font, buttons are named for screen readers, and every screen has loading, empty and error states.

| Log in | Register | New item |
|:---:|:---:|:---:|
| <img src="docs/screenshots/login.png" width="220" alt="Login screen"> | <img src="docs/screenshots/register.png" width="220" alt="Register screen"> | <img src="docs/screenshots/new-item-form.png" width="220" alt="New item form"> |

| Confirmed item | Rejected item with reason | Item details | Search and returned item |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/list-confirmed.png" width="170" alt="List with a confirmed item"> | <img src="docs/screenshots/list-rejected.png" width="170" alt="List with a rejected item and its reason"> | <img src="docs/screenshots/item-detail.png" width="170" alt="Item details"> | <img src="docs/screenshots/list-search-returned.png" width="170" alt="Search and a returned item"> |

## Data model

### Collection `categories` (read-only reference data)

| Field | Type | Set by | Notes |
|---|---|---|---|
| name | string | Admin (Firebase console) | Display name, for example "Keys" |
| sortOrder | number | Admin (Firebase console) | Order of categories in the picker |

The document ID is the category ID (for example `keys`).

### Collection `items`

| Field | Type | Set by | Notes |
|---|---|---|---|
| ownerId | string | App | UID of the logged-in user |
| title | string | User | Required, 3 to 60 characters |
| description | string | User | Optional, up to 300 characters |
| type | string | User | "lost" or "found" |
| categoryId | string | User | Picked from `categories` |
| categoryName | string | App | Copied from the chosen category |
| location | string | User | Free text, required for "found" items |
| dateOccurred | timestamp | User | When it was lost or found, not in the future |
| status | string | App | "open" by default, "returned" (set by the user in E5) |
| reviewStatus | string | App on create, then server | "pending" when the app creates or edits (title) an item, "confirmed" or "rejected" set only by the Cloud Function |
| rejectReason | string | Server | Readable reason when rejected, empty otherwise |
| createdAt | timestamp | Server | Server timestamp when created |
| updatedAt | timestamp | Server | Server timestamp on every edit |
Each item points to one category through `categoryId`, which is the document ID in `categories`.

## Architecture

```mermaid
flowchart LR
    A[Android app<br/>Kotlin + Compose] -->|Auth SDK| B[Firebase Authentication]
    A -->|Firestore SDK| C[(Cloud Firestore)]
    D[Cloud Function<br/>reviewItem] -->|Admin SDK| C
    C -->|document written| D
```

The app uses three layers for authentication: a repository that talks to Firebase (`data`), validation and a ViewModel (`domain`, `ui/auth`), and Compose screens with navigation (`ui`).

## Tech stack

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Navigation | Navigation Compose |
| Authentication | Firebase Authentication (email and password) |
| Database | Cloud Firestore (location eur3, Europe) |
| Architecture | MVVM with a repository layer |
| Server-side logic | Cloud Functions 2nd gen (TypeScript, Node 22), run locally in the Firebase Emulator Suite |
| Tests | JUnit 4 and kotlinx-coroutines-test (app), node:test (functions) |
| CI | GitHub Actions (unit tests of the app and of the functions) |
| Async | Kotlin coroutines and Flow |
| Build | Gradle (Kotlin DSL, version catalog), minSdk 26 |

## How to run

The whole backend runs locally in the Firebase Emulator Suite, so no paid plan and no cloud account are needed.

**Requirements:** Android Studio (latest stable, with SDK platform 37 and an emulator), Node.js LTS, JDK 21 (Android Studio's `jbr` folder works) and firebase-tools (`npm install -g firebase-tools`).

1. Clone the repository and open it in Android Studio.
2. Install the Cloud Function dependencies (terminal 1, project root):
   ```
   npm --prefix functions install
   npm --prefix functions run build:watch
   ```
3. Start the emulators (terminal 2, project root). If Java 21 is not your default Java, set `JAVA_HOME` first:
   ```
   firebase emulators:start --project back2u-9e284
   ```
   The Emulator UI is at http://localhost:4000 (Authentication, Firestore, Functions logs).
4. Load the seed data: the `categories` collection and two test users (terminal 3):
   ```
   npm --prefix functions run seed
   ```
   Test users: `alice@back2u.test` and `bob@back2u.test`, both with the password `Test1234!`.
5. Run the app in Android Studio on an **Android emulator** (debug build). Debug builds use the emulators automatically (`BuildConfig.USE_EMULATORS`, host 10.0.2.2). Log in as alice or bob.

Release builds use the cloud Firebase project (`google-services.json` in `app/`). A debug build can use the cloud instead with the Gradle property `-PuseCloud`.

## How to run the tests

- App (local unit tests, no device needed): `.\gradlew.bat testDebugUnitTest` (Windows) or `./gradlew testDebugUnitTest`.
- Cloud Function: `npm --prefix functions test`.
- Access-rule scenarios 1–11 (against the Firestore emulator; stop the dev emulators first, because both use port 8080):
  ```
  firebase emulators:exec --only firestore --project back2u-rules-test "npm --prefix functions run test:rules"
  ```

Both run on every pull request in GitHub Actions.

## Server-side logic

The Cloud Function `reviewItem` (`functions/src/index.ts`) runs on every write to `items/{itemId}`. The business rule is in `functions/src/review.ts`: **a user may post at most 5 items per 24 hours and may not post an item with the same title twice within 24 hours.** It needs the user's other items, so access rules cannot check it.

- A new or edited item is `pending`. The function sets `confirmed`, or `rejected` with a readable `rejectReason`, and updates `updatedAt`.
- It ignores items that are not `pending`, so its own update does not start it again (no loop).
- Two conflicting pending items: the one created earlier wins, the document id breaks a tie, so exactly one is confirmed.
- Every decision is logged once with the item id (Emulator UI, Logs).

## Access rules

`firestore.rules` is enforced by Firestore, not by the app:

- Read, update and delete only for the owner. Create only with your own `ownerId`.
- `ownerId` and `createdAt` cannot change. `createdAt` and `updatedAt` must be the server time, so the client cannot fake them. Only the listed fields with the right types and limits are allowed.
- On create, `reviewStatus` must be `pending`. The client can never set `confirmed` or `rejected` or change `rejectReason`. It can only keep the review status or set it back to `pending`, and it must set `pending` when the title changes.
- `categories` is readable when signed in and writable by nobody from the app.

## Known limitations

- Each user sees only their own items, because the access rules allow reading only the owner's documents.
- The Cloud Function runs in the emulator only (deploying functions needs a paid plan). The release build in the cloud project does not run the server-side check.

## Definition of Done

A story is done when it is merged to main through a reviewed PR, works on the emulator with two different accounts, does not crash on invalid input and its issue is closed. This is a one-person team, so the review is a self-review comment on the PR.

