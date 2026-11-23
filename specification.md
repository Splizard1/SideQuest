# SideQuest specification checklist

Last updated: 23 November 2026.

This tracks implementation against the eight supplied requirements. Checked items
are implemented in code; device acceptance checks are recorded separately below.
Update the relevant checklist and verification notes when a feature changes.

## Discover events locally or within a chosen location
- [x] Fetch real Ticketmaster events using Ion.
- [x] Choose a town/postcode or use the device's current location.
- [x] Adjust the search radius.
- [x] Load additional pages with loading, empty and error states.

## Search and filter events by category, date and location
- [x] Submit a keyword search to Ticketmaster.
- [x] Apply curated category chips across all API result pages.
- [x] Combine keyword, category and location/radius filters.
- [x] Select a date range with a Material calendar picker.
- [x] Include the final selected day and account for British Summer Time.
- [x] Clear dates to return to any upcoming events.
- [x] Keep dates during pagination, screen rotation and Explore-to-Map navigation.

## View detailed event information
- [x] Show event title, image, date/time, venue, category, description and price.
- [x] Handle information that Ticketmaster does not supply with fallback text.
- [ ] Wire the details screen's location button to a map action.

## Save events for future reference
- [x] Save and remove events in the signed-in user's Firestore collection.
- [x] Show the saved state in event details.
- [x] List saved events on the Saved screen and reopen their details.
- [x] Restrict saved-event access to the owning user through Firestore rules.

## Build a personal event schedule
- [ ] Implement the existing Add to Schedule button.
- [ ] Persist scheduled events separately from saved events.
- [ ] Provide a personal schedule screen and removal action.

## Receive notifications about upcoming events
- [ ] Choose and persist reminder preferences.
- [ ] Request notification permission where required.
- [ ] Schedule, deliver and cancel upcoming-event reminders.

## View event locations on a map
- [x] Show a real Google Map and markers at event venue coordinates.
- [x] Preview a selected event and open its details.
- [x] Show selectable event cards when multiple events share a venue.
- [x] Support location/radius controls and additional result pages.
- [x] Apply themed map styling and category marker artwork.

## Manage a user profile
- [x] Register and log in using Firebase email/password authentication.
- [x] Log out and protect signed-in screens.
- [ ] Build a profile screen.
- [ ] View and edit profile details.

## Verification
- [x] User confirmed saving events writes data to Firebase.
- [ ] Check the Saved screen on a physical device, including removal and return navigation.
- [ ] Check date selection, clearing, rotation and matching map results on a device.
- [ ] Confirm live API results respect the selected dates together with other filters.

Latest automated verification: `:app:assembleDebug :app:testDebugUnitTest --offline`
passed. Date tests cover combined filters across pages, clearing dates, reversed
ranges, British Summer Time and a daylight-saving clock-change day.
This checklist does not imply that every feature has been tested on a device.
