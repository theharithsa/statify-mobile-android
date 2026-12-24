# Delivery

- [Issue-to-merge and release procedure](../.agents/skills/app-launchpad/references/github-release.md)
- [Authorization and safety](../.agents/skills/app-launchpad/references/safety.md)
- [Evidence states](../.agents/skills/app-launchpad/references/evidence.md)
- [PR documentation and Pages workflow](../.agents/skills/app-launchpad/references/product-launch.md#documentation-on-every-pr)
- [Baseline repository ruleset](repository-ruleset.md)
- [Template versions and consumer upgrades](versioning.md)

## This project's delivery record

Record the chosen release path, verification and approval roles, and the actual branch and environment names here after discovery. Link the project's own board and views if it uses GitHub Projects.

Use the [release walkthrough](promotion-walkthrough.md) for a staged application or package.

## Service ownership check

Selectively adopted `scripts/check_foundation.py` and `tests/test_service_gate.py` from [the App Launchpad candidate](https://github.com/theharithsa/app-launchpad-template/commit/f074435af324f15dd8e1054d83fb98316a36f997). This is a tooling patch on the existing template version. Review the upstream PR before merging the downstream change.
