# Foundation tooling continuation

Inherited template tooling is ready for a local foundation check. The new repository's owner, CI results, ruleset and Project settings need their own evidence.

- Run sh scripts/check.sh on the current source. Confirm the required check and branch rules on GitHub if configured.
- Record the reviewer, source SHA, check links and any pending setup in this file. Set the service owner and status in the catalog after verification.
- Change tooling through an issue-linked PR. If service registration stops midway, inspect the working tree and active processes before recovering a stale catalog lock.

The v1.20.0 candidate adds the repository skill PR gate, Project sprint intake and Pipeline verification, plus the Android PR workflow example. Check the exact candidate with Foundation and exercise negative cases before applying the examples to downstream apps.

Statify issue #2 tracks Project 10. Verified public link, views, fields and issues. Sprint automation, settings, required check rules and secret access remain pending. Android PR workflow now targets app with SDK 37.0. Reviewed skills/project-design, project-implementation and project-testing. See the two service continuations for implementation state.

## Ownership check for #21

Applied App Launchpad candidate f074435 to the service check and Git fixtures. Local Python 3.12 checks passed with encoding warnings treated as errors. Android retains its existing foundation and five platform checks. Read back CI on the current PR before merging. Existing app builds and deployment targets are unchanged.

## January reader checks · 25 December 2026

Issue #35 adds two editorial tests through standard unittest discovery. The new verifier matched eleven entries and detected all 64 mutations. All 68 repository tests passed locally. The entrypoint contract caught an extra shell invocation during development. The verifier now runs inside the discovered suite on each platform. Check the Windows jobs for encoding issues and compare any future fixture edits with their named sources.
