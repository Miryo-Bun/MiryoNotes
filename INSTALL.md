# Installing MiryoNotes 1.1.0

## From the included APK (no Android Studio)

```bash
adb install -r apk/app-release.apk     # or apk/app-debug.apk
```

Without ADB: copy the APK to the phone, open it in the file manager and allow installation from this
source when Android asks.

Requirements: Android 8.0 (API 26) or newer. Package name `org.miryolove.miryonotes`.

## Which APK to use

| File | When to use |
| --- | --- |
| `apk/app-release.apk` | Normal installation. Signed with the debug key when the project owner did not provide `keystore.properties` — fine for personal use, not for publishing. |
| `apk/app-debug.apk` | Development, debugging, logcat. Same features. |

Both APKs request **no permissions at all** (no `INTERNET`, no storage permission): files are opened
and saved only through the system file picker (Storage Access Framework).

## Updating from 1.0.0

Installing 1.1.0 over 1.0.0 keeps all notes, archive entries, version history and the selected theme:

- the Room database schema is unchanged (version 1), so no migration is executed and nothing is
  dropped (`fallbackToDestructiveMigration` is gone);
- the theme setting stored by 1.0.0 in `SharedPreferences` is migrated to DataStore on first start.

If the installed 1.0.0 build was signed with a different key, Android refuses the update with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. In that case export your notes (TXT/MD) first, uninstall, install
1.1.0 and import the files back.

## First run

1. Open the app — an empty list appears.
2. Tap **+** and choose **Текстовая заметка** or **Markdown**.
3. Type text; links are detected and highlighted automatically as you type.
4. Tap the eye icon in the top bar (**Просмотр**) to switch to the reading mode where links are
   tappable; long press a link for **Открыть · Копировать ссылку · Поделиться ссылкой**.
5. The eye/pencil icon switches back to editing; the text is unchanged.

## Uninstalling

Uninstalling removes all notes and their history — the app has no cloud copy by design. Export
anything you want to keep first.

## Troubleshooting

- **"App not installed"** — an older build with another signature is present: uninstall it first.
- **No app opens a link** — the device simply has no handler for that type (e.g. no mail app); the app
  shows «Не удалось открыть ссылку» and the note stays untouched.
- **Links are not highlighted** — they are only highlighted when they look like a real link; plain text
  such as `note.txt` or `1.2.3` is intentionally left alone.
