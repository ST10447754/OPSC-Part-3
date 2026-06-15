# BudgetQuest

BudgetQuest is an offline Android budget tracker written in Kotlin for the `OPSC6311POE` assignment. It uses Room/SQLite for persistence, supports local login, category management, monthly goal tracking, optional photo attachments for expenses, filtered reporting by date range, and a small gamification layer to reward healthy spending behaviour.

## Features

- Local username/password registration and login using Room.
- Category creation and deletion for organizing spending entries.
- Case-insensitive duplicate category checks, with category selection from a Spinner when adding expenses.
- Expense entry with date, start time, end time, description, category, and optional photograph.
- Receipt/photo preview from the dashboard and filtered transaction history.
- Monthly minimum and maximum spending goals.
- SeekBar-based warning threshold to demonstrate UI input handling.
- Dashboard with monthly summary, recent expenses, gamification badge, and points.
- Report screen that filters entries by a user-selected period, shows category totals, and displays a category-spending graph with minimum and maximum goal markers.
- Local database persistence using Room/SQLite.
- Logging statements and inline comments to support the code explanation requirement.

## Tech Stack

- Kotlin
- Android Views with ViewBinding
- Room Database
- LiveData
- RecyclerView
- GitHub Actions for CI

## Project Structure

- `app/src/main/java/com/example/budgetapp/`
  - Activities for authentication, dashboard, goals, categories, reporting, and photo preview
  - `data/` for Room DAO, database, session handling, repository, and reporting models
  - `model/` for entities
  - `adapter/` for RecyclerView adapters
  - `utils/` for date helpers and budget insight logic
- `.github/workflows/android.yml` for CI

## How To Run

1. Open the project in Android Studio.
2. Allow Gradle sync to complete.
3. Run the app on a physical Android phone as required by the assignment.
4. Register a user, then create/edit categories, goals, and expenses.

## Test And Build

- Unit tests:
  - `./gradlew testDebugUnitTest`
- Debug APK:
  - `./gradlew assembleDebug`
- Typical APK output:
  - `app/build/outputs/apk/debug/app-debug.apk`

## Submission Checklist

- Kotlin source code on GitHub
- README in the repository
- Built APK
- Demonstration video link in this README
- Code comments and logging
- Automated tests and GitHub Actions workflow

## Lecturer Feedback Addressed

- Added a delete option for categories.
- Prevented deletion of categories that are already linked to saved expenses, so old reports remain accurate.
- Expense capture uses a Spinner for categories, so users do not type category names into transactions.
- Category creation checks duplicates without caring about letter case.
- Tapping a transaction with a stored photo opens the receipt/photo preview screen.

## Final Part 3 Additions

- Category spending graph for the selected report period.
- Min/max monthly goal markers shown on the report graph.
- Dashboard visual progress toward minimum and maximum monthly spending goals.
- Gamification badge and points based on goal performance and category setup.
- GitHub Actions workflow that runs unit tests and builds the debug APK.

## Demo Video

Replace this placeholder with your unlisted YouTube link:

- `https://youtube.com/your-unlisted-demo-link`

## Suggested Demo Script

1. Open the app on a physical device.
2. Register and log in.
3. Show category creation.
4. Set monthly min and max goals and adjust the warning SeekBar.
5. Add expenses with date, time, description, category, and one example photo.
6. Open reports and filter a custom period.
7. Show category totals and photo preview.
8. Return to the dashboard and explain the gamification badge and points.

## Notes

- This app is intentionally offline-first to match the assignment requirement for local SQLite/Room storage.
- If you want to publish the project, initialize a Git repository, commit the files, and push them to your GitHub repository before adding the final repo link here.
## Github Link

https://github.com/ST10447754/OPSC-Part-3.git
