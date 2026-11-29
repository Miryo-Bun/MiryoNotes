# Changelog

All notable changes to MiryoNotes are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions follow
[Semantic Versioning](https://semver.org/).

## [1.2.0] — 29.11.2026

### Added
- **Link editor** reachable from the reading view:
  - **single tap** on a link opens the menu **Открыть · Редактировать ссылку · Копировать ссылку ·
    Поделиться ссылкой** (long press opens the same menu);
  - **double tap** goes straight to the editor and never opens the link by accident;
  - two fields — **Адрес ссылки** and **Отображаемый текст** — pre-filled with the current values,
    with validation (non-empty, single line) and a live preview of what will be written.
- The panel replaces only the link's own range in the note. Everything around it, the cursor
  position logic and the plain-text nature of the note are untouched, and the change is saved by
  the existing autosave.
- **Markdown inline links** as the storage format for a display text that differs from the address:
  `[MiryoLove](https://miryolove.org)`. Detected by the same detector, collapsed to `MiryoLove` in
  the reading view, kept raw in the editor, so search, export and `.md`/`.txt` files stay readable.
  Accepts angle-bracket destinations (`[label](<https://example.com/a_(b) c>)`) and bare domains,
  `mailto:`, `tel:` or phone numbers as the destination.
- **More schemes**: `ftps://`, `ftp://`, `tg://`, `whatsapp:`, `xmpp:`, `matrix:`, `geo:`, `magnet:`,
  `tel:` and `sms:`. They keep their own scheme — nothing is rewritten to `https://`.
- **Unicode-aware opening**: international hosts are converted to punycode
  (`https://пример.рф/путь` → `https://xn--e1afmkfd.xn--p1ai/путь`) only when the system intent is
  built; the note text and the displayed label stay as typed.

### Changed
- The reading view is now built from a presentation layer (`LinkPresenter`) with separate display
  and source offsets, instead of a single identity transformation. The editor itself still uses
  `LinkVisualTransformation` with an identity offset mapping, so typing is unchanged.
- Accessibility: the reading view exposes `Открыть ссылку`, `Изменить ссылку` and
  `Действия со ссылкой` custom actions.
- `versionCode` = 3, `versionName` = "1.2.0".

### Compatibility
- Package ID stays `org.miryolove.miryonotes`; the database schema is unchanged (version 1), so
  existing notes, archive, version history and settings are kept. No migration, no destructive
  fallback.
- The APK is signed with the same certificate as 1.1.0, so it installs as an update.
- No new permissions; `INTERNET` is still absent from the manifest.

## [1.1.0] — 29.11.2026

### Added
- **Automatic link detection** in note text, fully offline and without changing the note itself:
  - `http://` and `https://` URLs, including paths, query strings, ports and anchors;
  - addresses starting with `www.`;
  - bare domains with a real top-level domain (`miryolove.org`, `пример.рф`, `sub.example.co.uk`);
  - e-mail addresses (`hi@miryolove.org`) and explicit `mailto:` links;
  - phone numbers in the forms `+7 (999) 123-45-67`, `+79991234567`, `8 999 123-45-67`,
    `(999) 123-45-67`, with 10–15 digits required so ordinary numbers are not matched.
- **Link highlighting**: blue colour + underline, in the editor while typing and in the new
  read-only **preview** mode, with separate colours for light and dark themes and WCAG AA contrast.
- **Preview mode** in the editor top bar (Просмотр / Редактирование), so links can be tapped without
  the text field taking the touch.
- **Link actions**: tap opens the link with a standard Android intent (browser, mail app, dialer);
  long press opens the context menu **Открыть · Копировать ссылку · Поделиться ссылкой**.
- Accessibility actions `Открыть ссылку` and `Действия со ссылкой` on the reading view.

### Changed
- Theme preference moved from `SharedPreferences` to **DataStore Preferences**; the 1.0.0 value is
  migrated on first start, so the selected theme is preserved.
- `versionCode` = 2, `versionName` = "1.1.0".

### Fixed
- `fallbackToDestructiveMigration()` removed from the Room builder. The schema is unchanged
  (version 1), so no migration is needed — and a future schema change can never silently wipe notes.

### Notes
- No new permissions; `INTERNET` is still absent from the manifest.
- Notes, archive, version history, import/export and search behave exactly as in 1.0.0; search still
  finds URLs and e-mail addresses because they remain part of the note text.

## [1.0.0]

- Initial release: TXT/MD notes, autosave, archive with undo, version history, search, SAF
  import/export, sharing through `FileProvider`, adaptive icon, light/dark theme, About screen.
