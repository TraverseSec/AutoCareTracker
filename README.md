# Auto Care Tracker

Auto Care Tracker is an Android-first maintenance tracker built with Kotlin, Jetpack Compose, Room, DataStore, and WorkManager.

## MVP Included

- Multiple vehicles with add, edit, and delete flows
- Vehicle dashboard cards with due status
- Maintenance history logging
- Upcoming maintenance tasks with due-soon and overdue logic
- Future needs tracking with priorities
- Local reminder scheduling hooks and notification worker
- Dark mode-friendly Material 3 UI

## Tech Stack

- Kotlin
- Jetpack Compose + Material 3
- Room for local storage
- DataStore for reminder defaults
- WorkManager for recurring reminder checks

## Open in Android Studio

1. Open this folder as an Android Studio project.
2. Make sure Android Studio is configured with:
   - Android SDK 34
   - JDK 17
3. Sync Gradle and run the `app` configuration on an Android device or emulator.

## Notes

- This workspace did not have Java, Gradle, or Android SDK tools available, so the project could not be compiled locally in this session.
- Reminder notifications are implemented with a daily WorkManager job plus Android notification permission support for Android 13+.

