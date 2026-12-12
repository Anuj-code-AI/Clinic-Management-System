# Phase 02 — Walk-in registration and queue

## Workflow
1. Staff submits patient details.
2. Find the correct existing Patient or create one.
3. Allocate next daily number with `DailyQueueNumberAllocator`.
4. Create QueueEntry: Patient set, Appointment null, `source=WALK_IN`, `status=WAITING`, queue date and allocated integer.
5. Commit Patient changes, counter increment and QueueEntry in one transaction.

## API outline
| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/v1/queue/walk-in` | Authorized staff/doctor |
| GET | `/api/v1/queue/today` | Authorized staff/doctor |
| GET | `/api/v1/queue/{id}` | Authorized staff/doctor |

Phone number alone is not a unique patient identity. Family members may share a number; do not silently merge records. Never use `COUNT(*)+1` or `MAX(queue_number)+1` for allocation.
