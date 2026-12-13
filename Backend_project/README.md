# Interview Slot Management System – Backend (FSD-27)

## 1. Project Overview
REST API that lets **recruiters** publish interview slots and **candidates** book them.
All data lives in MongoDB and every API response is computed from the live database state.

**Critical business rule:** a candidate can have only **one active interview slot** at a time.
Any attempt to book a second one is rejected with `409 Conflict`.

How the rule is enforced (defence in depth):
1. `POST /api/bookings` checks for an existing `ACTIVE` booking and rejects the request.
2. The slot is claimed with an atomic `findOneAndUpdate` (`AVAILABLE → BOOKED`), so two candidates cannot take the same slot.
3. A **unique partial index** on `bookings { candidate }` where `status = ACTIVE` makes MongoDB itself reject duplicates, even if two requests from the same candidate arrive at the same instant. The slot claim is rolled back in that case.
4. A booking whose slot has already ended is automatically marked `COMPLETED`, so it stops counting as "active". Cancelling a booking frees the slot.

## 2. Tech Stack
- Node.js (>= 18), Express 4
- MongoDB with Mongoose 8
- JWT (`jsonwebtoken`) + `bcryptjs` for password hashing
- `helmet`, `cors`, `morgan`, `dotenv`

## 3. User Roles & Permissions
| Action | CANDIDATE | RECRUITER |
|---|:---:|:---:|
| Register / login | ✅ | ✅ |
| View available slots | ✅ (upcoming, available only) | ✅ (own slots, all statuses) |
| Create / update / delete slots | ❌ | ✅ (only AVAILABLE slots) |
| Book a slot | ✅ | ❌ |
| View own booking status / history | ✅ | ❌ |
| Cancel own booking | ✅ | ❌ |
| View all candidate bookings | ❌ | ✅ (bookings on own slots) |

All endpoints except register, login and health require `Authorization: Bearer <token>`.
Wrong role → `403`, missing/invalid token → `401`.

## 4. API Endpoints
Base URL: `/api`

### Auth
| Method | Endpoint | Access | Body |
|---|---|---|---|
| POST | `/auth/register` | Public | `{ name, email, password (min 6), role: "CANDIDATE" \| "RECRUITER" }` |
| POST | `/auth/login` | Public | `{ email, password }` |
| GET | `/auth/me` | Any logged in user | – |

Register/login response: `{ success, token, user }`

### Slots
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/slots` | RECRUITER | Create slot. Body: `{ startTime, endTime, title?, notes? }` (ISO 8601, e.g. `2026-12-20T10:00:00+05:30`). Must be in the future, `endTime > startTime`, no overlap with the recruiter's other slots |
| GET | `/slots` | CANDIDATE / RECRUITER | Candidate: upcoming available slots. Recruiter: own slots, optional `?status=AVAILABLE\|BOOKED` |
| GET | `/slots/:id` | CANDIDATE / RECRUITER | Slot details |
| PUT | `/slots/:id` | RECRUITER | Update an AVAILABLE slot (`409` if booked) |
| DELETE | `/slots/:id` | RECRUITER | Delete an AVAILABLE slot (`409` if booked) |

### Bookings
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/bookings` | CANDIDATE | Book a slot. Body: `{ slotId }`. `409` if candidate already has an active slot or the slot is taken |
| GET | `/bookings/my` | CANDIDATE | Booking history with status (`ACTIVE`, `CANCELLED`, `COMPLETED`) |
| GET | `/bookings/my/active` | CANDIDATE | Current booking status: `{ hasActiveBooking, booking }` |
| PATCH | `/bookings/:id/cancel` | CANDIDATE | Cancel own active booking (slot becomes available again) |
| GET | `/bookings` | RECRUITER | All bookings on own slots, optional `?status=` |

### Misc
| Method | Endpoint | Description |
|---|---|---|
| GET | `/health` | Service + database connection status |

### Status codes
`200/201` success · `400` validation error · `401` unauthenticated · `403` wrong role · `404` not found · `409` business-rule / conflict

### Example flow
```bash
# 1. recruiter registers and creates a slot
curl -X POST $API/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Rita","email":"rita@x.com","password":"secret1","role":"RECRUITER"}'
curl -X POST $API/api/slots -H "Authorization: Bearer $RECRUITER_TOKEN" -H "Content-Type: application/json" \
  -d '{"startTime":"2026-12-20T10:00:00+05:30","endTime":"2026-12-20T10:30:00+05:30"}'

# 2. candidate books it
curl -X POST $API/api/bookings -H "Authorization: Bearer $CANDIDATE_TOKEN" -H "Content-Type: application/json" \
  -d '{"slotId":"<slot id>"}'

# 3. second booking by same candidate -> 409
```

## 5. Database Schema (MongoDB / Mongoose)

**users**
| Field | Type | Notes |
|---|---|---|
| name | String | required |
| email | String | required, unique, lowercase |
| password | String | bcrypt hash, never returned |
| role | String | `CANDIDATE` \| `RECRUITER` |
| createdAt / updatedAt | Date | auto |

**slots**
| Field | Type | Notes |
|---|---|---|
| recruiter | ObjectId → users | owner |
| title, notes | String | optional |
| startTime, endTime | Date | required |
| status | String | `AVAILABLE` \| `BOOKED` |
| bookedBy | ObjectId → users \| null | set while booked |

Index: `{ status, startTime }`

**bookings**
| Field | Type | Notes |
|---|---|---|
| candidate | ObjectId → users | |
| recruiter | ObjectId → users | slot owner |
| slot | ObjectId → slots | |
| slotEndTime | Date | used to auto-complete past bookings |
| status | String | `ACTIVE` \| `CANCELLED` \| `COMPLETED` |
| cancelledAt | Date \| null | |

Indexes (unique + partial, `status = "ACTIVE"`): `{ candidate }` → one active booking per candidate, `{ slot }` → one active booking per slot.

## 6. Run Locally
Prerequisites: Node.js >= 18 and MongoDB (local or Atlas).

```bash
git clone <your-repo-url>
cd interview-slot-management-backend
npm install
cp .env.example .env      # then edit the values
npm run dev               # or: npm start
```
API runs on `http://localhost:5000`; check `http://localhost:5000/api/health`.

### Environment variables
| Variable | Description |
|---|---|
| `PORT` | Server port (default 5000) |
| `NODE_ENV` | `development` / `production` |
| `MONGO_URI` | MongoDB connection string (required) |
| `JWT_SECRET` | Secret for signing tokens (required) |
| `JWT_EXPIRES_IN` | Token lifetime, e.g. `1d` |
| `CORS_ORIGIN` | Comma separated allowed frontend origins, or `*` |

## 7. Deployment (Render + MongoDB Atlas)
1. Create a free MongoDB Atlas cluster, add a database user and allow network access (`0.0.0.0/0` for Render). Copy the connection string.
2. On Render create a **Web Service** from this repo (branch `main`): Build `npm install`, Start `npm start`.
3. Add the environment variables above (`MONGO_URI`, `JWT_SECRET`, `JWT_EXPIRES_IN`, `CORS_ORIGIN` = your frontend URL, `NODE_ENV=production`).
4. Verify `https://<your-service>.onrender.com/api/health` returns `database: connected`.

## 8. Live Links
- Frontend: Not included in this submission (backend-only assignment)
- Backend: https://approval-workflow-api-0u1i.onrender.com
- Health check: https://approval-workflow-api-0u1i.onrender.com/api/health

## 9. Folder Structure
```
server.js
src/
  app.js
  config/        env.js, db.js
  controllers/   authController, slotController, bookingController
  middleware/    auth (JWT + RBAC), error
  models/        User, Slot, Booking
  routes/        authRoutes, slotRoutes, bookingRoutes
  services/      bookingService
  utils/         ApiError, asyncHandler, constants, token
```

## 10. Git Branches
- `main` – stable, deployable code
- `development` – integration branch
- `features` – feature work (auth, slots, bookings)
