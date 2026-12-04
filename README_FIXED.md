# Pennywise Android Project (No Firebase)

This project keeps the existing Pennywise UI, Room entities/DAOs, and SMS parsing/scan source files.

## Repair applied
- Replaced the incorrect `ExpenseDatabase.kt` duplicate (it contained a second copy of `MainActivity.kt`) with the actual Room database class.
- The Room database registers `ExpenseEntity`, `BudgetEntity`, and `RecurringEntity`, and exposes `expenseDao()`, `budgetDao()`, and `recurringDao()`.
- Removed `app/google-services.json` from this no-Firebase package.
- No Firebase or Google sign-in dependencies are configured in the Gradle files.

## Open
Open this folder in Android Studio and run Gradle Sync, then Build > Rebuild Project.

The source was inspected for duplicate top-level Kotlin class/object/interface declarations. An Android Gradle build could not be completed in the preparation environment because the Gradle 9.3.0 distribution was not cached and network access to services.gradle.org was unavailable.
