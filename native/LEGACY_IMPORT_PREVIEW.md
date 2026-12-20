# Legacy AtlasCraft import

Preferences opens the system file picker for the old Capacitor/SQL.js export.
The preview shows counts and skip reasons without writing anything. Select
a new or matching archive explicitly, review adds, matches and conflicts,
then confirm. There is no automatic lineage choice or background import.

The reader only accepts the checked schema (user_version 0, one profile,
five known tables and indexes) in [src/db/sqlite.ts](../src/db/sqlite.ts).
Files are limited to 8 MiB and opened read-only after bounded private staging.
The stage is deleted on normal completion, failure and cancellation. No URI
grant or pending import confirmation is saved. OS-kill staging cleanup and
the wider provider failure matrix have not been exercised.

The seven old practice modes and 195 country IDs map explicitly. Unfinished
attempts remain historical evidence; study marks keep unknown timing. Old
scores, counters and badge counts never award current XP, mastery, streak,
or Practice eligibility. The confirmation rechecks reviewed counts in a
Room transaction. Exact-file receipts and lineage-scoped record IDs prevent
duplicate imports; changed old answers are counted as conflicts, not
replaced. Different old profiles require explicitly separate archives.

Schema 10 keeps sources, receipts, sessions, attempts and study marks separate
from current progress, includes them in full backups, and reads older supported
native envelopes. They are not included in the standalone progress ZIP.
Preferences shows archived aggregates rather than exposing raw answers.

Evidence: the disposable API 37 emulator previewed a synthetic export built
from the original TypeScript SQL, canceled without adding rows, applied it
after explicit confirmation, reopened the archive after restart, refused
the exact file, and accepted only new rows from a later synthetic revision.
The conflicting old answer was skipped. Room tests cover unchanged native
progress, v9 migration, duplicate/rollback behavior, stale review refusal
and lossless test backup round trip. No real profile files or physical devices
were used. Signed candidate and cross-device restore validation remain open.
