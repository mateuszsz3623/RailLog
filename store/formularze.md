# Google Play Console — robocze odpowiedzi dla AAB 3.0.0

To materiał roboczy do ręcznego wprowadzenia i weryfikacji w Play Console. Odpowiedzi wynikają z kodu aplikacji; deklaracje należy aktualizować wraz ze zmianami aplikacji i SDK.

## Informacje o aplikacji

- Wersja: **3.0.0 (versionCode 10)**
- Kategoria: **Produktywność**
- Docelowi odbiorcy: **18 lat i więcej**; nie kierować aplikacji do dzieci.
- Reklamy: **Nie**.
- Konto RailLog: **Nie**; aplikacja nie tworzy kont.
- URL polityki prywatności: `https://github.com/mateuszsz3623/RailLog/blob/main/docs/polityka-prywatnosci.md`
- Ten adres zwraca obecnie 404, ponieważ plik nie jest jeszcze na `main`. Po scaleniu wymagana jest kontrola, że adres jest publicznie dostępny, bez logowania, globalnie i prezentuje czytelną stronę. Nie zmieniaj adresu aplikacji.
- Link z publicznego commitu/gałęzi może tymczasowo służyć do formularza Play, jeśli anonimowy dostęp został sprawdzony. Nie traktuj GitHuba jako docelowej strony polityki dla produkcyjnej weryfikacji marki OAuth: Google wymaga strony aplikacji w zweryfikowanej domenie właściciela oraz polityki w tej samej domenie. To odrębna decyzja wdrożeniowa; obecne zadanie nie zmienia `AppLinks` ani hostingu.

## Klasyfikacja treści i IARC

W ankiecie IARC odpowiedz zgodnie z funkcjami aplikacji: narzędzie produktywności bez przemocy, treści seksualnych, hazardu, zakupów cyfrowych, czatu ani treści generowanych i udostępnianych publicznie. Oczekiwany wynik: **PEGI 3**. Potwierdź wynik ankiety Play Console; nie wpisuj samodzielnie oceny zamiast ankiety.

## Data safety — robocze odpowiedzi

**Czy aplikacja zbiera lub udostępnia typy danych użytkownika, które trzeba zadeklarować? Tak.** Zbieranie w rozumieniu Play obejmuje przekazywanie danych poza urządzenie, także do usług stron trzecich. Dotyczy to opcjonalnych kopii Drive, żądań pobrania planu na serwer wskazany przez użytkownika i usług Google Play. Zwykłe metadane sieciowe dostawcy, takie jak IP i logi serwera, ujawnij w polityce, ale nie przypisuj aplikacji niepotwierdzonych unikalnych identyfikatorów.

| Typ danych w formularzu | Czy zbierane | Obowiązkowość | Cel i odbiorca | Udostępnianie |
|---|---|---|---|---|
| Pliki i dokumenty — plik JSON kopii | Tak | Opcjonalne: użytkownik może utworzyć ręcznie; cykliczne po osobnym ustawieniu harmonogramu, domyślnie wyłączone | **Funkcjonalność aplikacji**: utworzenie i odtworzenie kopii; Google Drive API, folder `appDataFolder` | Tak. Transfer okresowy nie jest pojedynczym, bezpośrednim działaniem użytkownika. Nie stosować wyjątku prywatnej chmury bez dostępu aplikacji: RailLog wysyła, listuje, pobiera i usuwa własne kopie. |
| Inne treści użytkownika — treść wpisów w JSON (daty, godziny, trasy, numery pociągów i pojazdów, kilometry, nadgodziny, własny kod służby, notatki) | Tak, razem z JSON | Jak kopia JSON | **Funkcjonalność aplikacji**: kopia zapasowa i odtworzenie | Tak, jak powyżej; plik trafia do prywatnego `appDataFolder`, ale aplikacja ma do niego dostęp. Nie jest przetwarzany efemerycznie: kopia zostaje do usunięcia/retencji. |
| **Aktywność w aplikacji → Inne treści użytkownika** — URL planu ICS i zawartość żądania GET | Tak, przy pierwszym pobraniu i późniejszych odświeżeniach zapisanego adresu | Opcjonalne, ale po zapisaniu linku odświeżanie jest automatyczne; nie ma osobnego przełącznika harmonogramu | **Funkcjonalność aplikacji**: pobranie i odświeżenie planu; dostawca HTTPS wskazany przez użytkownika | Tak, konserwatywnie. Odbiorca HTTPS widzi URL (możliwy sekret) i żądanie; pośrednicy sieciowi zasadniczo widzą metadane połączenia, nie pełen URL. Retencja po stronie odbiorcy nie jest znana, więc nie zakładaj przetwarzania efemerycznego. |
| **Inne treści użytkownika** — ocena w gwiazdkach i opcjonalny tekst recenzji w Google Play | Tak, jeśli użytkownik zdecyduje się wysłać ocenę lub recenzję | Opcjonalne; użytkownik inicjuje ocenę i świadomie publikuje/zgłasza treść | **Funkcjonalność aplikacji**: ocena aplikacji; Google Play | Wyjątek user-initiated można zastosować: użytkownik świadomie decyduje o wysłaniu opinii. W ścieżce publicznej recenzja jest widoczna publicznie; w zamkniętym teście przekazywana prywatnie deweloperowi. Nie jest efemeryczna; użytkownik może usunąć recenzję z konta Google/Play. |
| **Informacje o aplikacji i wydajność → Inne dane o wydajności aplikacji** (przyjęte mapowanie): metadane urządzenia, wersja aplikacji, lista zainstalowanych modułów i pakietów zasobów | Tak, automatycznie dla instalacji Play, gdy sprawdzana jest aktualizacja | Funkcja uruchamia się automatycznie; instalacja aktualizacji wymaga działania użytkownika | **Funkcjonalność aplikacji**: ustalenie dostępności i oczekiwanego rozmiaru aktualizacji; Google Play | **Nie** dla udostępniania stronom trzecim według dokumentacji Google. Google deklaruje szyfrowanie i usunięcie po stałym okresie retencji. Dokumentacja nie opisuje mapowania tych metadanych do pól formularza; nie dodawaj niepotwierdzonych identyfikatorów ani etykiety diagnostycznej. Nie jest to przetwarzanie efemeryczne. |
| **Kalendarz → Wydarzenia w kalendarzu** — wydarzenia planu/służb zapisane w kalendarzu telefonu | Nie są przekazywane przez RailLog poza urządzenie; system kalendarza może synchronizować je według własnych ustawień | Opcjonalne; użytkownik wybiera kalendarz i zakres (plan, służby) | **Funkcjonalność aplikacji**: zapis lokalny do wybranego dostawcy kalendarza; synchronizacja zależy od dostawcy/konta | Nie wysyła ich RailLog do własnego serwera. Dostawca kalendarza może je synchronizować zgodnie ze swoimi zasadami. Nie przetwarzaj jako efemerycznych danych RailLog. |
| **Dane osobowe → Imię i nazwisko** — opcjonalne pole zapamiętywane do raportu PDF | Lokalnie; kopia systemowa obejmuje wszystkie SharedPreferences | Opcjonalne; użytkownik podaje je sam | **Funkcjonalność aplikacji**: podpis raportu PDF i odtworzenie ustawień; lokalnie oraz systemowa usługa Android/Google przy Auto Backup | Auto Backup jest oddzielne od transferu Drive. Ujawnij jako systemowy backup, jeśli formularz obejmuje przekazywanie przez system; nie zakładaj E2E dla wszystkich urządzeń. Nie przetwarzane efemerycznie. |
| Dane systemowe — baza Android Auto Backup: służby, plan służb i powiązane dane lokalne | Systemowa kopia obejmuje bazę `raillog.db`, WAL i SHM | Zależnie od ustawień kopii Androida/Google i urządzenia | **Funkcjonalność aplikacji**: odtworzenie danych po zmianie/utracie urządzenia; systemowa usługa Android/Google | Traktuj osobno od ręcznego/okresowego Drive. Aplikacja nie steruje momentem transferu. Nie powołuj się na E2E jako podstawę wyłączenia: nie wymuszono jej w regułach, a zachowanie zależy od wersji Androida. Nie przetwarzane efemerycznie. |
| Dane ustawień — wszystkie SharedPreferences, m.in. URL planu, ustawienia integracji, preferencje i imię/nazwisko raportu PDF | Systemowa kopia obejmuje wszystkie preferencje aplikacji | Zależnie od ustawień kopii Androida/Google i urządzenia | **Funkcjonalność aplikacji**: odtworzenie konfiguracji; systemowa usługa Android/Google | Jak wyżej; oddziel od eksportu. Nie przetwarzane efemerycznie. |

**Podsumowanie zbierania/udostępniania:** odpowiedz **Tak** ze względu na Drive, ICS, Google Play Review i Updates. Wyjątek dla transferu inicjowanego przez użytkownika i wyjątek prywatnej chmury są odrębnymi regułami. Ręczne udostępnienie konkretnego pliku oraz świadome wysłanie recenzji mogą spełniać user-initiated transfer; to nie obejmuje okresowych kopii Drive ani automatycznego odświeżania ICS. Dla harmonogramu Drive odpowiedz konserwatywnie, że dane są udostępniane: osobne włączenie harmonogramu jest świadomą konfiguracją, lecz sam transfer jest okresowy. FAQ o prywatnej chmurze nie stosuje się, bo RailLog REST API używa do wysyłania i odczytu danych. Dla Updates odpowiedz **Nie** przy udostępnianiu stronom trzecim zgodnie z deklaracją Google.

**Szyfrowanie:** zaznacz szyfrowanie w tranzycie dla połączeń aplikacji z Google Drive API i URL planu, ponieważ używają HTTPS/TLS. Dla Play Updates dokumentacja Google deklaruje szyfrowanie danych. Nie deklaruj szyfrowania lokalnej bazy, eksportów ani przesłanych kopii jako zaszyfrowanych przez RailLog. W przypadku Android Auto Backup nie zakładaj E2E: Android dokumentuje E2E dla urządzeń Android 9+ z blokadą ekranu, ale polityka aplikacji nie wymusza tego warunku; użytkownik może też mieć urządzenie/konfigurację bez takiej ochrony. Po przekazaniu eksportu zabezpieczenia zależą od odbiorcy.

**Usuwanie i retencja:** na pytanie o możliwość założenia konta odpowiedz **Nie**. Na osobne pytanie, czy użytkownik może złożyć żądanie usunięcia danych zbieranych przez aplikację, odpowiedz **Nie** — RailLog nie ma konta ani centralnej procedury żądania/usuwania po stronie NIVEMI. Opisz dostępne mechanizmy samodzielnego usunięcia: dane lokalne w aplikacji/ustawieniach Androida; systemowe kopie według narzędzi Google/producenta; Drive przez usunięcie ukrytych danych aplikacji w Google Drive (`https://support.google.com/accounts/answer/6374270`), bo aplikacja nie ma funkcji indywidualnego usuwania kopii. Odłączenie integracji próbuje odwołać OAuth i zatrzymuje harmonogram, ale nie usuwa istniejących plików. Limit 10 kopii to retencja, a nie funkcja żądania usunięcia. Recenzje Google Play użytkownik zmienia lub usuwa w Play; dane Updates Google usuwa po stałym okresie retencji. Odłączenie URL usuwa go z urządzenia, nie logi dostawcy.

## Bezpieczeństwo i źródła

- Google Play — definicje zbierania, udostępniania, prywatnej chmury, danych opcjonalnych i wyjątków: https://support.google.com/googleplay/android-developer/answer/10787469?hl=en
- Polityka prywatności i publiczny URL: https://support.google.com/googleplay/android-developer/answer/10144311?hl=en
- Google Drive `appDataFolder`: https://developers.google.com/workspace/drive/api/guides/appdata
- Google Play In-App Review, Data safety: https://developer.android.com/guide/playcore/in-app-review
- Google Play In-App Updates, Data safety: https://developer.android.com/guide/playcore/in-app-updates
- Google Play Data safety dla bibliotek Google Play Services: https://developers.google.com/android/guides/play-data-disclosure
- Android Auto Backup: https://developer.android.com/identity/data/autobackup
- Limity tekstów Google Play: https://support.google.com/googleplay/android-developer/answer/9859152
- Usuwanie ukrytych danych aplikacji Drive: https://support.google.com/accounts/answer/6374270
- Weryfikacja marki OAuth (wymóg strony w domenie właściciela): https://developers.google.com/identity/protocols/oauth2/production-readiness/brand-verification
- Zasady zgodności weryfikacji OAuth: https://developers.google.com/identity/verification/authentication-policy-compliance
