# Notatki — RailLog (TaktRail)

> Prowadzi Architekt w OpenCode. Stan projektu, decyzje, TODO, gdzie są dostępy. Bez haseł i sekretów.

## Stan projektu (2026-10-28, po redesignie)

- Aplikacja: **RailLog 2.2.0** (versionCode 7) — redesign **„KABINA"** (kokpit maszynisty) scalony do `main` z gałęzi `feature/redesign-kabina`: fonty Inter + JetBrains Mono wbudowane offline, bento-grid Dashboardu z liczbami kokpitowymi (CockpitNumber), karty bez ramek (BentoCard), dolny pasek z pigułką aktywności, Statystyki/Historia/Szczegóły/Formularz/Kalendarz/Ustawienia na kolorach motywu (zero hardcodowanych hexów), ciemny motyw wiodący. Logo/ikona bez zmian.
- Wydania APK buduje GitHub Actions (`.github/workflows/build-apk.yml`) i publikuje w GitHub Releases (wydanie „latest"); główne pliki wydania nazywają się RailLog-release.apk / RailLog-debug.apk.
- Reguły pracy agentów (z Nordtherm, dostosowane do Androida) scalone do `main`.
- Środowisko: JAVA_HOME wskazuje `C:\Program Files\Microsoft\jdk-17.0.21.21-hotspot` (jedyny JDK na dysku) — OK od 28.10. Lokalnie działa też assembleRelease (keystore lokalny dostępny).

## Środowisko Ubuntu (PC, od 2026-12-01)

- JDK 17 z apt: `sudo apt install -y openjdk-17-jdk` → `/usr/lib/jvm/java-17-openjdk-amd64`.
- Android SDK bez Android Studio, w `~/Android/Sdk`: cmdline-tools (pobrane z `dl.google.com/android/repository/`) rozpakowane do `cmdline-tools/latest`, potem `sdkmanager --licenses` i pakiety `platforms;android-35`, `platforms;android-36`, `build-tools;36.0.0`, `platform-tools`.
- `local.properties` (lokalny, w `.gitignore`): `sdk.dir=/home/mateusz/Android/Sdk`.
- **Laptop**: te same kroki. Klucze podpisu release (`RAILLOG_STORE_PASSWORD` itd.) trzeba osobno wpisać w `~/.gradle/gradle.properties`, bez tego release buduje się niepodpisany.

## Incydent bazy v4 (28.10)

- Wydanie 2.1.0 crashowało na telefonie właściciela: baza na telefonie miała schemat v4 po lokalnym, niezcommitowanym buildzie z 26.10 (eksperymenty Antigravity). Naprawione w 2.1.1 migracją downgradu MIGRATION_4_3 (dane zachowane). Wersja bazy w kodzie zostaje 3; kolejna zmiana schematu = wersja 5.
- Gałąź lokalna `backup-dzisiejszy-stan` = backup eksperymentów z 26.10 (ikony semaforowe); nie scalać.

## Decyzje

- **Ikona RailLog KABINA PRO (1.5)**: właściciel zatwierdził wariant 2 — zielony semafor. Wzorzec: `design/icon-propozycje/propozycja_2_zielony.jpg`. Stalowa obudowa w perspektywie, grafitowe tło, górna soczewka wygaszona, dolna świeci na zielono; czerwony pas słupka jest malowanym akcentem.

- **Reguły pracy agentów**: jak w Nordtherm, ale sprawdzenie to `./gradlew assembleDebug` + `./gradlew testDebugUnitTest`; kontrola przed publikacją = pełny build + instalacja APK na telefonie właściciela; bez emulatora i telefonu na co dzień.
- **Tryb Kodera**: automatyczny — Architekt sam woła Kodera w tle, modelem **GLM-5.3-Flash** (`zai-coding-plan/glm-5.3-flash`, wliczony w plan Z.AI).
- **Plan 3.0 „KABINA PRO" (od 2026-12-01)** prowadzony w Claude Code: Opus = architekt (zleca, sprawdza, commituje, wypycha `feature/kabina-pro`), **Sonnet = Koder** (podagent). Strategia i roadmapa: `.ai/strategia.md`.
- **Cel publikacji: Google Play (PL)**. Konto dewelopera, formularze i wysyłkę robi właściciel. Tytuł w sklepie „RailLog: dziennik maszynisty" (kolizja nazwy z francuską aplikacją iOS).
- **Scalenie do `main` = publikacja nowego APK** w GitHub Releases. Wersjonowany tag `v*` tylko za wyraźną zgodą właściciela.
- Architekt nie widzi obrazów wprost — zrzuty przegłada narzędziami wizyjnymi MCP (zai-mcp-server), gdy trzeba.
- Właściciel jest początkujący: tłumaczyć prosto, po polsku.
- **Repo prywatne od 28.10.** Klucz API PLK w sekrecie GitHuba `PLK_API_KEY` i lokalnie w `~/.gradle/gradle.properties` (`RAILLOG_PLK_API_KEY`); wbudowywany w każdy build (bez warunku na widoczność repo — decyzja właściciela). Przy upublicznieniu repo APK z wydań zawierają klucz (wtedy usunąć wydania i wygenerować nowy klucz).
- Baza Room w wersji 5 (plan służb + numer służby); kopia zapasowa Google włączona.

## TODO

- Właściciel ręcznie na GitHubie: usunąć stare wydanie „TaktRail v2.0.0" (Releases → Delete) i ustawić opis repozytorium (About) + ewentualnie tematy (topics).

## Dostępy

- Repo: https://github.com/mateuszsz3623/RailLog (origin).
- Podpis release: keystore w GitHub Secrets (KEYSTORE_BASE64 + hasła). Lokalne `raillog-release.jks` i `KEYSTORE_BASE64.txt` są w `.gitignore` — nigdy nie trafiają do repo.
