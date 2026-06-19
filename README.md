# ASL Vue I18n

IntelliJ IDEA plugin for lightweight vue-i18n navigation and inspections.

## What it supports

- Command-click / Go to Declaration from any segment of `t('profile.xxx')`, `$t('profile.xxx')`, `$t('郵箱')`, `i18n.t('profile.xxx')`, and `this.$t('profile.xxx')` to matching values in `src/locales/*.json`.
- Command-click / Go to Declaration from locale JSON keys back to source references.
- Navigation popups show target file, line number, and value/source context.
- Missing key inspection for source usages when a key is absent or blank in one of the locale JSON files.
- Unused key inspection for locale JSON keys that are not referenced by source files.
- Common indirect key literals such as `titleKey: 'profile.step.personal'`.

## Project assumptions

This version is optimized for flat locale JSON files under `src/locales`, for example:

```json
{
  "profile.intro.title": "Tell us about yourself",
  "郵箱": "郵箱"
}
```

It scans Vue/JS/TS source files and intentionally avoids a hard dependency on the JavaScript or Vue PSI plugins.

## Build

```bash
./gradlew buildPlugin
```

The installable plugin zip is generated at:

```text
build/distributions/asl-vue-i18n-0.1.4.zip
```

## Install locally

In IntelliJ IDEA:

1. Open `Settings | Plugins`.
2. Click the gear icon.
3. Choose `Install Plugin from Disk...`.
4. Select `build/distributions/asl-vue-i18n-0.1.4.zip`.
5. Restart the IDE.
