# Bank Recall v1.0.0 regression tests

This branch is the v1.0.0 release plus the regression tests. The build files, production code and version are
unchanged; the added checks live only in this QA branch.

## Running the tests

You need Java 11 and network access to `repo.runelite.net` and Maven Central. From the repository root:

```bash
./gradlew test
```

On Windows, use `gradlew.bat`. Results are written to `build/test-results/test` and
`build/reports/tests/test/index.html`.

Expected result: **73 tests, 73 passed, 0 failures, 0 errors.**

`build.gradle` already provides JUnit 4.12 and the RuneLite client as test dependencies, so no init script is needed.

## What the tests cover

`RecallTrackerTest` exercises the production `RecallTracker` directly, with plain item-id maps and no RuneLite mocks:

- Inventory and equipment snapshot replacement
- Empty, repeated and rapid consecutive deposits
- Partial and complete withdrawals
- Equipment recovered into the inventory, and redeposited
- Shared items and genuine duplicate copies
- Inventory and worn reconciliation floors
- Equipment tracking disabled and re-enabled
- Clear Recall and session reset

`RecallDepositConfirmationTest` covers deposit confirmation: successful, failed, empty and partial deposits, repeated and
rapid consecutive deposits in either container order, deposit timeouts and retries, floors during a pending deposit, and tracking
disabled.

`RecallPendingDepositLifecycleTest` covers the pending deposit lifecycle: resolution without further container changes,
expiry, floors resuming, and equipment tracking being disabled and re-enabled. These are tracker-level tests. The
plugin's `GameTick` subscription, client-thread scheduling and configuration handler are not covered.

The plugin's RuneLite event handling, the button and the widget layout are not covered.
