# Capstone Signoff Procedure (Lesson 11)

The lesson 11 materials refer to sections of an internal design document
(`capstone-design-process.md` §8b, §8d, §8e, §9, §10, §11) that apprentices and instructors
don't have. This page sets out the parts of that process the signoff actually uses.

| Lesson reference | What it means here |
|------------------|--------------------|
| §8b "4-tier scale" | Beginning / Developing / Proficient / Advanced. See `cbr-tier-descriptors.md`. |
| §8d "per-competency revision" | Step 4 below. |
| §8e "only the CBR carries the 4-tier scale and supervisor signoff" | The build rubric is Pass / Not yet; the CBR is tiered and signed. |
| §9 "evidence map" | One page, table, one row per competency (6.a, 6.b, 6.c), specific file references, 2–3 sentences of reasoning each. |
| §10 "defensibility test" | Could the supervisor rate the row Proficient from the map and the cited files alone, with no follow-up questions? |
| §11 / "Row 7" | Internal production step where the CBR was written. Not needed by instructors. |
| "CBR change log" | The table in Step 6 below. |

---

## Before the session

**Who scores:** the OJL supervisor of record. If none is assigned, Dana Cole's role is played
by the instructor, and that's recorded in the change log.

- [ ] The capstone build rubric has been scored (`build-rubric-scoresheet.md`). If any
      criterion is Not yet, the apprentice fixes it before the session where possible. A
      Not-yet criterion usually means the matching competency can't reach Proficient
      either (e.g. criterion 7 for 6.a), so expect revision there.
- [ ] The apprentice has run the defensibility test on each evidence-map row.
- [ ] Every link in the evidence map opens (files at the cited lines, pipeline runs).
- [ ] The CBR spreadsheet is copied into the repo as `docs/cbr-<apprentice>.xlsx`.

## The session (about 20 minutes per competency)

1. **Walk-through.** The apprentice walks the supervisor through one evidence-map row,
   opening each cited file or run.
2. **Questions.** The supervisor asks only what the evidence doesn't answer. Each question
   needed is a sign the row isn't yet defensible.
3. **Rating.** The supervisor picks a tier from the dropdown, using the tier descriptors.
4. **Revision (if Beginning or Developing).** The supervisor writes specific notes: what's
   missing and which file should show it. Example: "The 6.a row cites the pipeline, but the
   deployment record doesn't show a security gate ever blocking a build." The apprentice
   revises, commits and asks for a re-rating of **that competency only**. Repeat until it's
   Proficient or Advanced.
5. Repeat for the other two competencies.

## Closing

6. **Fill in the CBR:** tier per competency, supervisor notes (required for Beginning or
   Developing; recommended for all), overall status, signature and date. Add a change-log
   entry for every rating and re-rating:

   | Date | Competency | Tier | Rated by (name, role) | Change / reason |
   |------|-----------|------|-----------------------|-----------------|
   | | 6.a | | | Initial rating |
   | | | | | |

   Keep this table at the bottom of `docs/evidence-map.md` or in a `Change log` sheet in the
   CBR copy.

7. **Commit the bundle** in one commit: filled CBR, final evidence map, final
   AI-collaboration documentation. The repository now holds the full audit trail:
   - code and pipeline configuration;
   - architecture and threat-model documents;
   - test suite and coverage report;
   - deployment record;
   - AI-collaboration documentation;
   - evidence map;
   - filled CBR.

8. **Capstone status.** Complete when 6.a, 6.b and 6.c are Proficient or Advanced (Lesson 11).
   *Program decision to confirm: whether every build criterion must also Pass.*
