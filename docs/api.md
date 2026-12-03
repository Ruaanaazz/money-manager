# REST API

All paths below start with `/api/v1.0`. Protected requests require `Authorization: Bearer <token>`. A token expires after two hours. The React workspace returns to sign-in when an authenticated request receives HTTP 401.

| Method and path | Purpose |
| --- | --- |
| GET `/actuator/health` | Public readiness check |
| POST `/auth/register` | Register with `name`, `email`, `password`. Returns 201. |
| POST `/auth/activate` | Activate with `token` and the registration `password`. Returns 204. |
| POST `/auth/login` | Sign in with `email`, `password`. Returns a token and profile. |
| GET, PUT `/profile` | Read or update the current profile. PUT takes `name`. |
| POST `/profile/avatar` | Multipart `file`, PNG or JPEG up to 1 MB and 2048 × 2048 pixels. |
| GET, POST `/categories` | List categories or create one with `name` and `kind`. |
| PUT, DELETE `/categories/{id}` | Edit or delete an owned category. In-use categories cannot be deleted. |
| GET, POST `/transactions` | List, filter, sort, or create a transaction. |
| GET, PUT, DELETE `/transactions/{id}` | Read, edit, or delete an owned transaction. |
| GET `/filter` | Alias for the transaction list. |
| GET `/dashboard?month=2026-12` | All-time balance, monthly KPIs, recent activity and reports. |
| GET `/notifications` | Contextual account onboarding notices. |
| GET `/transactions/export` | Download an XLSX of matching transactions. |
| POST `/transactions/export/email` | Send the matching XLSX to the signed-in account’s email. |

For categories and transactions, `kind` is `INCOME` or `EXPENSE`. A transaction JSON body looks like this.

```json
{
  "title": "Monthly salary",
  "kind": "INCOME",
  "categoryId": 1,
  "amount": "45000.00",
  "date": "2026-12-01",
  "note": ""
}
```

List and export filters accept `search`, `kind`, `categoryId`, `from` and `to`. Search covers the title and note. Date boundaries are inclusive and use `YYYY-MM-DD`. The list additionally accepts zero-based `page`, `size` up to 100, `sort` as `date`, `title`, or `amount`, and `direction` as `asc` or `desc`. Exports can contain up to 10,000 records.

Validation errors expose an `errors` map alongside the problem detail. Conflicting updates return 409 and temporary mail delivery failures return 503.
