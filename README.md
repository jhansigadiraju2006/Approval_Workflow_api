# Interview Slot Management System – Backend (FSD-27)

REST API where **recruiters** publish interview slots and **candidates** book them.

**Business rule:** a candidate can have only **one active interview slot** at a time.

## Live Links

- **Frontend:** Not included in this submission (backend-only assignment)
- **Backend:** https://interview-slot-backend.onrender.com
- **Health check:** https://interview-slot-backend.onrender.com/api/health

## Tech Stack

Node.js (18+), Express 4, MongoDB with Mongoose 8, JWT, bcryptjs, helmet, cors, morgan, dotenv

## API Endpoints

Base URL: `https://interview-slot-backend.onrender.com`

| # | Method | Endpoint | Access | Description |
|---|---|---|---|---|
| 1 | GET | `/` | Public | API welcome message |
| 2 | GET | `/api/health` | Public | Server and database status |
| 3 | POST | `/api/auth/register` | Public | Register a user |
| 4 | POST | `/api/auth/login` | Public | Log in and get a token |
| 5 | GET | `/api/auth/me` | Logged in | Current user |
| 6 | GET | `/api/slots` | Both roles | List slots |
| 7 | GET | `/api/slots/:id` | Both roles | Get one slot |
| 8 | POST | `/api/slots` | Recruiter | Create a slot |
| 9 | PUT | `/api/slots/:id` | Recruiter | Update own available slot |
| 10 | DELETE | `/api/slots/:id` | Recruiter | Delete own available slot |
| 11 | POST | `/api/bookings` | Candidate | Book a slot |
| 12 | GET | `/api/bookings/my` | Candidate | Own booking history |
| 13 | GET | `/api/bookings/my/active` | Candidate | Own active booking |
| 14 | PATCH | `/api/bookings/:id/cancel` | Candidate | Cancel own booking |
| 15 | GET | `/api/bookings` | Recruiter | Bookings on own slots |

Protected endpoints need this header:

```
Authorization: Bearer <token>
```

## Request Details

### Register – `POST /api/auth/register`

```json
{
  "name": "Rita",
  "email": "rita@example.com",
  "password": "secret123",
  "role": "RECRUITER"
}
```

`role` is `RECRUITER` or `CANDIDATE`. Password needs at least 6 characters. Returns `201` with `{ success, token, user }`.

### Login – `POST /api/auth/login`

```json
{ "email": "rita@example.com", "password": "secret123" }
```

Returns `{ success, token, user }`.

### Create slot – `POST /api/slots`

```json
{
  "title": "Technical Round",
  "notes": "Node.js and MongoDB",
  "startTime": "2027-01-15T10:00:00+05:30",
  "endTime": "2027-01-15T10:30:00+05:30"
}
```

`title` (max 150) and `notes` (max 500) are optional. `startTime` must be in the future, `endTime` must be later, and a recruiter's slots cannot overlap.

### Update slot – `PUT /api/slots/:id`

Send only the fields to change. Booked slots cannot be updated or deleted.

```json
{ "title": "HR Round" }
```

### List slots – `GET /api/slots`

- Candidates see upcoming available slots.
- Recruiters see their own slots and can filter with `?status=AVAILABLE` or `?status=BOOKED`.

### Book slot – `POST /api/bookings`

```json
{ "slotId": "<slot id>" }
```

Returns `409` if the candidate already has an active booking or the slot is not available.

### Recruiter bookings – `GET /api/bookings`

Optional filter: `?status=ACTIVE`, `CANCELLED` or `COMPLETED`.

## Error Responses

```json
{ "success": false, "message": "Slot not found" }
```

| Code | Meaning |
|---|---|
| 400 | Invalid input |
| 401 | Missing or invalid token, or wrong login details |
| 403 | Role not allowed |
| 404 | Route or record not found |
| 409 | Conflict or business rule violation |
| 500 | Server error |

The health check returns `503` when the database is disconnected.

## Quick Test

```bash
API=https://interview-slot-backend.onrender.com

# 1. Register a recruiter and a candidate (copy each token from the response)
curl -X POST $API/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Rita","email":"rita@example.com","password":"secret123","role":"RECRUITER"}'
curl -X POST $API/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Chris","email":"chris@example.com","password":"secret123","role":"CANDIDATE"}'

# 2. Recruiter creates a slot
curl -X POST $API/api/slots -H "Authorization: Bearer $RECRUITER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"startTime":"2027-01-15T10:00:00+05:30","endTime":"2027-01-15T10:30:00+05:30"}'

# 3. Candidate books it
curl -X POST $API/api/bookings -H "Authorization: Bearer $CANDIDATE_TOKEN" \
  -H "Content-Type: application/json" -d '{"slotId":"<slot id>"}'
```

If an email is already registered, use a different one or log in.

## How the One-Booking Rule Works

1. The API checks for an existing `ACTIVE` booking.
2. The slot is claimed atomically (`AVAILABLE` → `BOOKED`).
3. Unique partial indexes allow one active booking per candidate and per slot, even with simultaneous requests.
4. Past bookings are marked `COMPLETED` when bookings are next accessed. Cancelling a booking frees the slot.

## Database Models

| Collection | Main fields |
|---|---|
| users | `name`, `email` (unique), `password` (hashed), `role` |
| slots | `recruiter`, `title`, `notes`, `startTime`, `endTime`, `status`, `bookedBy` |
| bookings | `candidate`, `recruiter`, `slot`, `slotEndTime`, `status`, `cancelledAt` |

## Run Locally

You need Node.js 18+ and MongoDB (local or Atlas).

```bash
cd Backend_project
npm install
cp .env.example .env   # then edit the values
npm run dev            # or: npm start
```

The API runs at `http://localhost:5000`.

| Variable | Description |
|---|---|
| `PORT` | Server port (default `5000`) |
| `NODE_ENV` | `development` or `production` |
| `MONGO_URI` | MongoDB connection string (required) |
| `JWT_SECRET` | Token signing secret (required) |
| `JWT_EXPIRES_IN` | Token lifetime (default `1d`) |
| `CORS_ORIGIN` | Allowed origins, comma separated, or `*` |

## Folder Structure

```
Backend_project/
├── server.js
├── package.json
├── .env.example
└── src/
    ├── app.js
    ├── config/
    ├── controllers/
    ├── middleware/
    ├── models/
    ├── routes/
    ├── services/
    └── utils/
```
