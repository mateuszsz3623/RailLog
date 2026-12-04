# Strategia — RailLog (przegląd, konkurencja, kierunki)

> Spisane 2026-12-01 przy planie „KABINA PRO" (3.0). Aktualizować przy kolejnych dużych planach.

## Przegląd aplikacji (stan 2.3.0)

**Mocne strony**
- Prywatność: 100% offline, bez kont, reklam i trackerów.
- Szybki zapis: parser godzin (`600` → 06:00, przejście przez północ), chipy ostatnich tras i pojazdów, „Zapisz z planu" z pliku .ics.
- Semantyka kolei: odcinki ze stacjami, pociągami, serią i numerem pojazdu, „Karta szlaku" (stacje, pojazdy).
- Dane bezpieczne: kopia JSON z przywracaniem, auto-snapshot przed nadpisaniem, CSV pod polski Excel, szkic formularza.
- Spójna oprawa „KABINA": Inter + JetBrains Mono, bento-grid, ciemny motyw wiodący. Testy jednostkowe (15 plików).

**Słabości (adresuje plan 3.0)**
1. Niepełny schemat kolorów M3, przez co fioletowe tła dialogów i menu.
2. Brak stanów ładowania (migający pusty stan), Szczegóły z błędnym id wiszą.
3. Brak wykresów i godzin w miesiącu na Starcie.
4. Formularz: da się zapisać pustą służbę, błędy w `Toast`, brak podpowiedzi stacji i „jak ostatnio".
5. Brak cofania usunięcia i swipe, kalendarz bez dodawania w wybranym dniu.
6. Brak splash screena, przejść, widżetu, powiadomień i skrótów.
7. Dostępność (opisy ikon, role) i brak limitu szerokości na dużych ekranach.
8. Przestarzałe narzędzia i targetSdk 35 (Play wymaga 36 od 31.08.2026).
9. README opisuje usunięty podgląd PLK, zbędne uprawnienie VIBRATE.

## Przegląd podobnych aplikacji

| Aplikacja | Platforma / rynek | Co robi | Wniosek |
|---|---|---|---|
| Railroader Timebook | iOS, USA/Kanada | godziny służby, odpoczynki (FRA/TC), płace, PDF | nisza istnieje, ale tylko iOS i USA. Pomysły: płace, PDF |
| Train RunBuddy | iOS, Australia | dziennik zmian, kursów i przejazdów maszynisty | podobna idea, tylko iOS |
| WILSON (Menlo79), DiLoc\|Sync | iOS, Niemcy | aplikacje przewoźnika dla maszynisty (B2B) | wymagają pracodawcy, nie są prywatne |
| Shifter, Supershift, MyDuty, Shiftary, TeamShift | Android/iOS, globalnie | kalendarze zmian, płace, widżety, sync | standard: widżety, kalkulator płac. Brak semantyki kolei |
| RailLog „digital train passport" | iOS, Francja | kolekcja podróży pasażera (SNCF) | kolizja nazwy, w sklepie tytuł „RailLog: dziennik maszynisty" |
| Träwelling | web/Android, Niemcy, open source | check-iny przejazdów, statystyki, km | inspiracja: kolekcja, statystyki, udostępnianie |
| Polska | — | nie znaleziono dedykowanej aplikacji dla maszynistów | **luka**. Konkurencja to notes, Excel i systemy firmowe |

**Pozycjonowanie:** jedyny prywatny dziennik maszynisty po polsku. Zapis służby w 20 s, pojazdy i trasy, czas pracy, widżet i „Rok na torach" do pochwalenia się kolegom. Ładna jak top aplikacje, działa w tunelu bez zasięgu.

## Kierunki (roadmapa)

- **3.0 „KABINA PRO"** (plan w `.ai/plan.md`): oprawa premium, poprawki z przeglądu, widżet, przypomnienia, skróty, Rok na torach, kolekcja, karty do udostępniania, gotowość do Google Play (PL).
- **3.1 „PŁACA"**: zarobki (stawka godzinowa, dodatek nocny, niedziele i święta, nadgodziny 50%/100%, szacunek wypłaty), strażnik czasu pracy (odpoczynek dobowy 11 h i tygodniowy 35 h, norma okresu rozliczeniowego, ostrzeżenia). Najczęściej oczekiwana funkcja, wymaga zmiany bazy (wersja 6).
- **3.2**: raport PDF „karta miesiąca", cykliczna kopia do wybranego folderu (SAF), teksty do `strings.xml` i angielski (potem DE).
- **4.0**: decyzja o wersji Pro (np. płace i PDF w Pro), kafelek Wear OS, układ tabletowy, opcjonalna synchronizacja privacy-first (plik na Dysku).

## Wzrost

- Test zamknięty w Play (12 testerów przez 14 dni) z maszynistami jako beta i pierwsze opinie.
- Karty „Rok na torach" i „miesiąc" ze znakiem „RailLog · dziennik maszynisty" jako polecenia w grupach i na komunikatorach.
- Kanały: grupy maszynistów na Facebooku, związki zawodowe, szkoły maszynistów.
- ASO: maszynista, dziennik służb, nadgodziny, czas pracy, kolej, lokomotywa, plan służb.
- Mierniki: ocena ≥ 4,6, retencja D30, liczba służb na aktywnego użytkownika tygodniowo.

## Źródła (przegląd z 2026-12-01)

- Railroader Timebook: https://apps.apple.com/us/app/id6753621294
- Train RunBuddy: https://apps.apple.com/us/app/-/id6738111722
- WILSON: https://apps.apple.com/app/wilson/id1586518216 · DiLoc|Sync: https://mwm.ai/apps/dilocdynamicschedule/6747824698
- Shiftary: https://play.google.com/store/apps/details?id=app.shiftary · TeamShift: https://play.google.com/store/apps/details?id=com.teamshift.app · https://www.nextpit.de/die-besten-schichtplaner-apps-fuer-android
- RailLog (iOS, FR): https://apps.apple.com/app/raillog/id6744766909
- Target API: https://developer.android.com/google/play/requirements/target-sdk
- Test zamknięty 12/14: https://support.google.com/googleplay/android-developer/answer/14151465
