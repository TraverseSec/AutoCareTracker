# Auto Care Tracker

Auto Care Tracker is an Android app for managing vehicles, service planning, and completed service history in one place. It is built as a Kotlin + Jetpack Compose app with fully local storage for MVP use.

## What It Does

- Add and manage multiple vehicles
- Track current mileage per vehicle
- Create unified service items for:
  - Maintenance
  - Repairs
  - Inspections
  - Issues
  - Upgrades
- Mark service items complete and move them into History
- Review completed service records with dates, mileage, cost, and notes
- Upload an owner's manual PDF to help extract useful maintenance guidance
- Store app data locally on device

## App Structure

The current top-level navigation is:

- Home
- Garage
- Service
- History
- Settings

### Home
Dashboard and onboarding surface for the app. Shows helpful empty states, vehicle summaries, recommended next actions, and upcoming service.

### Garage
Vehicle management area. Shows each vehicle as a card with photo, mileage, and next service summary.

### Service
Unified workflow for all open vehicle work. This replaces the older split between maintenance, service plan, and repair watchlist concepts.

### History
Completed service records only. Items appear here after a service item is marked done.

### Settings
Notification defaults, reminder preferences, and local-app settings.

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Navigation Compose
- Room
- DataStore
- WorkManager
- ML Kit Text Recognition

## Build Requirements

- Android Studio
- JDK 17
- Android SDK 34
- Minimum Android version: API 26

## Open and Run

1. Open `C:\Dev\Auto Care Tracker` in Android Studio.
2. Let Gradle sync complete.
3. Run the `app` configuration on an emulator or Android device.

For a physical Samsung device:

1. Enable Developer Options.
2. Turn on USB debugging.
3. If Samsung Auto Blocker is enabled, turn it off temporarily so USB debugging and installs are allowed.
4. Connect the phone by USB and accept the debugging prompt.
5. Select the device in Android Studio and press Run.

## Notes

- This project currently uses local-only storage.
- Room is configured with destructive migration during MVP development, so local data may reset when the schema changes.
- Reminder notifications use WorkManager-based background checks.

## Status

This repository is currently focused on a practical Android MVP with a cleaned-up service workflow and mobile-first UI refinement.

