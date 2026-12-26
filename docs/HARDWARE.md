# Physical acceptance checklist

Use a test installation. Record the build commit, OS version, firmware and pass/fail only. Keep actual measurements, captures, routes, account details and device identifiers private. A missing test is **pending**.

## Pixel 9a

- [ ] Check the two-step setup, decimal height input and age validation. Save the profile, reopen it and edit age. Confirm existing workouts survive an upgrade. Multiple sessions on one day should count as a single active day.
- [ ] Launch offline. Deny each optional permission. Check that the timer works without GPS, BLE or step access.
- [ ] Enable step reading and check that Health Connect has a source. Compare a settled local-day total in both apps. Walk a manually counted segment with the screen locked. Compare the change after synchronization and separately note source discrepancies.
- [ ] Repeat after opening the app twice, with a second overlapping source and after midnight. Require agreement with the aggregate, no additive duplicates and no previous-day carryover. Revoke permission and check the cached timestamp and warning.
- [ ] Start Cardio outdoors with precise GPS. Walk a measured loop, lock the screen, return via notification, finish and reopen. Compare elapsed time to a stopwatch and estimated distance to the reference. Investigate errors above 5% on a clear 1 km course. Review route gaps and stop behavior.
- [ ] Set every target to one minute. Record a full minute per discipline. Verify overall level 4 only after all three finish. Raise one target to force a drop and verify the journal stays intact. Interrupt a separate session and check its checkpoint is excluded.
- [ ] Save an optional manual weight and speed baseline, restart, and confirm the sources stay separate from GPS and scale readings. Check average speed against estimated km divided by elapsed hours.
- [ ] Compare screen-off battery use for timer, BLE and GPS. Check the sensor indicator after finish and explicitly disconnect the belt.

## COOSPO H6M

- [ ] Wear the belt as directed by its manufacturer. Close competing clients and scan for 15 seconds. Select the matching sensor. Verify incoming BPM and timestamps against a trusted compatible receiver when available.
- [ ] Check whether this firmware actually sends RR. Without RR, HRV must stay unavailable. With RR, compare RMSSD locally against a calculation using the same consecutive intervals and window.
- [ ] Lose contact and move out of range. Verify the live value clears and reconnection resumes without duplicated samples. Lock the screen for five minutes and inspect the saved curve after stopping.
- [ ] Disconnect manually. No further retries or foreground belt notification should remain.

## Xiaomi Smart Scale S200

**Experimental · MJTZC02YM.** Requires an already paired scale and your own authorized 12-byte BLE login token (24 hexadecimal characters). A bind key is not a substitute. REALFIT does not retrieve credentials, register a scale or connect to Xiaomi Cloud. Never paste a token into GitHub, a support message or a screenshot. If unavailable, leave this test pending.

- [ ] Close Xiaomi Home and other clients. Wake the scale briefly. Scan in Geräte, select S200 and enter the token locally. Remain on that screen. Wait for the connected prompt before weighing. If the scale sleeps, wake and retry.
- [ ] Compare the final display in kg with Verlauf and check device time and receipt time. No transient reading should be saved. Repeat on three separate weighings. An identical final timestamp must not create another row.
- [ ] Cancel before completion and test an interrupted connection. Neither should add an entry. Verify failure on incorrect credentials in an isolated test setup.
- [ ] Confirm the original pairing still works. Document firmware differences without sharing raw data.

Protocol basis: [FE95 login, framing and measurement format](https://github.com/Scuner/xiaomiS200_reversing_connection/blob/main/docs/PROTOCOL.md). The described firmware allows one client and has no missed-measurement history. An active session is required.
