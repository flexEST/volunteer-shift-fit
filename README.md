# Volunteer Shift Fit

Find the maximum coverage for a volunteer rota given qualifications, available rounds and each person's shift cap. Unlike a first-fit spreadsheet, the matcher can move an earlier assignment when that frees a scarce volunteer for another role.

## Run

Use Java 17+ (no dependencies):

```sh
java ShiftFit.java examples/volunteers.tsv examples/slots.tsv
sh test.sh
```

The synthetic demo fills all three jobs: Blair handles the gate while Alex takes the rig in the same round. Each output row includes slot, round, skill, assigned ID, and status. Coverage goes to stderr. Exit 0 means full coverage, 1 means some jobs remain uncovered, and 2 means invalid input or a file error.

## Input

TSV files need the literal header from the respective examples. One row represents one person or one staffed position; use distinct slot IDs when a role needs multiple people. Comma-separated skills and rounds are exact identifiers without spaces; empty lists are accepted. IDs use ASCII letters, digits, underscore, dot or hyphen, beginning with a letter or digit. Both inputs are limited to 200 data lines and 256,000 bytes.

Rounds represent disjoint periods you define. Concurrent positions must share a round. There is at most one assignment per person per round. The app does not know calendar times and does not detect overlap between different round IDs. Empty slots show either `no_eligible_volunteer` (no available qualified person with nonzero cap) or `capacity_conflict` (some candidate exists but not enough capacity in the returned maximum matching).

An integral max-flow graph goes from each volunteer's overall cap through their one-seat round gates to qualified openings. Inputs are sorted by identifiers and ties resolve deterministically, not by a fairness or preference score. No personal data is uploaded by this program.
