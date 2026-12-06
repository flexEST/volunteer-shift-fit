#!/bin/sh
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
run() {
 status=0
 java ShiftFit.java "$1" "$2" > "$tmp/out" 2> "$tmp/err" || status=$?
 [ "$status" -eq "$3" ]
}
run examples/volunteers.tsv examples/slots.tsv 0
grep -q 'coverage: 3/3' "$tmp/err"
grep -q "$(printf '01-gate\tAM\tcheckin\tBlair\tassigned')" "$tmp/out"
cp "$tmp/out" "$tmp/expected"
{ head -1 examples/volunteers.tsv; tail -n +2 examples/volunteers.tsv | sort -r; } > "$tmp/vol"
{ head -1 examples/slots.tsv; tail -n +2 examples/slots.tsv | sort -r; } > "$tmp/slots"
run "$tmp/vol" "$tmp/slots" 0
cmp "$tmp/out" "$tmp/expected"
{ cat examples/slots.tsv; printf '04-sound\tAM\tsound\n05-gate\tAM\tcheckin\n'; } > "$tmp/more"
run examples/volunteers.tsv "$tmp/more" 1
grep -q 'coverage: 3/5' "$tmp/err"
grep -q 'no_eligible_volunteer' "$tmp/out"
grep -q 'capacity_conflict' "$tmp/out"
printf 'volunteer\tmax_shifts\tskills\trounds\nSolo\t1\tsetup,checkin\tAM,PM\n' > "$tmp/one"
run "$tmp/one" examples/slots.tsv 1
grep -q 'coverage: 1/3' "$tmp/err"
{ cat examples/slots.tsv; tail -1 examples/slots.tsv; } > "$tmp/dup"
run examples/volunteers.tsv "$tmp/dup" 2
grep -q 'duplicate slot' "$tmp/err"
[ ! -s "$tmp/out" ]
sed 's/AM,PM/AM,EV/' "$tmp/one" > "$tmp/invalid"
run "$tmp/invalid" examples/slots.tsv 2
grep -q 'unknown round' "$tmp/err"
printf '6 CLI scenarios passed\n'
