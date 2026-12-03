# Cookbook - planer posiłków i baza przepisów

Aplikacja na Androida napisana w Kotlinie i Jetpack Compose (Material 3). Korzysta z lokalnej bazy Room (tryb offline), a po zalogowaniu synchronizuje dane przez Firebase (Auth + Cloud Firestore).

**Autorzy:** Mateusz 95009, Dawid 95983  
**Temat:** Projekt 11 - Inteligentny planer posiłków i przepisów  
**Pełna dokumentacja:** [`DOKUMENTACJA.md`](DOKUMENTACJA.md)

## Co potrafi aplikacja

- Zarządzanie przepisami (dodawanie, edycja, usuwanie z potwierdzeniem, podgląd składników i kroków) z walidacją pól.
- Wyszukiwanie przepisów na bieżąco po nazwie, opisie i składnikach oraz filtrowanie po kategoriach, zakładkach (Wszystkie, Ulubione, Moje) i wybranych składnikach.
- Układanie jadłospisu na cały tydzień (Pn-Nd, 4 pory posiłków: Śniadanie, Obiad, Kolacja, Przekąska) z możliwością przełączania tygodni.
- Generowanie listy zakupów z pojedynczego przepisu albo z całego zaplanowanego tygodnia (z sumowaniem powtarzających się składników o tej samej jednostce), dopisywanie własnych pozycji, odznaczanie kupionych oraz wysyłanie listy przez systemowe udostępnianie Androida.
- Oznaczanie ulubionych przepisów, historia ostatnio przeglądanych potraw i zmiana motywu aplikacji (Systemowy, Jasny, Ciemny).
- Tryb gościa działający bez internetu oraz opcjonalne logowanie i synchronizacja danych między urządzeniami przez Firebase.

## Uruchomienie projektu

1. Sklonuj repozytorium:
```bash
git clone https://github.com/MateGie/Cookbook.git
```
2. Otwórz projekt w Android Studio (AGP `9.5.3`, Android SDK API `37`).
3. Sprawdź, czy w katalogu `app/` znajduje się plik `google-services.json`.
4. Zsynchronizuj Gradle i uruchom aplikację na emulatorze lub telefonie z Androidem 11+ (API 30+).

## Testy i budowanie APK

```bash
# Testy jednostkowe
./gradlew testDebugUnitTest

# Testy instrumentalne (Room + Compose UI, wymagają emulatora lub telefonu)
./gradlew connectedDebugAndroidTest

# Zbudowanie pliku APK (debug)
./gradlew assembleDebug
```