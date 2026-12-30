---
name: service-foundation-tooling
description: Maintain template validators, service registration and opt-in ruleset tooling. Use when changing or diagnosing the App Launchpad foundation scripts or CI. Do not use for product features.
---

# Foundation tooling

Use two cores, 4096 MB RAM and a 512 MB heap for API 35 CI. Keep SwiftShader with Vulkan disabled for headless share rendering. A lost ADB connection invalidates the run. Require the complete emulator receipt even when individual journeys passed.

## Emulator runner 2.38.0

Use the pinned ReactiveCircus runner only for the emulator matrix entry. Preserve KVM acceleration and check the API 35 journey XML before accepting the receipt.

## Android Java setup 6.3.0

Keep Temurin 17 in the Android matrix. Verify debug assembly, shrinking, lint, JVM and emulator jobs on the same revision after a setup-java update.

Owner: theharithsa. Scope: Python standard-library repository tooling; no application runtime/cloud deployment. Read [catalog](../catalog.json), [continuation](continuation.md) and the [service contract](../../.agents/skills/app-launchpad/references/services.md).

| Entry/module | Contract and extension point |
| --- | --- |
| `scripts/check_foundation.py` | Structure, SemVer/provenance and optional discovery gate; text or JSON diagnostics; nonzero on failure |
| `scripts/schema_validation.py`, `contracts.py` | [Schemas](../../schemas/README.md) and required/status constants; synchronize schema/validator/test changes |
| `scripts/skill_catalog.py` | Accumulated sorted path, inventory and graph diagnostics; reads metadata without executing commands |
| `scripts/check_links.py` | Local Markdown links in regular/hidden docs; no network; fenced examples excluded |
| `scripts/check_docs_impact.py` | PR event/body documentation decision; visible Updated/No change explanation required |
| `scripts/build_public_docs.py` | Curated site build, safe output and local HTML link/anchor validation |
| `scripts/add_service_skill.py` | Planned skill/continuation/catalog registration; no application source creation |
| `scripts/repository_ruleset.py` | Local preview by default; explicit authorized apply and read-back verification |
| `scripts/check.sh` | Shared CI/local entrypoint: foundation, links, docs decision/build and tests; `PYTHON` selects one executable; stops at first error |
| `.github/workflows/foundation.yml` | Linux/Windows checks with strict encoding; required `foundation` aggregate fails unless both succeed |
| `.github/workflows/product-pages.yml` | Read-only curated docs packaging, followed by default-branch Pages publication when enabled |
| `.github/workflows/project-issue-types.yml` | Metadata-only issue type reconciliation; personal-repo label fallback |
| `.github/workflows/project-milestones.yml` | Metadata-only milestone assignment/reconciliation for issues and PRs |

## Registration and recovery

- Generator preflight rejects unsafe paths, duplicate identities, symlinks and existing output. Exclusive catalog lock coordinates generators; final replacement is atomic; failed generation removes only its newly created directory.
- Avoid concurrent manual catalog edits. After process interruption, inspect active processes, catalog and generated files before removing a stale `.catalog.lock` or `.catalog.next`; never discard external work blindly.
- Planned source directories may be absent. Active-service schema/domain checks require owner, real source/entrypoint paths and test commands. CI cannot infer undeclared services or semantic freshness.
- Path guards reject POSIX and Windows roots/drives on either OS. Text I/O is UTF-8 with LF output. Missing `lastReviewedRevision` commits warn in a Git checkout; fetch missing history or refresh the record after review. Archives without history still validate.

## Verification and delivery

- Run `sh scripts/check.sh`. Tests use synthetic temporary repositories, metadata failures, schema parity, generator failure paths, links, entrypoint behavior and ruleset previews/mocked apply.
- Follow [delivery](../../docs/delivery.md) for source changes and [ruleset procedure](../../docs/repository-ruleset.md) for settings. Consumer upgrades arrive through reviewed PRs; there is no runtime deployment/database rollback for these local commands.
- Template version/provenance follows [versioning](../../docs/versioning.md); app and upstream skill versions are separate. The partial bootstrap was removed in this baseline.
- Documentation routing anchors are exercised by the contract suite. Illustration provenance and the owner-approved upstream-only calibration policy are recorded in [the notice](../ian-xiaohei-illustrations/NOTICE.md); removed PNGs are not part of generated repositories.
- Runtime RUM/OTel/business events are inapplicable. GitHub Actions supplies check execution; no live Dynatrace observer/tenant integration is configured. Apply the [evidence contract](../../.agents/skills/app-launchpad/references/evidence.md) to handoff and reporting.

Verify PR skill maintenance against the base in Foundation. Validate active sprint intake, the Pipeline onboarding comparison and the Android check example using the corresponding regression fixtures.

Statify includes the Android verification matrix. Keep .github/android-pr.json aligned with the app variants, build tools and AppFlows. Recheck Project 10 through scripts/github_project.py verify after project setup changes.

## Service ownership in pull requests

Check the committed pull request against its base with `python3 scripts/check_foundation.py --pr-base origin/main`. Every matching service in either inventory needs a substantive change to both its skill and its continuation. A rename touches both sides. Unmapped work still requires a registered skill. Reject spacing or line ending changes alone. Run `python3 -m unittest discover -s tests -p test_service_gate.py` in a Git checkout for regression coverage.

## Android city directory

[prepare_city_centres.py](../../scripts/prepare_city_centres.py) is a local Python standard-library packer. For the [build 17 directory](../../docs/live-android.md#refresh-the-city-directory), pass a snapshot of `cities500.zip` with its matching `admin1.txt` beside it. The script reads both with UTF-8, joins region names by the GeoNames country and administrative code and writes `app/src/main/res/raw/city_centres.gz`. Preserve the region table, byte lengths, big-endian record layout and zero gzip timestamp expected by Android. Rebuild from the same input pair to check reproducibility. Test the generated resource in [CityFixTest](../../app/src/androidTest/java/com/statify/app/CityFixTest.java). Update both service handoffs if the generator or reader contract changes.

## Editorial verification

The Android project adds an offline transcription test under tests/test_reviewed_readings.py. Keep the shared check entrypoint unchanged. Run `python3 scripts/verify_wisdom.py --self-test` from the checkout to compare seed lines, omission marks and links against the separately reviewed excerpts. Source fixtures require human comparison with the linked edition before changes. The morning test checks seven dates, distinct item IDs and exact publisher hosts. It leaves the remote download parser unchanged.
