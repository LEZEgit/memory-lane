# Android MVP review

This branch combines specs 03–09 on top of merged specs 01 and 02. Spec 10 remains disabled pending provider selection and verified retention terms. Practice chat uses scripted replies. Its immediate-help response uses a limited set of English phrases.

## Verification

All seven connected tests passed. The regular debug build installed over the emulator's existing app and launched. With airplane mode on and Wi-Fi off, Talk displayed its connection notice. The APK requests no Internet, phone-state or external-storage write permission. Android lint completed with zero errors and 12 warnings, including localization, legacy API and backup configuration warnings.

Medium Phone emulator, Android 17 (API 37), x86_64, temporary session. The instrumentation run uses a separate application ID to avoid editing the existing collection. Run with JDK 17 and an emulator using `./gradlew -PisolatedTests connectedDebugAndroidTest`. Build the regular APK afterward with `./gradlew assembleDebug`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

| Spec | Actions and expected results | Observed |
| --- | --- | --- |
| 03 | Simulate offline failure, retry, start fresh and describe immediate danger. | The failed turn stayed out of history, the second session started empty and the emergency prompt worked offline. |
| 04 | Save a photo reference without a title or date, then delete its synthetic source. | Preview became unavailable and the story remained readable. |
| 05 | Run the bundled detector on a blank bitmap. Inject three synthetic review cards, double-tap Add, skip one and exit. | The detector rejected the blank image. Only one accepted reference was stored. |
| 06 | Choose Paycheck and Unboxing, widen the first date and open an undated entry. | Both day headings matched, May 10 widened to May 7–13, the story remained visible and an undated entry opened a picker. |
| 07 | Rotate cards over 30 visits, hide a favorite, and hide and restore a saved item. | Adjacent features differed, hidden entries stayed out of both sections and the menu allowed reversal. |
| 08 | Lend to Dev, return, gift to Mira, then test a direct gift on another loan with a scheduled reminder. | History showed all three actions in order, the loan list emptied in both cases and the cancellation path ran. |
| 09 | Inspect synthetic service arguments, cancel and approve a sentence save, then open Talk. | The service received only the excerpt and current turns. Cancel preserved the story, approval appended the sentence and Talk cleared the previous context. |

## Interface review

The MVP uses an illustrated journal theme. The landscape is decorative and never added to an entry. Home, Collection and Talk share a bottom bar. The editor keeps Save and Cancel visible, and the three-dot menu opens item actions. Exact dates support calendar selection or typing. Collection thumbnails are decoded in memory from the linked source.

On the API 37 emulator at 1080 × 2400, I checked the first-use card, entered a sample film camera and story, opened the collection, returned to the featured memory and opened Talk. The sample appeared with its story, the editor footer stayed visible, and the conversation input sat above navigation. The connected tests also exercise the updated navigation, menu and save controls. Physical screens, large system fonts and OEM keyboards still need review.

## Phone check

1. In airplane mode add a title, restart and open it. Verify Talk reports a connection requirement. Reconnect for the scripted conversation.
2. Deny broad photo access, select an individual receipt, clear its date, save and delete the source. Relink it and check the story and dates.
3. Try discovery with clear products and portraits. Check for at most five candidates and no people. Add one, skip one and exit. Check nearby photos for two labeled dates, widen and pin one.
4. Long-press a cover, favorite it and hide it. Confirm it stays off home until restored from the collection menu. Repeat with every item hidden.
5. Lend with a reminder, check Outstanding loans, return and gift. Repeat with a direct gift during a loan. Confirm no canceled notification arrives.
6. Open Add this to chat, send two sentences and save just one. Check the original story and open a fresh Talk.

Physical phones, OEM notification delivery and cancellation, reboot rescheduling, real portrait and unboxing accuracy, picker grant changes, replacement photos, and real photo matching and pinning remain unverified. Detection can miss people or skip products. Review on the iQOO Neo 7 first, then on available Redmi, POCO and Samsung devices.
