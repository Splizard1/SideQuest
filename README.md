<img src="app/src/main/ic_launcher-playstore.png" alt="SideQuest icon" width="80" />

# SideQuest

An Android event-discovery app with an RPG theme. Find nearby events, build a personal schedule and earn progress through location-based check-ins.

Using **Kotlin, XML layouts and Material Components**.

## Features

- **Discover:** Ticketmaster events and approved community quests, with keyword, category, date and location/radius filters, pagination and UK place suggestions.
- **Explore the map:** styled Google Maps, category markers, shared-venue event lists and a selectable search centre.
- **Plan:** separate saved and scheduled events in a personal Journal, backed by Firestore.
- **Stay informed:** per-event reminder overrides, Android notification-channel settings and cancellation notices.
- **Progress:** location/time check-ins, XP, increasing level requirements and milestone achievements.
- **Contribute:** submit community quests, review them through a moderator workflow and cancel your own submissions.
- **Accessibility:** standard-heading and reduced-motion preferences, plus links to Android accessibility and text/display settings.

## Engineering

| Layer | Implementation |
| --- | --- |
| Interface | XML, Material Components, RecyclerView/ListAdapter and Activity-based navigation |
| State | ViewModels and LiveData; saved-state restoration for filters and form selections |
| Event data | Ion HTTP requests, JSON-to-model mapping and a merged Ticketmaster/Firestore feed |
| Accounts and storage | Firebase Authentication and account-scoped Firestore collections |
| Maps and attendance | Google Maps SDK, Play services Location and check-in transactions |
| Reminders | AlarmManager, BroadcastReceiver, NotificationCompat and SharedPreferences |

API pagination stays separate from community results. Request-generation checks discard stale network responses, reusable cards use DiffUtil, and hidden screens detach their Firestore listeners. Confirmed attendance records drive XP and achievements without awarding the same event twice.

Feature packages live under [`app/src/main/java/com/example/sidequest`](app/src/main/java/com/example/sidequest); layouts and theme resources are in [`app/src/main/res`](app/src/main/res). Domain and regression tests are in [`app/src/test`](app/src/test).

## Scope and trade-offs

- Ticketmaster availability and detail quality depend on the supplied API data. Community quests currently use local filtering of approved Firestore results rather than a geospatial backend.
- Reminders are inexact Android alarms. Their preferences are local to each account/device
- Attendance is a client-side location/time prototype, not tamper-proof proof of attendance. 
- Firebase deployment rules are project-specific and are not bundled here. 

