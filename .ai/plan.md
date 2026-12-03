# Plan — RailLog 3.0 „KABINA PRO": aplikacja klasy top Google Play

Autor: Claude (planista/architekt w Claude Code)
Data: 2026-12-01
Wersja planu: 5 (v5: wykonanie w Codexie, Architekt Sol, Koder Luna; v4: przycisk „Uzupełnij km w starych służbach" w 2.8; 2026-12-02 v2: nowa ikona 1.5–1.6, kilometry odcinków 2.8–2.10; v3: nowy Etap 5 — ekran „O aplikacji" ze zgłaszaniem sugestii, Dysk Google, Kalendarz, raport PDF, plan .ics z linku, ocena i aktualizacje z Google Play; dawny Etap 5 to teraz Etap 6, kontrola to Etap 7)
Gałąź: `feature/kabina-pro` (od `feature/nivemi-o-aplikacji` = cały `main` + wpis logu + logotypy SVG NIVEMI)
- **Tryb Kodera**: Codex — **Architekt: `gpt-6.2-sol`** (zleca, sprawdza, commituje, wypycha gałąź roboczą), **Koder: `gpt-6-luna`** (podagent; jeśli nie da się go wywołać z innym modelem, tryb ręczny: właściciel otwiera drugie okno `codex -m gpt-6-luna` i pisze „wykonaj zadanie”). Architekt przejmuje zadanie po 2 nieudanych poprawkach Kodera. Oznaczenia [Opus] i [Sonnet] w zadaniach czytaj odpowiednio jako Architekt (Sol) i Koder (Luna).

Przegląd aplikacji, konkurencji i roadmapa: `.ai/strategia.md`.

## Cel

Zrobić z RailLog aplikację, którą maszyniści w Polsce sami pobierają i polecają. Do tego potrzebne są: oprawa premium KABINA PRO (głębia, ruch, wykresy, ilustracje), nowa ikona, domknięcie słabości z przeglądu, opcjonalne kilometry odcinków z pamięcią tras, ekran „O aplikacji" z kontaktem do autora, kopie na Dysku Google i integracje (Kalendarz, raport PDF, plan z linku, Google Play), widżet, przypomnienia i skróty, „Rok na torach" z kolekcją i kartami do udostępniania oraz gotowość do publikacji w Google Play (po polsku).

## Decyzje

- **Oprawa KABINA PRO** to ewolucja „KABINY": grafit, czerwień Griffin (primary), liczby mono (JetBrains Mono), Inter w tekście. Dochodzą radialna poświata i gradientowa krawędź kart hero, sprężyste animacje, animowane liczniki, wykresy Canvas i ilustracje liniowe Canvas. Ciemny motyw zostaje wiodący, jasny jest pełnoprawny. Kolory biorą się tylko z motywu, bez hexów w ekranach.
- **Bez Material You** (kolory z tapety), bo marka ma być rozpoznawalna.
- **Prywatność: „dziennik na telefonie, kopie według ustawień aplikacji i Androida"**. Dysk Google i plan .ics z linku są opcjonalne, a sprawdzanie aktualizacji przez Google Play może następować automatycznie. RailLog działa bez reklam, analityki, śledzenia, kont RailLog i serwera obsługującego dziennik. Autor otrzymuje wiadomości wysłane przez użytkownika oraz może otrzymać prywatną opinię z testu zamkniętego Google Play. Deklaracja w Play uwzględnia przesyłanie danych poza urządzenie, także przez używane biblioteki.
- **Zgłaszanie sugestii przez aplikację pocztową** (`mailto:kontakt@nivemi.pl` z gotowym tematem i wersją). Bez serwera i bez Cloudflare.
- **Dysk Google w dwóch wersjach**: prosta (wysłanie pliku kopii do aplikacji Dysk przez udostępnianie Androida, bez logowania) oraz automatyczna (zgoda Google na zakres `drive.appdata`, kopie w ukrytym folderze aplikacji na Dysku użytkownika, WorkManager). Drive REST v3 wołany zwykłym HTTP, bez ciężkiej biblioteki `google-api-client`.
- **Baza Room zostaje w wersji 5.** Nowe funkcje liczą się z istniejących danych. Nowe ustawienia (przypomnienia, onboarding) trafiają do SharedPreferences, wzór `ThemePreferences.kt`.
- **Google Play, tylko po polsku.** Teksty UI zostają w Kotlinie, a przeniesienie do `strings.xml` to roadmapa 3.2. W sklepie tytuł „RailLog: dziennik maszynisty", bo na iOS istnieje francuska aplikacja „RailLog".
- **Narzędzia**: najnowsze stabilne AGP z linii **8.x** (nie 9.x), `compileSdk`/`targetSdk` **36** (wymóg Play od 31.08.2026), `minSdk` 26 bez zmian.
- **Zrzuty ekranów bez telefonu**: Roborazzi (Robolectric Native Graphics) jest narzędziem przeglądu wizualnego i źródłem zrzutów do sklepu.
- **Wersja**: 2.3.0 → **3.0.0**, versionCode 9 → **10**.
- **Nowa ikona aplikacji** (logo NIVEMI w „O aplikacji" bez zmian). Najpierw 3–4 propozycje graficzne w stylu KABINA PRO do wyboru przez właściciela (1.5), potem wybrana wersja jako czysty wektor: ikona adaptacyjna z warstwą monochromatyczną, PNG dla starszych Androidów i 512 px do sklepu (1.6).
- **Kilometry odcinków (opcjonalne)**:
  - Jeden przełącznik w Ustawieniach „Licz kilometry", domyślnie włączony, zapisany w `AppPreferences`. Zapisany wybór użytkownika ma pierwszeństwo. Po wyłączeniu pola i sumy km znikają z całej aplikacji, a wpisane dane zostają w bazie.
  - Km zapisuje się **przy odcinku**: nowe pole `DutyLeg.distanceKm: Double? = null`. Odcinki są w bazie jako JSON (`Converters`, `ignoreUnknownKeys = true`), więc **bez zmiany schematu i migracji**, a stare kopie zapasowe wczytują się bez zmian. Wartość od 0,1 do 2000, maks. 1 miejsce po przecinku. Wpis z przecinkiem albo kropką, wyświetlanie po polsku: „300 km", „312,5 km".
  - **Pamięć tras** nie ma osobnej tabeli, tylko liczy się z historii. Klucz trasy to para stacji bez względu na kierunek (Bydgoszcz → Warszawa = Warszawa → Bydgoszcz), bez wielkości liter, polskich znaków i nadmiarowych spacji. Wartością jest km z **najnowszego** odcinka tej trasy z wpisanymi km (data służby, potem `updatedAt`). Gdy użytkownik zmieni km, zapisana służba sama staje się nową wartością pamięci.
  - Sumy liczą się tylko z odcinków z wpisanymi km. Pokazywane są: służba/dzień (Szczegóły, karta w Historii, dzień w Kalendarzu), miesiąc (Start, Statystyki + wykres 12 miesięcy), rok i ogółem (Statystyki, Rok na torach, karty do udostępniania, kamienie milowe).

## Poza zakresem

- Zarobki i dodatki (stawki, noc, święta, 50/100%), strażnik czasu pracy (11 h/35 h). To roadmapa 3.1.
- Angielski i inne języki, wersja płatna, konta RailLog, synchronizacja na żywo między urządzeniami (kopia na Dysku to nie synchronizacja), formularz sugestii przez serwer (Cloudflare), Wear OS, osobny układ tabletowy.
- Zmiany schematu bazy, tag `v*`.
- Zakładanie konta Google Play i wysyłka do sklepu. Robi to właściciel według instrukcji z K.3.

## Zasady dla Kodera (każde zadanie)

- Czytaj `AGENTS.md`, potem tylko pliki z zadania. Rób minimum zmian, nic „przy okazji".
- **Bez git** (commit, push i merge robi Opus).
- Sprawdzenie standardowe **(S)**: `./gradlew assembleDebug testDebugUnitTest`.
- Przy zadaniach UI **(S+Z)** dochodzi `./gradlew recordRoborazziDebug` (od zadania 0.3), a nowe lub zmienione ekrany mają mieć test zrzutu w `ScreensScreenshotTest`.
- Kolory tylko z `MaterialTheme.colorScheme` i `RailLogTheme.extendedColors` (od 1.1). Kształty z `Shape.kt`, ruch z `Motion.kt`.
- Na koniec raport w formacie z `AGENTS.md`.

## Etapy i zadania

### Etap 0 — Fundament techniczny

- [x] **0.1 Środowisko Ubuntu** [Opus]
  JDK 17 (`sudo apt install openjdk-17-jdk`, robi właściciel), Android SDK cmdline-tools w `~/Android/Sdk`, `platforms;android-35`, `platforms;android-36`, `build-tools`, `platform-tools`, licencje SDK, lokalny `local.properties` z `sdk.dir=/home/mateusz/Android/Sdk` (plik w `.gitignore`). Instrukcja dla laptopa w `.ai/notatki.md`.
  Gotowe: S przechodzi na nietkniętym kodzie. Sprawdź: `./gradlew assembleDebug testDebugUnitTest`.
  **Stan 2026-12-01 (przerwane, dokończyć w nowej sesji):** JDK 17 zainstalowany (`/usr/lib/jvm/java-17-openjdk-amd64`), cmdline-tools rozpakowane w `~/Android/Sdk/cmdline-tools/latest`. Zostało: `yes | ~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager --licenses`, potem `sdkmanager "platforms;android-35" "platforms;android-36" "build-tools;36.0.0" "platform-tools"`, `local.properties` → `sdk.dir=/home/mateusz/Android/Sdk` (dziś wskazuje ścieżkę z Windowsa) i build plus testy jako punkt odniesienia.

- [x] **0.2 Aktualizacja narzędzi i API 36** [Sonnet]
  Ustaw najnowsze **stabilne** wersje zgodne ze sobą, z AGP 8.x, API 36 i `minSdk` 26 (decyzja właściciela z 2026-12-02). Dotyczy to również zależności pośrednich i obsługi Kotlina przez D8/R8. Zaktualizuj AGP z linii 8.x (nie 9.x), Gradle wrapper zgodny z tym AGP (tabela zgodności AGP), Kotlin 2.x + pasujący KSP (wersja KSP musi odpowiadać Kotlinowi), Compose BOM, Room, Navigation Compose, Lifecycle, Activity Compose, Core KTX, kotlinx-serialization, coroutines, Robolectric. Wersje sprawdzasz w `https://dl.google.com/android/maven2/<grupa>/<artefakt>/maven-metadata.xml` i `https://repo1.maven.org/maven2/<grupa>/<artefakt>/maven-metadata.xml`. `compileSdk = 36`, `targetSdk = 36`. Jeśli Robolectric nie obsługuje SDK 36, dodaj `app/src/test/resources/robolectric.properties` z `sdk=35`. Napraw tylko błędy kompilacji i testów po aktualizacji, bez zmian zachowania aplikacji.
  Pliki: `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `app/build.gradle.kts`, ewentualnie `build.gradle.kts` i pliki z błędami kompilacji.
  Gotowe: build, testy i lint zielone. W raporcie stare → nowe wersje. Sprawdź: `./gradlew assembleDebug testDebugUnitTest lintDebug`.

- [x] **0.3 Podgląd ekranów bez telefonu (Roborazzi)** [Sonnet]
  Dodaj bibliotekę Roborazzi (`io.github.takahirom.roborazzi`: `roborazzi`, `roborazzi-compose`, `roborazzi-junit-rule` oraz plugin Gradle), najnowsza stabilna z Maven Central. Utwórz `app/src/test/java/pl/raillog/app/screenshots/DemoData.kt`: ok. 3 miesiące realistycznych służb kończących się na dniu bieżącym. Serie: EU07, EP09, EU160 (Griffin), ET22, EP07, SM42. Polskie stacje: Warszawa Wschodnia, Kraków Główny, Poznań Główny, Gdynia Główna, Katowice, Wrocław Główny, Łódź Fabryczna. Pociągi IC/TLK 4-cyfrowe. Kilka z nadgodzinami, kilka nocnych, odcinki z pojazdami. Utwórz `ScreensScreenshotTest.kt` (`@RunWith(AndroidJUnit4)`, `@GraphicsMode(NATIVE)`, `@Config(qualifiers = "w411dp-h891dp-xxhdpi")`): baza Room in-memory (wzór `DutyDaoTest.kt`) zasilona DemoData, prawdziwe repozytoria i ViewModele. Renderuj w `RailLogTheme` ekrany Start, Historia, Szczegóły (pierwsza służba), Formularz (nowy), Statystyki, Kalendarz i Ustawienia, każdy w motywie ciemnym i jasnym. Pliki mają nazwy `<ekran>_<dark|light>.png`. Jeśli jakiś ekran wymaga zależności nie do zbudowania w teście, opisz to w raporcie i pomiń go, nie zmieniając kodu produkcyjnego.
  Pliki: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `build.gradle.kts`, `app/src/test/java/pl/raillog/app/screenshots/*`.
  Gotowe: komenda tworzy ok. 14 PNG w `app/build/outputs/roborazzi/`, a zwykłe testy dalej zielone. Sprawdź: `./gradlew testDebugUnitTest recordRoborazziDebug`.

### Etap 1 — Design system KABINA PRO

- [x] **1.1 Kolory, kształty, ruch** [Sonnet]
  W `Color.kt`/`Theme.kt` zdefiniuj **wszystkie** role M3 w obu schematach. Dziś brakuje `surfaceContainerLowest/Low/Container/High/Highest`, `surfaceBright`, `surfaceDim`, `surfaceTint`, `inverseSurface/inverseOnSurface/inversePrimary`, `error/onError/errorContainer/onErrorContainer`, `scrim`, `tertiaryContainer/onTertiaryContainer`. Domyślne wartości M3 są fioletowe. Ciemny: stopnie grafitu między `CarbonDarkBackground` (#0A0E14) a ok. #252D3B. Jasny: stopnie slate od #FFFFFF do ok. #E2E8F0. Nowy `ExtendedColors.kt`: `RailLogExtendedColors` (success, onSuccess, warning, onWarning, glow = primary z alfą, heroGradientStart/End, chartGrid, chartOvertime), dostępny przez `RailLogTheme.extendedColors` (CompositionLocal), wartości dla dark i light. Nowy `Shape.kt`: `Shapes` M3 (extraSmall 8, small 12, medium 16, large 20, extraLarge 28) podpięty w `MaterialTheme`. Nowy `Motion.kt`: obiekt `RailLogMotion` (springi: `snappy`, `gentle`, `bouncy`; czasy 150/250/400 ms; easing emphasized). `Type.kt`: style z MonoFamily dostają `fontFeatureSettings = "tnum"`. `Theme.kt`: usuń ustawianie `window.statusBarColor`/`navigationBarColor` (przestarzałe przy edge-to-edge), zostaw `isAppearanceLight*`.
  Pliki: `core/designsystem/Color.kt`, `Theme.kt`, `Type.kt`, nowe `ExtendedColors.kt`, `Shape.kt`, `Motion.kt`; test zrzutu `DesignSystemScreenshotTest.kt` (paleta + AlertDialog + DatePicker w obu motywach).
  Gotowe: zrzuty dialogu i DatePickera bez fioletowego odcienia. Sprawdź: S+Z.

- [x] **1.2 Komponenty premium** [Sonnet]
  Rozbij `component/RailLogComponents.kt` na pliki tematyczne w `component/` (Buttons, Cards, Chips, Badges, Numbers), bez zmiany publicznych sygnatur. Nowe komponenty:
  - `HeroCard`: tło `surfaceContainerHigh`, radialna poświata `glow` z prawego górnego rogu, krawędź 1 dp gradientem (biel 12% → 0%) od góry, promień 28 dp.
  - `AnimatedCounter(value: Int|String, style)`: zmiana cyfr z animacją pionowego przewijania (`AnimatedContent` per znak, spring `snappy`). Przy pierwszym pokazaniu odlicza od 0 (do ok. 800 ms). `CockpitNumber` dostaje parametr `animated: Boolean = true`.
  - `Skeleton`: prostokąt z animowanym shimmerem z `surfaceContainerHighest`, plus `SkeletonCard`.
  - `EmptyState(illustration, title, message, primaryAction, secondaryAction?)` z ilustracjami Canvas w `component/illustrations/`: `RailsIllustration` (tory w perspektywie + semafor), `CalendarIllustration`, `ChartIllustration`. Linie w `outline`, akcent `primary`.
  - `Modifier.pressScale()`: skala 0.97 przy wciśnięciu, spring.
  - `RailLogSnackbarHost`: Snackbar na `inverseSurface`, promień 16, akcja w `inversePrimary`.
  - Pasek nawigacji w `RailLogNavHost.kt`: pozycje z `Modifier.semantics { role = Role.Tab; selected = … }`, bez duplikatu opisu ikony.
  Pliki: `core/designsystem/component/*`, `presentation/navigation/RailLogNavHost.kt` (tylko semantyka), test `ComponentsScreenshotTest.kt`.
  Gotowe: komponenty widoczne na zrzutach w obu motywach, ekrany kompilują się bez zmian wyglądu (poza nowymi tokenami). Sprawdź: S+Z.

- [x] **1.3 Wykresy (Canvas)** [Sonnet]
  W `core/designsystem/component/charts/`:
  - `BarChart(bars: List<BarEntry(label, value, overtimeValue)>)`: słupki z zaokrąglonymi górami, część nadgodzin w `chartOvertime` na wierzchu, linie siatki `chartGrid`, etykiety mono, wzrost słupków z animacją przy wejściu.
  - `RingGauge(progress: Float, centerText, label)`: łuk 270°, tor `surfaceContainerHighest`, wypełnienie gradientem primary, animowane.
  - `YearHeatmap(year, valuesByDate: Map<LocalDate, Int>)`: 53×7, 5 poziomów intensywności primary, etykiety miesięcy.
  - `Sparkline(values)`: linia z wypełnieniem gradientem pod spodem.
  Wszystko bez bibliotek zewnętrznych, kolory z motywu, `contentDescription` z podsumowaniem danych.
  Pliki: `component/charts/*`, test `ChartsScreenshotTest.kt`.
  Gotowe: zrzuty wykresów z przykładowymi danymi w obu motywach. Sprawdź: S+Z.

- [x] **1.4 Splash i przejścia** [Sonnet]
  Dodaj `androidx.core:core-splashscreen`. W `themes.xml` ustaw `Theme.RailLog.Starting` (tło #0A0E14, ikona `@mipmap/ic_launcher_foreground` lub `@drawable/ic_launcher_foreground`, `postSplashScreenTheme`) oraz osobne tło okna dla jasnego (`values/themes.xml`, #F1F5F9) i ciemnego (`values-night/themes.xml`, #0A0E14). `installSplashScreen()` w `MainActivity`. W `RailLogNavHost.kt` dodaj przejścia: między zakładkami paska fade-through (fade + lekka skala 0.96→1), do Szczegółów i Formularza shared-axis X (slide 30 dp + fade). Czasy i easing z `RailLogMotion`. Predictive back przez `android:enableOnBackInvokedCallback="true"` w manifeście.
  Pliki: `res/values/themes.xml`, nowy `res/values-night/themes.xml`, `AndroidManifest.xml`, `MainActivity.kt`, `RailLogNavHost.kt`, `libs.versions.toml`, `app/build.gradle.kts`.
  Gotowe: build zielony, przejścia w kodzie, brak twardego tła #0E1217 w jasnym motywie. Sprawdź: S.

- [x] **1.5 Nowa ikona — propozycje do wyboru** [Opus + właściciel]
  Architekt generuje 3–4 koncepcje ikony (generator obrazów Codexa albo Antigravity CLI `~/.local/bin/agy`), styl KABINA PRO: tło grafit (#0A0E14 → #1A212E), akcent czerwień Griffin, prosty, gruby znak czytelny przy 48 px (np. motyw toru w perspektywie, semafora, czoła lokomotywy albo litery „R" z szyn). Bez napisów na ikonie („no text"). Koncepcje zapisuje w `design/icon-propozycje/propozycja_<n>.jpg` i pokazuje właścicielowi. **Architekt zatrzymuje się tu do wyboru.** Wybór (numer + ewentualne uwagi) zapisuje w `.ai/notatki.md`.
  Pliki: `design/icon-propozycje/*`, `.ai/notatki.md`.
  Gotowe: właściciel wybrał jedną propozycję.

- [x] **1.6 Nowa ikona — wdrożenie** [Sonnet, przegląd Opus]
  Odtwórz wybraną koncepcję (opis z `.ai/notatki.md` + plik JPG) jako **czysty wektor** z prostych kształtów: `design/raillog_icon_master.svg` (pierwszy plan w strefie bezpiecznej 66/108 dp) i `design/raillog_icon_monochrome.svg` (jeden kolor, bez tła). Podmień `res/drawable/ic_launcher_foreground.xml`, `ic_launcher_background.xml` i `ic_launcher_monochrome.xml` na VectorDrawable z tych SVG. `mipmap-anydpi-v26/ic_launcher*.xml` zostają, mają tylko wskazywać te pliki. Skrypt `design/generate_icons.py` (zaktualizuj istniejący, Pillow + `cairosvg` lub `rsvg-convert`) tworzy PNG `ic_launcher.png` i `ic_launcher_round.png` we wszystkich `mipmap-*dpi` (48/72/96/144/192 px) oraz `design/raillog_icon_512.png`. Stare pliki `taktrail_icon_*` zostaw. Splash (1.4) korzysta z `ic_launcher_foreground`, więc zmienia się sam.
  Pliki: `design/raillog_icon_master.svg`, `design/raillog_icon_monochrome.svg`, `design/generate_icons.py`, `design/raillog_icon_512.png`, `res/drawable/ic_launcher_*.xml`, `res/mipmap-*/ic_launcher*.png`.
  Gotowe: build zielony, skrypt wypisuje wymiary PNG, Opus porównuje `raillog_icon_512.png` z wybraną propozycją. Sprawdź: `python3 design/generate_icons.py && ./gradlew assembleDebug`.

### Etap 2 — Ekrany i poprawki z przeglądu

- [x] **2.1 Start** [Sonnet]
  `StatisticsData` dostaje `totalWorkedMinutes` i `currentMonthWorkedMinutes` (suma `durationMinutes` służb). `DashboardViewModel` udostępnia `isLoading`, godziny miesiąca, normę miesiąca z `WorkingTimeNorm.kt` (bez ICS) i minuty z 6 ostatnich miesięcy. W `DashboardScreen.kt`: `HeroCard` „DZIŚ" (data, status dnia, najbliższa służba z planu) z `AnimatedCounter` godzin miesiąca, `RingGauge` godziny/norma, kafle służb i nadgodzin, `Sparkline` 6 miesięcy, przycisk „NOWA SŁUŻBA" z `pressScale`, chipy pojazdów, ostatnia służba. Podczas ładowania `SkeletonCard` zamiast pustego stanu. Gdy brak służb, `EmptyState` (Rails) z akcjami „Zapisz pierwszą służbę" i „Wczytaj plan .ics" (Ustawienia).
  Pliki: `domain/model/StatisticsData.kt`, `data/repository/DutyRepositoryImpl.kt` (liczenie), `presentation/dashboard/*`, test `WorkedHoursTest.kt`.
  Gotowe: test sum zielony, zrzut Startu z danymi demo i pustego. Sprawdź: S+Z.

- [x] **2.2 Formularz** [Sonnet]
  Czysta funkcja `validateDutyForm(state): List<FormError>` (nowy plik w `presentation/dutyform/`) blokuje zapis, gdy nie podano obu godzin i żaden odcinek nie ma stacji, pociągu ani pojazdu. Zostaje też walidacja formatu godzin. Błędy inline pod polami i Snackbar zamiast `Toast`. Podpowiedzi stacji: `ExposedDropdownMenu`/lista pod polem z unikalnymi stacjami z historii (metoda repozytorium, max 6, dopasowanie od początku, bez wielkości liter i polskich znaków). Chip „Jak ostatnio" kopiuje odcinki ostatniej służby (bez daty i godzin). Przy polach godzin ikona zegara otwiera M3 `TimePicker` w dialogu, a wpis tekstowy z parserem zostaje. Trasa formularza dostaje opcjonalny argument `date` (ISO) ustawiający datę.
  Pliki: `presentation/dutyform/*`, `domain/repository/DutyRepository.kt`, `data/repository/DutyRepositoryImpl.kt`, `core/database/dao/DutyDao.kt` (zapytanie stacji, jeśli potrzebne, bez zmiany schematu), `RailLogNavHost.kt`, test `DutyFormValidationTest.kt`.
  Gotowe: testy walidacji zielone, zrzut formularza z błędem. Sprawdź: S+Z.

- [x] **2.3 Historia i Szczegóły** [Sonnet]
  Repozytorium: `restoreDuty(duty)` wstawia służbę z tym samym id i odcinkami (test w Robolectric). Historia: `SwipeToDismissBox` (od końca do początku) usuwa, a Snackbar „Usunięto służbę · Cofnij" przywraca. Skeleton przy ładowaniu, `EmptyState`, osobny pusty stan wyszukiwania („Nic nie znaleziono"). Szczegóły: dla nieistniejącego id komunikat i powrót. Usunięcie wraca do listy ze Snackbarem „Cofnij". Akcje „Udostępnij" (tekst: data, godziny, trasa, pociągi, pojazdy przez `ACTION_SEND`) i „Duplikuj na dziś" (formularz z odcinkami tej służby i dzisiejszą datą). Shared element (`SharedTransitionLayout`) obejmuje datę i godziny z karty w Historii i nagłówek Szczegółów.
  Pliki: `presentation/history/*`, `presentation/detail/*`, `RailLogNavHost.kt`, repozytorium i DAO (bez zmiany schematu), test `RestoreDutyTest.kt`.
  Gotowe: test przywracania zielony, zrzuty Historii (lista, pusta) i Szczegółów. Sprawdź: S+Z.

- [x] **2.4 Statystyki** [Sonnet]
  Liczby okresu z `AnimatedCounter`: godziny, służby, nadgodziny, średnia długość służby. `RingGauge` dla godzin wobec normy w wybranym miesiącu. `BarChart` z 12 miesięcy (godziny + nadgodziny), rozkład dni tygodnia (7 słupków). Ranking serii i trasy zostają. Pusty stan zamiast zer.
  Pliki: `presentation/statistics/*`, ewentualnie `StatisticsData.kt` i repozytorium.
  Gotowe: zrzuty z danymi demo i puste. Sprawdź: S+Z.

- [x] **2.5 Kalendarz i Ustawienia** [Sonnet]
  Kalendarz: tap w dzień bez służby pokazuje akcję „Dodaj służbę w tym dniu" (formularz z `date`). Komórki dni z tłem o intensywności zależnej od godzin (4 poziomy primary). Przewijanie miesięcy palcem (`HorizontalPager`) obok strzałek. Ustawienia: sekcje jako karty z ikonami w kółkach tonalnych (Wygląd, Plan służb, Dane i kopie, Prywatność, O aplikacji). Nowe pozycje: „Polityka prywatności" (otwiera URL ze stałej `PRIVACY_POLICY_URL` w `core/util/AppLinks.kt`, na razie `https://github.com/mateuszsz3623/RailLog/blob/main/docs/polityka-prywatnosci.md`), „Oceń w Google Play" (`market://details?id=pl.raillog.app` z fallbackiem https), „Licencje open source" (dialog z treścią jak w `THIRD_PARTY.md`). W 5.1 te trzy pozycje przechodzą na ekran „O aplikacji".
  Pliki: `presentation/calendar/*`, `presentation/settings/*`, nowy `core/util/AppLinks.kt`.
  Gotowe: zrzuty obu ekranów. Sprawdź: S+Z.

- [x] **2.6 Onboarding** [Sonnet]
  Ekran `presentation/onboarding/OnboardingScreen.kt`: `HorizontalPager` z 3 stronami (ilustracja Canvas, tytuł, opis): „Twój dziennik służb" (trasy, pociągi, pojazdy w 20 s), „Twoje dane, Twoja decyzja" (wszystko zostaje na telefonie, chmurę włączasz sam, bez reklam i śledzenia), „Zacznij" (przyciski „Wczytaj plan .ics" i „Zapisz pierwszą służbę"). Wskaźnik stron i „Pomiń". Flaga `onboardingDone` w nowym `core/util/AppPreferences.kt` (SharedPreferences). Onboarding pokazuje się tylko, gdy flaga = false **i** baza nie ma służb. Przy aktualizacji z 2.3.0 z danymi flaga ustawia się od razu.
  Pliki: `presentation/onboarding/*`, `core/util/AppPreferences.kt`, `RailLogNavHost.kt`/`MainActivity.kt`, test logiki „czy pokazać".
  Gotowe: test zielony, zrzuty 3 stron. Sprawdź: S+Z.

- [x] **2.7 Dostępność i duże ekrany** [Sonnet]
  Uzupełnij `contentDescription` ikon niosących znaczenie. Dekoracyjne zostają `null`, ale tylko gdy obok jest tekst. Cele dotyku ≥ 48 dp (`minimumInteractiveComponentSize`). Treść ekranów w kontenerze o maks. szerokości 640 dp, wyśrodkowanym (wspólny `Modifier.contentWidth()` w designsystem). Zrzuty kontrolne: Start i Formularz z `fontScale = 1.3` oraz Start w `w800dp-h480dp`.
  Pliki: ekrany w `presentation/*`, `core/designsystem/*`, testy zrzutów.
  Gotowe: zrzuty bez uciętych tekstów i z wyśrodkowaną treścią. Sprawdź: S+Z.

- [x] **2.8 Kilometry — dane, pamięć tras, przełącznik** [Sonnet]
  `DutyLeg` dostaje `val distanceKm: Double? = null` (ostatni parametr, domyślny, więc stare JSON-y i kopie zapasowe czytają się bez zmian). Nowy czysty Kotlin `domain/distance/`:
  - `RouteKey.of(start, end): String?` — `null`, gdy brakuje którejś stacji. Normalizacja: trim, zbite spacje, małe litery, bez polskich znaków (ą→a, ł→l itd.), para posortowana (A–B = B–A).
  - `RouteDistanceMemory.build(duties): Map<String, Double>` — dla każdego klucza km z najnowszego odcinka z `distanceKm != null` (sortowanie po dacie służby, potem `updatedAt`).
  - `DistanceTotals`: `forDuty(duty)`, `forDay(duties, date)`, `forMonth(duties, YearMonth)`, `forYear(duties, year)`, `total(duties)` — suma tylko odcinków z km, wynik `Double`, plus liczba odcinków bez km (do podpowiedzi „x odcinków bez km").
  - `KmFormat.parse(text): Double?` (przecinek/kropka, zakres 0,1–2000, maks. 1 miejsce po przecinku, inaczej `null`) i `KmFormat.format(km): String` („300 km", „312,5 km", tysiące ze spacją: „12 480 km").
  Repozytorium: `observeRouteDistanceMemory(): Flow<Map<String, Double>>` (z istniejącego strumienia służb, bez nowego zapytania SQL). `AppPreferences` (z 2.6): `distanceEnabled: Boolean` + `Flow` (domyślnie `true`, jeśli użytkownik jeszcze nie zapisał wyboru). Ustawienia: nowa karta-sekcja „Służby" (ikona trasy) między „Wygląd" a „Plan służb" (układ z 2.5), w niej przełącznik „Licz kilometry" z opisem „Wpisuj km przy odcinkach — trasy zapamiętują się same". `DemoData` (0.3): dodaj km do większości odcinków demo (realne odległości, np. Warszawa Wschodnia–Kraków Główny 293, Warszawa–Poznań 305), kilka odcinków bez km.
  **Uzupełnianie starych służb**: czysta funkcja `DistanceBackfill.plan(duties, memory): BackfillResult` (lista zmienionych służb + liczba odcinków i służb) uzupełnia km **tylko** w odcinkach z `distanceKm == null`, których trasa jest w pamięci. Wpisanych km nigdy nie nadpisuje. W Ustawieniach, pod przełącznikiem (widoczne tylko, gdy jest włączony), przycisk „Uzupełnij km w starych służbach". Najpierw dialog: „Uzupełnię km w N odcinkach (M służb) na podstawie zapamiętanych tras. Wpisanych km nie zmienię." z przyciskami „Uzupełnij" / „Anuluj". Gdy nie ma czego uzupełnić, Snackbar „Brak odcinków do uzupełnienia". Przed zapisem robi się automatyczna kopia przez istniejący `AutoBackupStore` (jak przed przywracaniem kopii). Zapis jedną transakcją w repozytorium (`updateDuties(list)`), na koniec Snackbar „Uzupełniono N odcinków".
  Pliki: `domain/model/DutyLeg.kt`, nowe `domain/distance/*`, `domain/repository/DutyRepository.kt`, `data/repository/DutyRepositoryImpl.kt`, `core/util/AppPreferences.kt`, `presentation/settings/*`, `app/src/test/.../screenshots/DemoData.kt`, testy `RouteKeyTest.kt`, `RouteDistanceMemoryTest.kt`, `DistanceTotalsTest.kt`, `KmFormatTest.kt`, `DistanceBackfillTest.kt`, w `RestoreBackupTest` (lub nowym teście) przypadek: kopia z km → przywrócenie zachowuje km, a stara kopia bez km wczytuje się z `null`.
  Gotowe: testy zielone (kierunek A→B = B→A, polskie znaki, najnowsza wartość wygrywa, odcinki bez km pomijane w sumie, przełom miesiąca/roku, parsowanie „312,5"/„312.5"/„abc"/„0"; uzupełnianie: nie nadpisuje wpisanych km, pomija nieznane trasy, działa w obu kierunkach). Sprawdź: S.

- [x] **2.9 Kilometry — formularz** [Sonnet]
  Gdy `distanceEnabled`, każdy odcinek w formularzu ma na dole pole „Kilometry", pod danymi trasy i pojazdu (klawiatura liczbowa z przecinkiem, sufiks „km", szerokość jak pole pociągu). **Autouzupełnianie**: gdy obie stacje odcinka są wpisane, a pole km jest puste i niezmieniane ręcznie w tej sesji formularza, wpisz wartość z `RouteDistanceMemory` i pokaż pod polem małą podpowiedź „z pamięci trasy". Zmiana stacji ponawia podpowiedź tylko wtedy, gdy km nie były zmieniane ręcznie. Ręczna zmiana jest zapisywana i, jako najnowsza, staje się nową pamięcią trasy. Pod listą odcinków wiersz „Razem: 612 km" (mono, `AnimatedCounter` niepotrzebny). Błędny wpis daje błąd inline (z `validateDutyForm` z 2.2: nowy `FormError.InvalidKm(legIndex)`). Puste km jest dozwolone. „Jak ostatnio" i „Duplikuj na dziś" kopiują też km. Gdy przełącznik jest wyłączony, pole jest ukryte, a istniejące km odcinka zostają niezmienione przy zapisie (nie kasuj ich). Szkic formularza (`draftJson`) zapamiętuje km.
  Pliki: `presentation/dutyform/*`, test `DutyFormKmTest.kt` (logika autouzupełniania: puste → z pamięci, ręczna zmiana blokuje nadpisanie, wyłączony przełącznik nie kasuje km, walidacja).
  Gotowe: testy zielone, zrzut formularza z km (jeden z pamięci, jeden ręczny, jeden pusty). Sprawdź: S+Z.

- [x] **2.10 Kilometry — sumy na ekranach** [Sonnet]
  Tylko gdy `distanceEnabled` (inaczej ekrany wyglądają jak dotąd):
  - **Szczegóły**: km przy każdym odcinku i „Razem: X km" w nagłówku. Tekst „Udostępnij" (2.3) dopisuje km. **Historia**: na karcie służby chip „X km" (gdy > 0). **Kalendarz**: w panelu wybranego dnia suma km dnia, a w nagłówku miesiąca „X km w miesiącu".
  - **Start**: kafel „Kilometry" z sumą bieżącego miesiąca (`AnimatedCounter`) obok kafli służb i nadgodzin.
  - **Statystyki**: w liczbach okresu km (miesiąc lub rok zależnie od wybranego okresu) i „Ogółem X km". Przełącznik w `BarChart` 12 miesięcy „Godziny / Kilometry". Ranking tras dostaje kolumnę km. Gdy w okresie są odcinki bez km, drobna podpowiedź „N odcinków bez km".
  Dane z `DistanceTotals` (2.8) w ViewModelach. Formatowanie tylko przez `KmFormat`.
  Pliki: `presentation/detail/*`, `presentation/history/*`, `presentation/calendar/*`, `presentation/dashboard/*`, `presentation/statistics/*`, ewentualnie `StatisticsData.kt`, testy zrzutów (Start, Szczegóły, Statystyki z km — przełącznik włączony; Start z wyłączonym, bez kafla km).
  Gotowe: zrzuty z km w obu motywach, testy zielone. Sprawdź: S+Z.

### Etap 3 — Widżet, przypomnienia, skróty

- [x] **3.1 Głębokie linki i skróty** [Sonnet]
  W NavHost dodaj `navDeepLink`: `raillog://new?date={date}&plannedId={plannedId}` (formularz), `raillog://calendar`, `raillog://statistics`. **Bez** publicznego intent-filtra w manifeście: linki uruchamiają jawne intenty do `MainActivity` z `data`. Dodaj `res/xml/shortcuts.xml` ze statycznymi skrótami „Nowa służba", „Kalendarz", „Statystyki" (ikony wektorowe) i `meta-data android.app.shortcuts` w manifeście. Obsługa `onNewIntent` (`navController.handleDeepLink`).
  Pliki: `RailLogNavHost.kt`, `Screen.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `res/xml/shortcuts.xml`, `res/drawable/ic_shortcut_*.xml`.
  Gotowe: build zielony, test jednostkowy parsowania argumentów linku (jeśli logika jest wydzielona). Sprawdź: S.

- [x] **3.2 Przypomnienia** [Sonnet]
  Dodaj WorkManager. `core/reminder/ReminderTimeCalculator.kt` to czysta funkcja: najbliższy termin = koniec najbliższej przyszłej służby z planu + 15 min, a w trybie codziennym najbliższa godzina HH:MM. `ReminderScheduler` (unikalne zadanie `REPLACE`) wywołuj po starcie aplikacji, imporcie planu, zapisie służby i zmianie ustawień. `ReminderWorker`: jeśli dla daty z planu nie ma zapisanej służby, pokaż powiadomienie „Zapisz służbę <nazwa>" z akcją (PendingIntent z deep linkiem `raillog://new?plannedId=`), potem zaplanuj kolejne. Kanał „Przypomnienia". Uprawnienie `POST_NOTIFICATIONS` w manifeście, a prośba o nie przy włączaniu przełącznika w Ustawieniach. Ustawienia: przełącznik „Przypominaj po służbie z planu", przełącznik „Codzienne przypomnienie" + wybór godziny (domyślnie 21:00). Wartości w `AppPreferences`.
  Pliki: nowy `core/reminder/*`, `AndroidManifest.xml`, `RailLogApplication.kt`, `presentation/settings/*`, miejsca zapisu i importu (ViewModel lub repozytorium), `libs.versions.toml`, `app/build.gradle.kts`, test `ReminderTimeCalculatorTest.kt`.
  Gotowe: testy terminów zielone (służba przez północ, brak planu, tryb codzienny). Sprawdź: S.

- [x] **3.3 Widżet Glance** [Sonnet]
  Dodaj `androidx.glance:glance-appwidget` i `glance-material3`. Widżet `RailLogWidget` 4×2 (oraz minimalny 2×2), styl KABINA: tło grafit (`ColorProviders` dla dark i light), nagłówek „RAILLOG", data, najbliższa służba z planu albo „Dziś wolne", godziny miesiąca / norma (mono), przycisk „+ Służba" (deep link `raillog://new`). Stan budowany czystą funkcją `WidgetStateBuilder` z danych repozytorium. `res/xml/raillog_widget_info.xml` z `previewLayout` (layout XML), `targetCellWidth/Height`, `updatePeriodMillis = 1800000`. Wywołanie `RailLogWidget().updateAll(context)` po zapisie, usunięciu, imporcie planu.
  Pliki: nowy `presentation/widget/*`, `res/xml/raillog_widget_info.xml`, `res/layout/widget_preview.xml`, `AndroidManifest.xml` (receiver), repozytorium lub ViewModele (wywołanie odświeżenia), test `WidgetStateBuilderTest.kt`.
  Gotowe: test zielony, build zielony. Sprawdź: S.

### Etap 4 — Rok na torach i kolekcja

- [x] **4.1 Logika podsumowań** [Sonnet]
  Czysty Kotlin w `domain/insights/`. `YearInReviewCalculator.calculate(duties, year)` → `YearInReview`: liczba służb, godziny, nadgodziny, służby nocne (dowolna część między 22:00 a 6:00, z obsługą przejścia przez północ), najdłuższa służba, najwcześniejszy start, najczęstsza seria pojazdu, liczba unikalnych pojazdów (seria+numer) i stacji, najczęstsza trasa, najbardziej pracowity miesiąc, najdłuższa seria kolejnych dni ze służbą, pierwsza służba roku, **km w roku i najdłuższa trasa w km** (z `DistanceTotals`, `null`, gdy brak km). `CollectionCalculator`: dla każdej serii lista unikalnych numerów z datą pierwszego razu i liczbą służb, stacje z licznikami i datą pierwszej wizyty. `Milestones`: lista zdobytych i następnych progów (1/10/50/100/250/500 służb, 5/10/20 serii, pierwsza nocka, 1000 h, a gdy `distanceEnabled`: 1 000 / 10 000 / 50 000 / 100 000 km). Do parsowania pojazdów użyj istniejącego `VehicleStringParser`.
  Pliki: `domain/insights/*`, testy `YearInReviewCalculatorTest.kt`, `CollectionCalculatorTest.kt`.
  Gotowe: testy na przypadkach brzegowych (pusty rok, przejście przez północ, przełom roku). Sprawdź: S.

- [x] **4.2 Ekran „Rok na torach"** [Sonnet]
  `presentation/yearreview/YearReviewScreen.kt` + ViewModel: pionowy lub poziomy pager „stories" z 6–7 pełnoekranowymi kartami: intro „Twój rok <rok> na torach", godziny i służby, nadgodziny i nocki, ulubiona seria + liczba pojazdów, stacje i trasa, rekordy (najdłuższa służba, najwcześniejszy start, seria dni), **kilometry roku i najdłuższa trasa** (karta tylko gdy `distanceEnabled` i są km), finał z podsumowaniem. Tła z gradientami `heroGradient`, wielkie `AnimatedCounter`, pasek postępu stories u góry, tap w prawo i w lewo. Wybór roku (lata z danymi). Wejście z ekranu Statystyki (karta „Rok na torach") oraz baner na Starcie w grudniu i styczniu (z ukryciem przyciskiem X, flaga w `AppPreferences` na rok).
  Pliki: `presentation/yearreview/*`, `RailLogNavHost.kt`, `presentation/statistics/StatisticsScreen.kt`, `presentation/dashboard/DashboardScreen.kt`, testy zrzutów kart.
  Gotowe: zrzuty wszystkich kart z danymi demo. Sprawdź: S+Z.

- [x] **4.3 Karty do udostępnienia** [Sonnet]
  `core/share/ShareCardRenderer.kt`: render composable do bitmapy (`rememberGraphicsLayer` + `drawWithContent { record }` → `toImageBitmap()`), zapis PNG w `cacheDir/share/`, udostępnienie przez istniejący `FileProvider` (`res/xml/file_paths.xml`, ścieżka cache, jeśli jej brak) i `ACTION_SEND` image/png. Formaty: story 1080×1920 i kwadrat 1080×1080. Każda karta ma stopkę „RailLog · dziennik maszynisty". Tylko dane zbiorcze. Przycisk „Udostępnij" na każdej karcie Roku na torach oraz „Udostępnij miesiąc" w Statystykach (karta miesiąca: godziny, służby, nadgodziny, top seria, km, gdy `distanceEnabled` i są km).
  Pliki: `core/share/*`, `res/xml/file_paths.xml`, `presentation/yearreview/*`, `presentation/statistics/*`, testy zrzutów kart udostępniania.
  Gotowe: zrzuty kart w obu formatach. Sprawdź: S+Z.

- [x] **4.4 Kolekcja** [Sonnet]
  Zakładka „Karta szlaku" w Historii zostaje rozbudowana: sekcja „Kolekcja pojazdów" (siatka odznak serii: nazwa serii mono, liczba unikalnych numerów, data pierwszego razu, tap rozwija listę numerów), „Stacje" (lista z licznikami i pierwszą wizytą) i „Kamienie milowe" (zdobyte z datą, następny z paskiem postępu). Dane z `CollectionCalculator` i `Milestones` (4.1).
  Pliki: `presentation/history/*`.
  Gotowe: zrzut zakładki z danymi demo. Sprawdź: S+Z.

### Etap 5 — O aplikacji, Dysk Google i integracje

- [x] **5.1 Ekran „O aplikacji" i zgłaszanie sugestii** [Sonnet]
  **Logo**: obecne `res/drawable/ic_nivemi_logo_on_dark.xml` i `ic_nivemi_logo_on_light.xml` są stare (całe białe, bez miętowej kropki). Wygeneruj je na nowo jako VectorDrawable z `svg.nivemi.logo/nivemi-logo-poziome-ciemne-tlo.svg` i `nivemi-logo-poziome-jasne-tlo.svg` (identyczne z księgą znaku NIVEMI v1.2: mięta #6FE3C4 na ciemnym, #0F9571 na jasnym). Kolory logo zostają firmowe, to jedyny wyjątek od zasady „kolory tylko z motywu". Zachowaj proporcje z `viewBox`.
  **Ekran** `presentation/about/AboutScreen.kt` (trasa `about`, wejście z karty „O aplikacji" w Ustawieniach, która staje się krótkim wierszem z małym logo NIVEMI i strzałką). Od góry: ikona RailLog (z 1.6) + „RailLog" + „Wersja 3.0.0" (z `BuildConfig.VERSION_NAME`, mono). Pod spodem opis (dokładnie ten tekst):
  > RailLog to dziennik służby dla maszynistów. Służbę zapisujesz w kilkanaście sekund: trasę, pociągi, pojazdy, godziny i nadgodziny. Potem wszystko masz pod ręką: historię, kalendarz, statystyki i podsumowanie roku.
  >
  > Twoje dane zostają na Twoim telefonie. Chmurę, na przykład kopię na Dysku Google, włączasz tylko wtedy, gdy sam tego chcesz. Bez reklam i bez śledzenia.

  Dalej `HeroCard` z przyciskiem **„Zgłoś sugestię lub uwagę"** (FilledTonalButton z ikoną koperty, na całą szerokość karty) i podpisem „Masz pomysł albo coś nie działa? Napisz, czytam każdą wiadomość." Pod spodem lista: „Co nowego w 3.0" (dialog z listą zmian), „Polityka prywatności", „Oceń w Google Play", „Licencje open source" (przeniesione z 2.5). Na dole stopka: logo NIVEMI (wariant wg jasności tła, szer. ok. 120 dp), „Autor: Mateusz Szerszeń", link „nivemi.pl" (otwiera `https://nivemi.pl`), „© 2026 NIVEMI".
  **Sugestie**: po kliknięciu arkusz (`ModalBottomSheet`) z trzema chipami „Sugestia" / „Błąd" / „Inne" i przyciskiem „Napisz e-mail". Czysta funkcja `FeedbackMail.build(type, appVersion, versionCode, androidRelease, sdkInt, deviceModel): FeedbackMail(to, subject, body)`: temat „RailLog 3.0.0 — sugestia" (lub „— błąd", „— uwaga"), treść: pusta linia na wiadomość, potem blok „---\nRailLog 3.0.0 (10)\nAndroid 15 (API 35)\nUrządzenie: <producent model>". Intent `ACTION_SENDTO` z `mailto:` + `EXTRA_EMAIL`, `EXTRA_SUBJECT`, `EXTRA_TEXT`. Przy `ActivityNotFoundException` pokaż dialog z adresem i przyciskiem „Kopiuj adres" (schowek + Snackbar). Stała `CONTACT_EMAIL = "kontakt@nivemi.pl"` i `NIVEMI_URL` w `core/util/AppLinks.kt`.
  Zmień też tekst prywatności w Ustawieniach (dziś „działa w 100% offline") na: „Bez kont, reklam i śledzenia. Dane są na Twoim telefonie. Internet jest używany tylko w funkcjach, które sam włączysz: kopia na Dysku Google, plan z linku, aktualizacje z Google Play."
  Pliki: `res/drawable/ic_nivemi_logo_on_*.xml`, nowe `presentation/about/*`, `presentation/settings/SettingsScreen.kt`, `RailLogNavHost.kt`, `Screen.kt`, `core/util/AppLinks.kt`, test `FeedbackMailTest.kt`, testy zrzutów ekranu O aplikacji i arkusza.
  Gotowe: test zielony, zrzuty w obu motywach z miętową kropką w logo. Sprawdź: S+Z.

- [x] **5.2 Kopia na Dysk Google — wersja prosta** [Sonnet]
  W Ustawieniach, w sekcji „Dane i kopie", dodaj przycisk „Wyślij kopię na Dysk Google". Tworzy plik kopii tak samo jak obecny eksport (`BackupManager.createBackupJson`) w `cacheDir/backup/raillog-kopia-RRRR-MM-DD.json`, udostępnia go przez istniejący `FileProvider` (`res/xml/file_paths.xml` ma już `cache-path`) intentem `ACTION_SEND` (`application/json`) z `setPackage("com.google.android.apps.docs")`. Gdy Dysku nie ma, użyj zwykłego wyboru aplikacji (`createChooser`). Pod przyciskiem „Przywróć z pliku" dopisz podpowiedź: „Plik możesz wybrać też z Dysku Google". Nazwa pliku z czystej funkcji (test).
  Pliki: `presentation/settings/*`, ewentualnie `core/util/BackupManager.kt`, test `BackupFileNameTest.kt`.
  Gotowe: test zielony, build zielony. Sprawdź: S.

- [x] **5.3 Automatyczna kopia na Dysku Google** [Sonnet, przegląd Opus]
  Manifest: `android.permission.INTERNET`. Zależność `com.google.android.gms:play-services-auth` (najnowsza stabilna). Nowy pakiet `core/drive/`:
  - `DriveAuth`: `Identity.getAuthorizationClient(context).authorize(AuthorizationRequest` ze `Scope("https://www.googleapis.com/auth/drive.appdata"))`. Gdy wynik `hasResolution()`, Ustawienia uruchamiają `pendingIntent` (`StartIntentSenderForResult`). W tle (Worker) tylko ciche `authorize`, a gdy wymaga zgody, powiadomienie „Połącz ponownie RailLog z Dyskiem Google" (kanał „Kopie zapasowe").
  - `DriveClient` (HttpURLConnection + kotlinx-serialization, timeouty 20 s): `upload(name, json)` (multipart do `https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart`, `parents=["appDataFolder"]`), `list()` (`files?spaces=appDataFolder&fields=files(id,name,createdTime,size)&orderBy=createdTime desc`), `download(id)` (`alt=media`), `delete(id)`. Błąd 401 → jedno ponowienie z nowym tokenem.
  - `DriveBackupPolicy` (czysty Kotlin): nazwa `raillog-auto-<RRRR-MM-DD_HHmm>.json`, które kopie usunąć (zostaje 10 najnowszych), czy kopia jest potrzebna (dane zmieniły się od ostatniej kopii: porównanie `max(updatedAt)` i liczby służb zapisanych w `AppPreferences`).
  - `DriveBackupWorker` (WorkManager, `PeriodicWorkRequest` 1 dzień albo 7 dni, warunek: sieć; opcja „tylko Wi-Fi" → `UNMETERED`). Unikalne zadanie `UPDATE`.
  Ustawienia, sekcja „Dane i kopie" → karta „Kopia na Dysku Google": stan („Nie połączono" / „Połączono · ostatnia kopia: 2 gru, 21:14"), „Połącz z Dyskiem Google", wybór „Wyłączona / Codziennie / Co tydzień", przełącznik „Tylko przez Wi-Fi", „Zrób kopię teraz", „Przywróć z Dysku" (lista kopii z datą i rozmiarem, wybór → istniejące potwierdzenie i przywracanie jak z pliku), „Odłącz" (wyłącza zadanie, czyści stan; jeśli API ma `revokeAccess`, wywołaj je). Wartości w `AppPreferences`. Kopia na Dysku to ten sam JSON co eksport do pliku.
  Kod nie zawiera żadnego Client ID ani sekretu: klient OAuth typu Android rozpoznaje aplikację po nazwie pakietu i SHA-1 podpisu (konfiguruje go właściciel według K.3).
  Pliki: `AndroidManifest.xml`, `libs.versions.toml`, `app/build.gradle.kts`, nowe `core/drive/*`, `presentation/settings/*`, `core/util/AppPreferences.kt`, `RailLogApplication.kt` (kanał powiadomień, ewentualnie ponowne zaplanowanie), testy `DriveBackupPolicyTest.kt` i `DriveFileListParsingTest.kt` (przykładowy JSON odpowiedzi Drive).
  Gotowe: testy zielone, build zielony, w kodzie brak kluczy i ID. Sprawdź: S + `grep -rn "apps.googleusercontent.com\|AIza" app/src` pusty.

- [x] **5.4 Kalendarz telefonu (Google Calendar)** [Sonnet]
  Przez `CalendarContract` (uprawnienia `READ_CALENDAR`, `WRITE_CALENDAR`, prośba dopiero przy włączaniu). Ustawienia → nowa karta „Kalendarz": wybór kalendarza (lista kalendarzy z prawem zapisu, z nazwą konta, np. Google), przełączniki „Plan służb w kalendarzu" i „Zapisane służby w kalendarzu", przycisk „Usuń wydarzenia RailLog z kalendarza". Każde wydarzenie RailLog ma w opisie znacznik `#raillog` i identyfikator źródła (`#raillog-plan-<id>` / `#raillog-duty-<id>`). `CalendarSync` przy każdej synchronizacji usuwa wydarzenia ze znacznikiem w wybranym kalendarzu w oknie od −60 dni do końca planu i wstawia je od nowa (prosto i bez mapowania id). Synchronizacja po imporcie planu, zapisie, edycji i usunięciu służby oraz po zmianie ustawień, w tle (`Dispatchers.IO`). Czysty `CalendarEventMapper`: tytuł („Służba 135 · Warszawa Wsch. → Kraków Gł." albo nazwa z planu), start i koniec z obsługą przejścia przez północ, całodniowe, gdy brak godzin, opis z pociągami i pojazdami + znacznik, strefa `Europe/Warsaw`.
  Pliki: nowe `core/calendar/*`, `presentation/settings/*`, `AndroidManifest.xml`, miejsca zapisu i importu (ViewModele lub repozytorium), `AppPreferences`, test `CalendarEventMapperTest.kt`.
  Gotowe: testy zielone (przez północ, bez godzin, znacznik w opisie). Sprawdź: S.

- [x] **5.5 Plan .ics z linku** [Sonnet]
  Wydziel logikę z `SettingsViewModel.importPlan(icsText)` do `domain/plan/PlanImporter` (używa `IcsParser`), z którego korzystają ViewModel i Worker (zachowanie importu z pliku bez zmian). Ustawienia → „Plan służb": „Wczytaj z linku" (pole URL; `webcal://` zamień na `https://`; tylko `https`), pobranie (HttpURLConnection, timeout 15 s, maks. 2 MB, błędy po polsku: brak internetu, zły adres, to nie jest plik kalendarza). Po udanym imporcie link zapisuje się w `AppPreferences`. Wtedy widać: „Z linku · odświeżono 2 gru, 06:00", „Odśwież teraz", „Odłącz link". `PlanRefreshWorker` co 12 h (warunek: sieć) + przy starcie aplikacji, gdy ostatnie odświeżenie było > 6 h temu. Po odświeżeniu: przeliczenie przypomnień (3.2), odświeżenie widżetu (3.3), synchronizacja kalendarza (5.4).
  Pliki: nowe `domain/plan/*`, `core/plan/PlanRefreshWorker.kt` (lub w `core/reminder/` obok innych Workerów), `presentation/settings/*`, `AppPreferences`, testy `PlanUrlTest.kt` (normalizacja i walidacja URL) i `PlanImporterTest.kt`.
  Gotowe: testy zielone, import z pliku działa jak wcześniej (dotychczasowe testy zielone). Sprawdź: S.

- [x] **5.6 Raport miesięczny PDF** [Sonnet]
  `core/report/MonthlyReportBuilder` (czysty Kotlin): z miesiąca i służb robi wiersze (data, nr służby, od–do, czas, nadgodziny, trasa, pociągi, km gdy `distanceEnabled`) i podsumowanie (liczba służb, suma godzin, nadgodzin, km, norma miesiąca z `WorkingTimeNorm.kt`). `MonthlyReportPdf` rysuje A4 pionowo (595×842 pt) przez `android.graphics.pdf.PdfDocument`, bez bibliotek: nagłówek „RailLog · Raport służb · grudzień 2026", opcjonalnie imię i nazwisko (pole w dialogu, zapamiętane w `AppPreferences`), tabela z podziałem na strony i powtarzanym nagłówkiem, podsumowanie, stopka „Wygenerowano w RailLog · strona 1/2". Czcionki Inter i JetBrains Mono z `res/font`. Wejście: w Statystykach przy wybranym miesiącu „Raport PDF" i w Ustawieniach „Dane i kopie" obok eksportu CSV. Akcje: „Zapisz" (`CreateDocument("application/pdf")`) i „Udostępnij" (`ACTION_SEND` przez `FileProvider`).
  Pliki: nowe `core/report/*`, `presentation/statistics/*`, `presentation/settings/*`, `AppPreferences`, testy `MonthlyReportBuilderTest.kt` (sumy, przez północ, podział na strony) i, jeśli Robolectric obsługuje `PdfDocument`, test, że PDF ma > 0 stron.
  Gotowe: testy zielone. Sprawdź: S.

- [x] **5.7 Google Play: ocena i aktualizacje** [Sonnet]
  Zależności `com.google.android.play:review-ktx` i `app-update-ktx`. Czysta `ReviewPromptPolicy.shouldAsk(dutyCount, firstLaunchAt, lastAskedAt, now)`: ≥ 20 służb, ≥ 14 dni od pierwszego uruchomienia, nie częściej niż co 120 dni. Prośba o ocenę (`ReviewManager`) po udanym zapisie służby, gdy warunek spełniony. Daty w `AppPreferences` (pierwsze uruchomienie zapisywane przy starcie). Aktualizacje: przy starcie `AppUpdateManager.appUpdateInfo`, przy `UPDATE_AVAILABLE` i dozwolonym trybie elastycznym Snackbar „Dostępna nowa wersja · Pobierz", po pobraniu „Gotowe · Uruchom ponownie" (`completeUpdate`). Wszystko w `try/catch`: poza Google Play (APK z GitHuba) nic się nie dzieje.
  Pliki: nowe `core/play/*`, `MainActivity.kt` lub `RailLogNavHost.kt`, `presentation/dutyform/*` (wywołanie po zapisie), `AppPreferences`, `libs.versions.toml`, `app/build.gradle.kts`, test `ReviewPromptPolicyTest.kt`.
  Gotowe: testy zielone. Sprawdź: S.

### Etap 6 — Gotowość do Google Play

- [x] **6.1 Wydanie** [Sonnet]
  `versionCode = 10`, `versionName = "3.0.0"`. Release: `isMinifyEnabled = true`, `isShrinkResources = true`. W `proguard-rules.pro` reguły dla klas `@Serializable` używanych w backupie JSON, dla Room (jeśli potrzebne), dla Glance/WorkManager/Play Services/Play Review i Update (zwykle wbudowane) i dla klas odpowiedzi Drive (5.3). Usuń `<uses-permission android.permission.VIBRATE>`, bo haptyka przez `performHapticFeedback` go nie wymaga. W `.github/workflows/build-apk.yml` dodaj `./gradlew bundleRelease` i upload AAB jako artefakt Actions (`raillog-release-aab`), bez zmiany publikowania APK.
  Pliki: `app/build.gradle.kts`, `app/proguard-rules.pro`, `AndroidManifest.xml`, `.github/workflows/build-apk.yml`.
  Gotowe: `assembleRelease` i `bundleRelease` przechodzą (bez podpisu lokalnie to OK), testy zielone, YAML poprawny. Sprawdź: `./gradlew assembleDebug testDebugUnitTest assembleRelease bundleRelease`.

- [x] **6.2 Polityka prywatności i teksty sklepu** [Sonnet]
  `docs/polityka-prywatnosci.md`: administrator NIVEMI (Mateusz Szerszeń), służby są zapisywane lokalnie, brak serwera RailLog, reklam i analityki. Funkcje sieciowe i ochronę danych opisz według rzeczywistego działania aplikacji: kopia na Dysku Google (zakres `drive.appdata`, plik trafia na konto Google użytkownika, autor nie ma do niego dostępu, odłączenie w Ustawieniach), plan .ics z linku (pobieranie HTTPS z podanego adresu i dopuszczonych przekierowań), Google Play (oceny i sprawdzanie aktualizacji obsługuje Google). Kalendarz: wydarzenia zapisywane do kalendarza wybranego przez użytkownika, który może je synchronizować według ustawień swojego konta. Kopia zapasowa Androida zależy od ustawień użytkownika, powiadomienia są lokalne, e-mail z sugestią wysyła sam użytkownik ze swojej poczty. Kontakt: kontakt@nivemi.pl, data wersji. `store/listing-pl.md`: tytuł „RailLog: dziennik maszynisty" (≤ 30 znaków), krótki opis (≤ 80), pełny opis (≤ 4000, sekcje z emoji, korzyści, funkcje, prywatność), słowa kluczowe ASO (maszynista, dziennik służb, nadgodziny, czas pracy, kolej, lokomotywa, plan służb, kilometry), wśród funkcji „licznik kilometrów z pamięcią tras (opcjonalnie)", „Co nowego w 3.0". `store/formularze.md`: odpowiedzi do Bezpieczeństwa danych na podstawie aktualnej dokumentacji Google i faktycznych przepływów w aplikacji (Dysk, ICS, kalendarz, kopia systemowa oraz SDK Play). Podaj typy danych, cele, opcjonalność, wyjątki dotyczące udostępniania, szyfrowanie transmisji oraz dostępne sposoby usunięcia danych, oceny treści (PEGI 3), kategoria Produktywność, grupa docelowa 18+, reklamy: nie.
  Pliki: `docs/polityka-prywatnosci.md`, `store/listing-pl.md`, `store/formularze.md`.
  Gotowe: limity znaków spełnione. Sprawdź: `python3 -c` liczące znaki tytułu i opisów (w raporcie).

- [x] **6.3 Grafika sklepu** [Sonnet, przegląd Opus]
  `design/store/make_store_assets.py` (Pillow): bierze wybrane PNG z `app/build/outputs/roborazzi/` (ciemny motyw: Start, Formularz, Historia, Statystyki, Kalendarz, Rok na torach, Kolekcja, Widżet jeśli jest zrzut) i tworzy `store/screenshots/0N_<nazwa>.png` 1080×2340: grafitowy gradient (#0A0E14 → #1A212E) z czerwoną poświatą, u góry hasło (Inter z `app/src/main/res/font/inter_variable.ttf`, biały, 2 linie), niżej zrzut w zaokrąglonej ramce z cieniem. Hasła po polsku, krótkie (np. „Służba zapisana w 20 sekund"). `store/feature_graphic.png` 1024×500: logo + „RailLog" + „Dziennik maszynisty". `store/icon_512.png` z nowej ikony (`design/raillog_icon_512.png` z 1.6).
  Pliki: `design/store/make_store_assets.py`, `store/*`.
  Gotowe: pliki mają dokładne wymiary (skrypt to wypisuje), Opus akceptuje wygląd. Sprawdź: `./gradlew recordRoborazziDebug && python3 design/store/make_store_assets.py`.

- [x] **6.4 README i porządki** [Sonnet]
  README: usuń opis „Podgląd pociągu na żywo" i akapit o kluczu PLK, dopisz nowe funkcje 3.0 (KABINA PRO, nowa ikona, kilometry odcinków z pamięcią tras, kopie na Dysku Google, kalendarz, raport PDF, plan z linku, zgłaszanie sugestii, widżet, przypomnienia, skróty, Rok na torach, kolekcja, udostępnianie). Linia „**Aktualna wersja: …**" zostaje nietknięta (używa jej CI). `THIRD_PARTY.md`: dopisz nowe biblioteki z licencjami, jeśli wymagają atrybucji.
  Pliki: `README.md`, `THIRD_PARTY.md`.
  Gotowe: brak wzmianek o PLK (`grep -i plk README.md` pusty). Sprawdź: S.

### Etap 7 — Kontrola przed publikacją (Opus z właścicielem)

- [x] **K.1 Pełny build i przegląd** [Opus]: `./gradlew assembleDebug testDebugUnitTest lintDebug assembleRelease bundleRelease recordRoborazziDebug` + przegląd kompletu zrzutów.
- [ ] **K.2 Test na telefonie** [właściciel]: za zgodą właściciela PR do `main` **bez scalania**, CI zbuduje podpisane APK jako artefakt. Instalacja **na istniejący RailLog 2.3.0**. Lista kontrolna: dane zostały, onboarding się nie pokazał, Start/Formularz/Historia/Statystyki/Kalendarz w obu motywach, swipe i cofanie, widżet, przypomnienie (test: plan z końcem służby za kilka minut), skróty z ikony, Rok na torach i udostępnienie karty, nowa ikona na ekranie głównym (też ikona tematyczna Android 13+), kilometry: włączenie w Ustawieniach, wpis trasy, ta sama trasa w drugą stronę podpowiada km, sumy dnia/miesiąca/ogółem, po wyłączeniu km znikają, a po ponownym włączeniu wracają, „Uzupełnij km w starych służbach" uzupełnia tylko puste odcinki, O aplikacji (logo z miętową kropką, „Zgłoś sugestię" otwiera e-mail do kontakt@nivemi.pl), wysłanie kopii na Dysk (prosto), połączenie z Dyskiem + „Zrób kopię teraz" + przywrócenie z Dysku, kalendarz (plan i służby widoczne w Google Calendar, usunięcie wydarzeń), plan z linku + odświeżenie, raport PDF miesiąca, wersja 3.0.0 w Ustawieniach. Uwagi jako D.x.
- [ ] **K.3 Instrukcja Google Play** [Opus → właściciel]: konto dewelopera (25 USD), utworzenie aplikacji `pl.raillog.app`, **Google Cloud dla Dysku** (projekt, włączenie Google Drive API, ekran zgody OAuth z nazwą RailLog, logo, linkiem do polityki prywatności i zakresem `drive.appdata`; klienci OAuth typu Android dla `pl.raillog.app` z SHA-1: klucza debug, klucza przesyłania `raillog-release.jks` i klucza Play App Signing; publikacja ekranu zgody, a do tego czasu dodanie testerów) — przed K.2, bo bez tego „Połącz z Dyskiem" nie zadziała, Play App Signing z obecnym keystore jako kluczem przesyłania, test zamknięty (≥ 12 testerów przez 14 dni, maszyniści jako beta), listing i grafiki z `store/`, formularze z `store/formularze.md`, URL polityki prywatności, wysłanie AAB z artefaktu CI. Scalenie do `main` po słowie „scal".

## Drobne zmiany po drodze

- [x] **D.1 Kilometry**. Domyślnie włączone przy braku zapisanego wyboru. Pole w formularzu jest na dole każdego odcinka.
- [x] **D.2 Start i Ustawienia**. Aktualna ikona aplikacji na obu ekranach. Karty kopii wyżej niż eksport CSV, z odstępem między kopią na Dysku a kopią plikową.
- [x] **D.3 Domyślny motyw**. RailLog używa ustawień motywu Androida, dopóki użytkownik nie wybierze trybu w aplikacji.
- [x] **D.4 Okienko rocznego podsumowania**. Wyłączone na Starcie. Podsumowanie roku pozostaje w Statystykach.
- [x] **D.5 Usuwanie wydarzeń RailLog**. Potwierdzenie usunięcia zdarzeń w Kalendarzu Androida, komunikat o wyniku i ochrona wydarzeń innych źródeł. Test w rzeczywistym Kalendarzu Google pozostaje w K.2.
- [x] **D.6a Plan ICS i kalendarz**. Plan pozostaje w RailLogu. Automatyczna synchronizacja nie dodaje już wydarzeń z planu. Wybór zakresu zapisanych służb pozostaje osobnym zadaniem.
