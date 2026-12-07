# GlassGit — Liquid Glass GitHub Client for Android

A native Android GitHub client built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Paging 3**, **Room**, **Retrofit**, and **WorkManager**, styled with a custom **Liquid Glass** design system.

## Features

- **Authentication**: Personal Access Token (PAT) login, optional OAuth Device Flow, multi-account switcher, encrypted on-device token vault (`EncryptedSharedPreferences` + Android Keystore), automatic 401 redirect.
- **Dashboard**: Profile summary, quick stats, rate-limit monitor, recent repositories, and activity feed.
- **Repositories**: Own / Starred / Organization tabs, Paging 3 infinite scroll, sort & visibility filters, README Markdown rendering, language breakdown bar, star / watch / fork / create / delete repository.
- **Code Browser & Editor**: Branch switcher, breadcrumb tree navigation, multi-language syntax highlighter, line numbers, font zoom, word wrap, image/Markdown preview, create/edit/delete/upload files and commit directly to any branch, plus commit history and diff viewer.
- **Issues & Pull Requests**: Filter by state/label/author, create/edit/close/reopen issues, Markdown comments, PR files-changed diffs, reviews, and merge (`merge` / `squash` / `rebase`).
- **GitHub Actions**: Workflow list, `workflow_dispatch` parameter runner, live run status, rerun/cancel, searchable auto-scrolling job logs, background artifact download with progress notification, and one-tap APK installer.
- **Notifications, Search & Gists**: Unread/participating inbox filters, repository/user/code/issue search with local history, and Gist viewer/editor.
- **Theming**: Light / Dark / System, optional AMOLED Black, 5 accent color presets, adjustable code font size, and Reduce Transparency mode.

## Creating a GitHub Personal Access Token

1. Open [GitHub Token Settings](https://github.com/settings/tokens/new?scopes=repo,workflow,notifications,read:user&description=GlassGit%20Android) (also linked directly inside the app's Login screen).
2. Ensure these scopes are checked:
   - `repo` — repository browsing, commits, issues, and pull requests
   - `workflow` — triggering, re-running, and downloading artifacts from GitHub Actions
   - `notifications` — reading and marking notifications as read
   - `read:user` — reading user profile, followers, and organizations
3. Generate the token and paste it into GlassGit.

## Building via GitHub Actions (No Computer Needed)

1. Push this repository to GitHub.
2. *(Optional for your own release signing key)* Add these repository secrets in **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64`: Base64-encoded `.jks` keystore (`alias = upload`)
   - `STORE_PASSWORD`: Keystore password
   - `KEY_PASSWORD`: Key password
3. Trigger **Build Signed Release APK** from the Actions tab (or push to `main`).
4. Download the `GlassGit-release-apk` artifact right inside GlassGit and tap **Install**.
