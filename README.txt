SideQuest – Submission README

Login credentials

Email: test@test.com
Password: test123

The app uses an email address to sign in rather than a separate username.
An account can also be created using the Register button on the login screen.

Changes to the design and content

The final app follows the main concept as the design plan: local events are
presented as quests, using an adventurer's journal theme. The forest green,
parchment and gold palette, Cinzel headings and Material components have been
retained. The main changes from the proposed design are outlined below.

Explore and event details
The separate Quest Board heading and location/date controls were combined
into the toolbar and a filter panel, leaving more space for the event list.
Category chips remain visible for quick filtering. The whole quest card is now
clickable instead of having a separate View Quest button, reducing visual clutter.
Dummy events have been replaced with Ticketmaster data and approved community
quests. Details include booking links, genres and venue/access information where
available, helping users decide whether to attend. Fallback text is used because
the API does not always supply a description or price.

Map
The static illustration and dummy markers have been replaced with a working
Google Map. Custom colours and quest-style markers retain the RPG theme while
providing real event locations. The selected-event preview remains, and venues
with several events open a selectable list. Map and Explore share location,
radius and date controls so users can narrow their results in either view.

Journal and profile
The Saved navigation destination is now named Journal, with separate Saved and
Schedule tabs. This keeps bookmarking separate from planned attendance without
adding another bottom navigation destination. Scheduled events are grouped by
day. The Profile provides display-name editing, account actions, reminder settings
and adventurer progress. Interest preferences proposed in the design are not yet
implemented.

Bonus features
Two of the four proposed bonus features have been implemented: XP/achievements
and community-created quests. Check-in uses device location and event time to
determine eligibility for XP. Increasing XP requirements and a level cap of 20
provide progression, with achievements highlighted in the Profile.

Community quests require moderator approval before appearing alongside API
events, addressing the original concern that smaller events may be missing.
Creators can view decisions and cancel their submissions with a reason.
Cancellation status is shown in the Journal and Details, and scheduled users can
receive a cancellation notification. Reporting listings, the party/shared-planning
system and the Smart Adventurer Planner remain unimplemented.

Implementation and notifications
The design proposed a single Activity with Fragments and the Navigation Component.
The implementation uses separate Kotlin Activities with XML layouts and ViewModels
instead. This allowed each screen to be developed in stages from the original XML
layouts, with shared navigation code retaining existing screens when switching
tabs.

Firebase authentication and Firestore support accounts, saved events, schedules
and community submissions. Reminders use local Android notifications with
user-controlled timing, sound and vibration settings. Cancellation updates appear
when the app connects and detects a change rather than through instant server
push notifications. Internet access and the relevant device permissions are
needed for live data, maps, location checks and notifications.
