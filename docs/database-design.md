# Database design

```mermaid
erDiagram
    ROLES ||--o{ USERS : authorizes
    USERS ||--o| PATIENTS : represents
    USERS ||--o| DOCTORS : represents
    DEPARTMENTS ||--o{ DOCTORS : includes
    DOCTORS ||--o{ AVAILABILITY_SLOTS : offers
    PATIENTS ||--o{ APPOINTMENTS : requests
    AVAILABILITY_SLOTS ||--o{ APPOINTMENTS : records
    AVAILABILITY_SLOTS o|--o| APPOINTMENTS : reserves
```

Unique email addresses identify users. One-to-one account foreign keys prevent duplicate patient and doctor profiles. A unique doctor and start-time pair prevents duplicate slots. An appointment always retains a slot and conditionally holds a reservation through a separate nullable unique foreign key. A cancelled booking can remain in history while the slot is used by another appointment. All tables carry creation and update timestamps.

