# Release impact and verification plan

## Build 13 rollout

[Android issue #42](https://github.com/theharithsa/statify-mobile-android/issues/42) tracks 0.6.1 (13) from the build 12 reader. This plan describes the candidate. Add observed service revisions, store states and device evidence to that issue as each check finishes.

| Stage | Verification to record |
| --- | --- |
| Shared content | Compare the Android assets, the corresponding backend seeds and version 1 of [the public library](https://statify.today/library.json). Verify increasing revisions, a working ETag and corrections against the [website change](https://github.com/theharithsa/statify/pull/47). |
| Service compatibility | Verify Firebase Auth, App Check, existing callables, both report formats and the independent withdrawal lookup. Check the live policy version, date and account deletion link. Test the earlier Android clients before promotion. |
| Android candidate | Record the PR and checked revision, CI jobs, signed bundle digest, package, build code, mapping and certificate. Run the [reader tests](testing.md#build-13-reader-checks). Check 18+ test access, privacy disclosures and report handling. |
| Internal test | Verify the Play-signed update in place. Check a synthetic note, city, reminders, local visits, online correction, offline restart and the separate analytics choice. Record the observed installation separately from submission and review. |
| Closed test | Promote the same verified bundle to the existing group. Confirm availability and the opt-in route from a group member’s account. Record the actual track state, date and evidence in the issue. |

The optional app usage signal, local visit count, deliberate safety reports and service monitoring have separate purposes. Verify each separately using synthetic data. Keep account identifiers, private content, tokens and device logs out of public records.

### Recovery

For an editorial error, withdraw the affected ID and verify the next connected refresh. Publish the reviewed correction with a higher version. Keep IDs and inactive records intact. An independent hold must also be resolved. A rollback to an older catalog version will be rejected by updated devices. Never erase a reader’s app data as a recovery step.

For an app regression, stop promotion and issue a compatible build with a higher code. Preserve multiline writing, bookmarks, the consent boundary and the previous callable contracts. Recheck both fresh installation and upgrade from a supported build. Restore the affected service or website separately and repeat its live checks.

## Production documentation review

Review these files in the release PR and record the decision under **Documentation impact**.

- **README.md** — reconcile the shipped highlights, current version references, setup commands, screenshots, and links to the app and docs.
- **CHANGELOG.md** — write a dated entry for the version with shipped changes, compatibility notes and any operator action.
- **SECURITY.md** — confirm supported versions, access and data boundaries, and the private reporting route. Keep sensitive operational details in private runbooks.
- **Affected guides** — update product, technical, settings, SDLC, CI/CD, contribution, and operator Markdown when the release changes their instructions. Verify generated references and public-site links.

Record why an unaffected guide still applies. Build and check the curated docs
before approval. Follow the [first-time reader walkthrough](../.agents/skills/app-launchpad/references/product-launch.md#first-time-reader-walkthrough) on the candidate and verify the public URLs and source revision after publishing.

Record the applicable [risk-based checks](../.agents/skills/app-launchpad/references/testing.md#checks-by-change-risk),
approval and release/restore evidence. Record explicit exclusions for layers the project does not use.
After an app deployment, verify version/SHA, service revisions, public/protected routes, and docs separately. For enabled telemetry, record transport and tenant evidence separately. Do not write customer data for verification without authorization.

After tag/release verification, check that shipped issues and merged PRs use the
release milestone, including items previously in backlog triage. Close released
milestones only after all intended work is resolved; record unfinished work in its
next agreed milestone. Verify GitHub state rather than treating a local changelog
as milestone-closure evidence.

Track SDLC events from intake/development through review/checks/merge, release/deployment, runtime verification and rollback. Document source authority, stable IDs, safe fields, delivery/recovery, and source-to-tenant proof separately from application signal evidence.
