# Firebase setup

Use your own Firebase project when running a public clone. The original project's deployed rules are not exported in this repository, so backend setup is a manual step.

## Configuration

1. Register an Android app with application ID `com.example.sidequest`.
2. Download its client configuration to `app/google-services.json` (ignored by Git).
3. Enable **Authentication → Email/Password** and create a **Cloud Firestore** database.
4. Deploy rules matching the access model below before using the app. Do not leave a public deployment in open/test mode.
5. Create a moderator account if needed. Set its Firebase Authentication UID as `MODERATOR_UID` in your ignored `local.properties`, and authorise the same UID in the server-side rules. The build setting only controls the client interface; it does not grant database privileges.

Ticketmaster and Maps keys also belong in `local.properties`; see the root example file. Enable Maps SDK for Android for the Maps key and restrict it to the intended Android package/signing certificate and API. Follow the providers' key restrictions and quota settings for your deployment.

## Data and access model

| Path | Purpose | Access expected by the app |
| --- | --- | --- |
| `users/{uid}/savedQuests/{eventId}` | Event snapshots for bookmarks | The authenticated owner can read, write and delete |
| `users/{uid}/scheduledQuests/{eventId}` | Event snapshots for the personal schedule | The authenticated owner can read, write and delete |
| `users/{uid}/attendance/{eventId}` | Confirmed check-in records used for progression | Owner-only reads; validated, create-once check-ins; no client updates/deletes |
| `communityQuests/{questId}` | Submitted events and moderation state | Owners read their submissions; moderator reviews pending quests; signed-in users read approved quests and cancellations of previously published quests |

Authentication stores the display name. Accessibility preferences and reminder settings use private, device-local SharedPreferences rather than Firestore.

## Rule requirements

- Match authenticated UIDs against document owners; do not rely on hidden buttons or client-supplied owner fields alone.
- Saved/scheduled snapshots include `eventId`, `title`, source metadata and a server `savedAt`/`scheduledAt` timestamp. Event IDs for community snapshots are prefixed with `community_`, with the original document ID retained as `communityQuestId`.
- Community submissions start as `pending`, with ownership fixed to the requester, valid content/coordinates/future start time and `createdAt` equal to server request time. Event times are Firestore timestamps; `pricePence` is an integer GBP amount.
- Only the configured moderator can approve/reject pending submissions. Limit updates to review fields (`status`, `reviewedAt`, `reviewedBy`, `rejectionReason`, `xpEligible`) and require server timestamps.
- Creators can cancel their pending/approved quests by changing only `status`, `cancelledAt`, `cancelledBy` and a 3–500 character `cancellationReason`. Retain review metadata so previously published cancellations remain readable by attendees; unpublished submissions remain private.
- Check-ins require a scheduled event, matching identity/content, server `checkedInAt` and immutable attendance records. Community check-ins must reference a currently approved canonical quest. The client supplies distance/accuracy evidence; this is not independently trusted location verification.

See `CreateQuestViewModel`, `ModerationViewModel`, `MySubmissionsViewModel`, `SavedQuestViewModel`, `ScheduledQuestViewModel` and `AttendanceViewModel` for the exact current write payloads. Verify deployed rules with Firebase tests and separate owner/non-owner/moderator accounts. This document specifies the app's expectations; it is not a deployable or audited ruleset.
