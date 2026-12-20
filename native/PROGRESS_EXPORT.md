# AtlasCraft progress data export

Choose **Preview progress export** in Preferences. The preview counts saved study
facts, attempts (including recorded omissions), current skill reviews, and both
active and archived saved sets. Then select an Android document destination.
A selected folder may sync using its own provider. This ZIP is not encrypted,
and is not a backup or import format. Use **Back up and restore AtlasCraft** to
transfer a complete profile. For safety, the export is first staged privately.
If a provider reports a partial write, delete that incomplete ZIP and retry.

The UTF-8 ZIP format is atlas-progress-v1: manifest.json plus five CSV tables.
The JSON manifest names each file, lists its ordered columns and row count,
and includes JSON rows. Its dataset block records Natural Earth and World Bank
editions and SHA-256 digests of the actual catalog assets in the installed app.
Digests identify the data edition and do not certify redistribution rights.

| File | Meaning |
| --- | --- |
| study_facts.csv | Canonical studied skill and subject IDs; earliest recorded introduction |
| attempts.csv | Practice or early-native capital history; overlapping review and practice rows count once, and review-only omissions are included |
| skill_review.csv | Current correct/incorrect counts, streak, schedule, and recorded qualification day; one row per canonical skill |
| sets.csv | Export-local row number, mode and scope keys, fixed length if any, and archived status |
| activity.csv | Attempt, correct, earned XP, and session completion counts by day and basis |

Optional display name, timestamps, detailed answers and set labels are off by
default and re-confirmed on a subsequent export. The export never contains
account identifiers, raw session identifiers, frozen question snapshots, guess
history, reminder preferences, or the automatic backup destination. Dates use
stored local day when known, otherwise a UTC date based on the recorded instant;
day_basis labels the difference. Opt-in exact timestamps are ISO 8601 UTC.
Historic unknown values are JSON null. CSV represents null with an empty cell.
Question mode records mode, separate from outer session mode. Answer format
describes the question kind when recorded, not which input control was used.
Response durations and totals are milliseconds. XP is measured in AtlasCraft XP.

CSV text fields are quoted, internal quote characters doubled, and records end
with CRLF. Formula-like text (including invisible leading control/format
characters before operators) is prefixed with an apostrophe for spreadsheets.
JSON retains the original chosen strings; do not strip a leading apostrophe
heuristically. Scope keys are a JSON array in one CSV cell. The manifest's
restore_compatible field is always false.

The implementation rejects exports above its row/serialization limits without
modifying saved progress. Native full-backup compatibility, legacy SQLite
import, and passphrase-protected backups are separate features. This export does
not change them.
