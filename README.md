# RailLog 🚆

### Twój dziennik służb — prosty, szybki, zawsze pod ręką

[![Pobierz APK](https://img.shields.io/badge/Pobierz_APK-RailLog_Najnowsza_Wersja-brightgreen?style=for-the-badge&logo=android)](https://github.com/mateuszsz3623/RailLog/releases/download/latest/RailLog-release.apk) [![Build Status](https://img.shields.io/github/actions/workflow/status/mateuszsz3623/RailLog/build-apk.yml?branch=main&style=for-the-badge)](https://github.com/mateuszsz3623/RailLog/actions)

**Aktualna wersja: 2.3.0**

---

## Funkcje wersji 3.0

> Poniżej opisano funkcje wersji 3.0. Linki pobierania prowadzą do aktualnego publicznego wydania wskazanego u góry.

- **KABINA PRO i nowa ikona** — odświeżony wygląd dziennika.
- **Dziennik służb** — zapisuj godziny, nadgodziny, notatki oraz kolejne odcinki trasy z numerami pociągów i pojazdów. Dodawaj kilometry odcinków i korzystaj z pamięci tras. Godziny możesz wpisywać skrótem, np. `600` albo `6.15`, a szkic formularza zachowuje rozpoczęty wpis.
- **Historia i podsumowania** — wyszukuj służby i przeglądaj statystyki. „Rok na torach” pokazuje roczne podsumowanie, a kolekcja zbiera pojazdy i stacje. Twórz karty do udostępniania oraz raport PDF. Eksportuj CSV przygotowany dla polskiego Excela lub kopię JSON do przywrócenia. Przed nadpisaniem danych aplikacja tworzy kopię awaryjną.
- **Plan i kalendarz** — importuj plan z pliku ICS lub odświeżaj go z podanego linku HTTPS. Sugestie z historii ułatwiają uzupełnianie wpisów. Zapisane służby możesz jednorazowo dodać do wybranego kalendarza Androida; dalsza synchronizacja zależy od dostawcy kalendarza.
- **Kontakt z autorem** — wyślij sugestię z ekranu „O aplikacji”.
- **Kopie danych** — udostępnij plik kopii JSON ręcznie lub skonfiguruj opcjonalne połączenie z Dyskiem Google.
- **Przypomnienia, widżet i skróty** — szybciej wracaj do dziennika i najczęstszych czynności.

## 📲 Pobierz aktualne wydanie

> ### 👉 [**Pobierz RailLog-release.apk**](https://github.com/mateuszsz3623/RailLog/releases/download/latest/RailLog-release.apk)

APK produkcyjny publikowany jest automatycznie z gałęzi `main`.

Alternatywnie pobierz go z gałęzi [`apk-latest`](https://github.com/mateuszsz3623/RailLog/raw/apk-latest/RailLog-release.apk) lub z zakładki [Releases](https://github.com/mateuszsz3623/RailLog/releases).

**Instalacja krok po kroku:**

1. Pobierz plik APK z linku powyżej albo z zakładki Releases.
2. Otwórz plik i zezwól na instalację z nieznanych źródeł, jeśli Android o to poprosi.
3. Zainstaluj aplikację.
4. Aktualizacja instaluje się **ponad starą wersję** — dane zostają. Nie odinstalowuj aplikacji przed aktualizacją.

Wersja diagnostyczna: [RailLog-debug.apk](https://github.com/mateuszsz3623/RailLog/releases/download/latest/RailLog-debug.apk) — osobna aplikacja „RailLog Debug”, która może być zainstalowana obok RailLog.

## Prywatność

Wpisy i ustawienia są przechowywane lokalnie na urządzeniu. Kopia systemowa Androida może obejmować dane aplikacji, zależnie od ustawień Androida i używanej usługi. Eksporty, połączenie z Dyskiem Google, dodawanie wybranych służb do kalendarza i pobieranie planu z linku HTTPS są opcjonalne. Instalacje z Google Play mogą korzystać z automatycznego sprawdzania dostępności aktualizacji. RailLog nie wymaga konta, nie wyświetla reklam i nie używa własnego serwera ani własnej analityki.

[Polityka prywatności RailLog](https://nivemi.pl/raillog/polityka-prywatnosci/).

## Dla deweloperów

Kotlin, Jetpack Compose, Material 3, Room, MVVM.

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

Push na `main` uruchamia GitHub Actions, które budują aplikację i publikują APK w wydaniu „latest”.

## Autor

**NIVEMI — Mateusz Szerszeń**

## Licencja

[MIT](LICENSE) · Copyright (c) 2026 Mateusz Szerszeń.
