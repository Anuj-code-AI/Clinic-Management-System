# Decision Register

| Topic | Decision |
|---|---|
| Product | Single-clinic Ayurvedic clinic management system |
| Architecture | Layered modular monolith |
| Java | 21 |
| Spring Boot | Previously documented as 4.2.0; verify pom.xml |
| Database | PostgreSQL; previously documented as 17; verify container |
| Schema | Flyway owns DDL; Hibernate `validate` |
| Open Session in View | Disabled |
| Roles | Java enum ADMIN, DOCTOR, STAFF stored in users.role |
| Registration | No public registration |
| User creation | ADMIN creates DOCTOR/STAFF; additional ADMIN creation disabled |
| Initial admin | Environment-controlled bootstrap |
| IDs | UUID for core user/auth entities |
| Refresh token | Opaque token; SHA-256 hash stored |
| Audit actor | Snapshot fields; no FK to users |
| API envelope | `ApiResponse<T>` |
| Patient phone | Not unique; family members may share it |
| Booking | Website-based public booking, today/tomorrow only |
| Doctor/slots | One doctor, 20-minute slots, one booking per slot |
| Timezone | `Asia/Kolkata` for clinic scheduling |
| Queue | Check-in activates queue; booking alone does not |
| Late arrival | Grace-period priority rule does not cancel/delete booking |
| WhatsApp | Doctor-initiated prescription delivery only; OTP for public booking is the verification channel |
| Prescriptions | Structured items; finalized prescription immutable; amendments versioned |
| Dispensing | Separate from prescription finalization |
| Inventory | Batch-aware, no negative stock, FEFO, partial dispensing |

## Superseded designs

- Role entity/RoleSeeder/RoleRepository/roles/user_roles.
- `mustChangePassword` as a current User field.
- Java `enabled` property; current Java property is `active`, mapped to `is_active`.
- WhatsApp appointment booking and automatic appointment reminders.
- Booking confirmation automatically creating queue entry.
