---
name: service-functions
description: Maintain the functions service. Use when changing its source, tests or delivery. Do not use for work unrelated to this service.
---

# functions service

Node 22 scheduled Firebase pilot. Server-only reviewed pools, transaction claims and FCM acceptance are defined in index.js. Keep Firestore denied to clients until ownership tests exist. Install with npm ci in functions. Do not deploy before approval of a project, provider licences and staging tests. No AI keys needed. Disable scheduling first on rollback.

Owner is theharithsa. See [contract](../../docs/statify.md) and [continuation](continuation.md). No telemetry integration or migration yet. Revert the source PR to roll back.

Run `npm --prefix functions test` from the repository root.
