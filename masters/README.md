# masters/

Hand-edited data about masters and their sayings. Read by agents and by the build; the owner edits it.

## quotes.csv

Quote, anecdote and arithmetic cards shown on the season review page (INT-04-07). UTF-8, LF, header row, RFC 4180 quoting
(same reader as `feed/*.csv`).

| Column | Rule |
|---|---|
| `id` | unique, lower-case letters, digits and `-` |
| `kind` | `QUOTE`, `ANECDOTE` or `ARITHMETIC` |
| `text_ko` | shown text, at most 200 characters |
| `text_en` | for documents; not served by the API |
| `speaker_ko` | required for `QUOTE`, empty for the other kinds |

Rules:

- No source and no confidence column. The owner decided on 2026-12-04 that sources do not matter for these cards (PLAN §13). The
  masters library proper (EXT, PLAN §4.12) keeps its source rule.
- Row order is the list order of `GET /api/v1/quotes`.
- Placement: the review page only. A card never enters the turn feed, alerts, rankings or the agent input, because a speaker is
  a proper noun and the feed carries none. `QuoteFeedSeparationTest` checks `feed/*.csv` against this file.
- `feed/check_templates.sql` and `feed/denylist.csv` stay unchanged.
- The `ANECDOTE` card is shown with the tag "anecdote, not evidence"; it is not a finding.
- `build.gradle` copies `masters/*.csv` onto the classpath (`masters/`), and the Dockerfile copies the folder into the build.
