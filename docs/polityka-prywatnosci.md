# Polityka prywatności RailLog

**Wersja z 3 grudnia 2026 r.**

## Administrator i kontakt

Administratorem danych związanych z aplikacją RailLog jest Mateusz Szerszeń, prowadzący działalność pod nazwą NIVEMI. Kontakt w sprawach prywatności: [kontakt@nivemi.pl](mailto:kontakt@nivemi.pl).

## Jak działa aplikacja

RailLog służy do prowadzenia dziennika służb maszynisty. Nie wymaga konta RailLog, nie wyświetla reklam i nie używa własnego serwera ani własnej analityki. Wpisy służb i ustawienia są domyślnie przechowywane lokalnie na urządzeniu. Aplikacja nie wysyła ich do NIVEMI.

## Dane lokalne i kopie urządzenia

Wpisy mogą zawierać daty, godziny, trasę, numery pociągów i pojazdów, kilometry, nadgodziny oraz notatki. Ustawienia mogą obejmować m.in. motyw, przypomnienia, dane planu i konfigurację integracji. Aplikacja zapisuje też w preferencjach opcjonalną stawkę za kilometr, wybór wyświetlania szacowanych kwot oraz własne normy czasu pracy dla wybranych miesięcy. Dane pozostają na urządzeniu, dopóki użytkownik ich nie usunie, nie odinstaluje aplikacji lub nie użyje funkcji systemowej.

Android Auto Backup jest włączony. Reguły aplikacji obejmują bazę `raillog.db` wraz z plikami WAL/SHM oraz wszystkie preferencje aplikacji, w tym ustawienia stawki kilometrowej i własne normy czasu pracy. Dotyczy to kopii w chmurze Androida i przenoszenia danych na urządzenie. Dostępność, przechowywanie i usuwanie kopii zależą od ustawień oraz zasad usługi Google lub producenta urządzenia. Usunięcie wpisu z aplikacji nie gwarantuje natychmiastowego usunięcia istniejącej kopii systemowej.

## Funkcje, które mogą przekazywać dane poza urządzenie

### Pliki i ręczne udostępnianie

Użytkownik może wyeksportować kopię JSON, CSV lub raport PDF i zapisać ją albo przekazać wybranej aplikacji systemowej. RailLog udostępnia plik dopiero po działaniu użytkownika i przyznaje odbiorcy dostęp do wybranego pliku. Odbiorca może przechowywać i dalej przetwarzać plik zgodnie z własnymi zasadami. NIVEMI nie otrzymuje tych plików.

### Kopia ręczna i integracja z Dyskiem Google

Użytkownik może ręcznie przekazać przygotowany plik kopii JSON do aplikacji Dysk przez systemowy wybór udostępniania. W tym przypadku RailLog przekazuje tylko wybrany plik odbiorcy wskazanemu przez użytkownika.

Osobną funkcją jest opcjonalna integracja z Dyskiem Google. Po połączeniu konta Google RailLog używa autoryzacji OAuth do zakresu `drive.appdata`. Aplikacja wysyła własny plik JSON z zapisanymi służbami do ukrytego, prywatnego folderu danych aplikacji (`appDataFolder`). Przy przeglądaniu i odtwarzaniu kopii odczytuje listę oraz zawartość plików w tym folderze.

Kopie są tworzone ręcznie albo okresowo, jeśli użytkownik włączy harmonogram. Domyślnie harmonogram jest wyłączony. Po udanej kopii aplikacja zachowuje do 10 najnowszych plików RailLog i usuwa starsze przy kolejnych udanych operacjach utrzymania kopii. Odłączenie integracji zatrzymuje harmonogram i próbuje odwołać zgodę OAuth. Nie usuwa istniejących plików z Dysku. RailLog nie ma funkcji indywidualnego usuwania kopii. Aby usunąć ukryte dane RailLog z Dysku, użyj zarządzania ukrytymi danymi aplikacji na koncie Google: https://support.google.com/accounts/answer/6374270. Dane na Dysku podlegają zasadom Google.

### Kalendarz urządzenia

Za zgodą użytkownika RailLog odczytuje dostępne kalendarze i jednorazowo zapisuje wybrane, zapisane służby do wskazanego kalendarza. Użytkownik wybiera kalendarz, zakres dat i konkretne służby. Wydarzenia mogą zawierać terminy, trasę i szczegóły służby. Dostawca kalendarza przechowuje je i może synchronizować z powiązanym kontem według własnych ustawień. RailLog nie wysyła ich do własnego serwera. Późniejsze zmiany lub usunięcie służby w RailLog nie zmieniają wydarzenia. Funkcja usuwania wydarzeń RailLog usuwa oznaczone wydarzenia z wybranego kalendarza.

### Plan z adresu HTTPS i import ICS

Przy pobieraniu planu z linku aplikacja wykonuje żądanie HTTPS GET do adresu podanego przez użytkownika. Po zapisaniu linku aplikacja odświeża go automatycznie. Osobnego przełącznika harmonogramu nie ma. URL może zawierać sekret dostępowy, jeśli użytkownik umieści go w adresie. Odbiorca HTTPS widzi URL, treść żądania oraz adres IP źródła (IPv4 lub IPv6). Pośrednicy sieciowi zasadniczo widzą adresy IP i metadane połączenia. Pełny URL jest chroniony przez HTTPS. Logowanie i retencja po stronie odbiorcy zależą od jego dostawcy. RailLog nie wysyła w tym żądaniu zapisanych służb. Przekierowania są dozwolone wyłącznie do adresów HTTPS. Odłączenie linku usuwa go z ustawień aplikacji i zatrzymuje późniejsze odświeżenia. Nie usuwa logów dostawcy. Plik ICS można też zaimportować lokalnie z pliku.

### Pozostałe połączenia i komunikacja

Przypomnienia i powiadomienia są lokalne. Funkcja opinii przygotowuje wiadomość e-mail w domyślnej aplikacji pocztowej; użytkownik decyduje, czy ją wysłać i jakie dodatkowe informacje wpisać. Przygotowana wiadomość może zawierać wersję RailLog, wersję Androida, model urządzenia oraz treść wpisaną przez użytkownika. NIVEMI otrzymuje ją tylko po wysłaniu.

Google Play obsługuje opcjonalne okno oceny i automatyczne sprawdzanie aktualizacji dla instalacji z Google Play. Użytkownik może wpisać i wysłać tekst oceny. W zależności od ścieżki Google Play recenzja może być publiczna albo prywatna w teście zamkniętym; prywatną opinię z testu NIVEMI może zobaczyć w Play Console. Publiczną recenzję można zmienić lub usunąć na koncie Google/Google Play. Sprawdzanie aktualizacji może przekazywać Google metadane urządzenia, wersję aplikacji oraz informacje o zainstalowanych modułach/pakietach zasobów wymagane do ustalenia dostępności i oczekiwanego rozmiaru aktualizacji. Google deklaruje dla Updates szyfrowanie, brak przekazywania tych danych podmiotom trzecim i usunięcie po stałym okresie retencji. RailLog nie wysyła tych danych do NIVEMI.

## Odbiorcy i bezpieczeństwo

NIVEMI nie sprzedaje danych i nie udostępnia ich innym podmiotom do reklamy. Odbiorcami danych są Google (Dysk, Android i Google Play; w tym automatyczne sprawdzanie aktualizacji), dostawca wybranego kalendarza, serwer wskazany w adresie planu oraz aplikacja, której użytkownik przekazuje eksport. Każdy z tych dostawców działa według własnych warunków i polityki prywatności.

Jeśli użytkownik wyśle opinię lub zgłoszenie e-mailem, NIVEMI przetwarza otrzymane dane w celu obsługi korespondencji i rozwoju aplikacji. Podstawą jest uzasadniony interes administratora polegający na odpowiadaniu na zgłoszenia i ulepszaniu RailLog (art. 6 ust. 1 lit. f RODO). Dane korespondencji przechowujemy przez okres potrzebny do obsługi sprawy i ochrony przed roszczeniami, z uwzględnieniem wymogów prawa. Nie określamy z góry liczbowego terminu.

Połączenia z Dyskiem Google, Google Play i adresem planu są realizowane przez HTTPS. Pliki udostępniane innym aplikacjom otrzymują uprawnienie do odczytu konkretnego eksportu. Nie deklarujemy szyfrowania danych w plikach eksportu ani sposobu zabezpieczenia stosowanego przez zewnętrzne aplikacje i dostawców.

## Okres przechowywania i usuwanie

Wpisy i ustawienia lokalne pozostają na urządzeniu do czasu ich usunięcia przez użytkownika lub usunięcia danych aplikacji. Użytkownik może usuwać wpisy, plan, ustawienia integracji i wydarzenia RailLog odpowiednimi funkcjami aplikacji. Odinstalowanie lub wyczyszczenie danych aplikacji usuwa jej lokalne dane, z zastrzeżeniem kopii Androida i eksportów zapisanych poza aplikacją.

Kopie na Dysku podlegają limitowi 10 najnowszych plików. Odłączenie konta ich nie usuwa. Eksporty przekazane innym aplikacjom, wydarzenia synchronizowane przez dostawcę kalendarza, kopie Androida i logi serwera URL podlegają narzędziom oraz retencji odpowiednich dostawców. RailLog nie prowadzi kont użytkowników. Nie ma więc konta RailLog do zamknięcia ani centralnego zbioru służb do usunięcia.

## Prawa i pytania

W zakresie, w jakim przepisy o ochronie danych mają zastosowanie, możesz zwrócić się do administratora o dostęp do danych, ich sprostowanie, usunięcie lub ograniczenie przetwarzania, wnieść sprzeciw albo skargę do właściwego organu nadzorczego. Dane lokalne możesz też usunąć samodzielnie w aplikacji lub ustawieniach Androida. W sprawach związanych z NIVEMI napisz na [kontakt@nivemi.pl](mailto:kontakt@nivemi.pl).
