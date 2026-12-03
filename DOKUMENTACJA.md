# Dokumentacja projektu - Cookbook (Inteligentny planer posiłków i przepisów)

**Autorzy:** Mateusz 95009, Dawid 95983  
**Platforma:** Android (minSdk 30 / Android 11, targetSdk 37)  
**Repozytorium Git:** https://github.com/MateGie/Cookbook  

---

## 1. Opis projektu

Cookbook to aplikacja mobilna na Androida do gromadzenia przepisów kulinarnych, układania tygodniowego planu posiłków i tworzenia na jego podstawie listy zakupów. Aplikację zaprojektowaliśmy w trybie offline-first: głównym miejscem zapisu danych jest lokalna baza SQLite (Room), więc z wszystkich podstawowych funkcji da się korzystać bez dostępu do sieci, także w trybie gościa.

Po założeniu konta i zalogowaniu przez Firebase Authentication użytkownik może synchronizować swoje przepisy, plan posiłków i listę zakupów z chmurą Cloud Firestore. Przy porównywaniu wersji lokalnej i zdalnej wygrywa nowszy wpis według znacznika czasu `updatedAt`.

---

## 2. Wymagania

### 2.1. Wymagania funkcjonalne

| ID | Funkcjonalność | Sposób realizacji |
| :--- | :--- | :--- |
| RF-01 | Zarządzanie przepisami (CRUD) | Dodawanie, podgląd, edycja i usuwanie przepisów z oknem potwierdzenia (`RecipesScreen`, `RecipeDetailScreen`, `RecipeEditorScreen`). |
| RF-02 | Wyszukiwanie i filtrowanie | Wyszukiwarka działająca na żywo po tytule, opisie i składnikach; filtrowanie po kategoriach, zakładkach (Wszystkie / Ulubione / Moje) i po wybranych składnikach. |
| RF-03 | Walidacja danych | Sprawdzanie poprawności pól przed zapisem w `RecipeValidator`, `ShoppingItemValidator` oraz w formularzach logowania i rejestracji. |
| RF-04 | Planer posiłków | Widok tygodniowy (Pn-Nd) z podziałem na Śniadanie, Obiad, Kolację i Przekąskę, przełączaniem tygodni, czyszczeniem tygodnia oraz przypisywaniem przepisów z planera lub ze szczegółów przepisu. |
| RF-05 | Generowanie listy zakupów | Zbieranie składników z zaplanowanych posiłków w całym tygodniu albo z jednego przepisu i automatyczne sumowanie pozycji o tej samej nazwie i jednostce. |
| RF-06 | Lista zakupów i udostępnianie | Odznaczanie kupionych produktów (skreślenie i pasek postępu), dodawanie własnych pozycji, usuwanie pojedyncze lub zbiorcze oraz eksport listy przez `Intent.ACTION_SEND`. |
| RF-07 | Ulubione i historia | Przełączanie ulubionych na liście i w szczegółach przepisu, zapisywanie ostatnio otwieranych przepisów i ich podgląd w `ProfileScreen`. |
| RF-08 | Konta i synchronizacja w chmurze | Logowanie i rejestracja w Firebase Auth, tryb gościa oraz dwukierunkowa synchronizacja danych z Cloud Firestore. |
| RF-09 | Ustawienia aplikacji | Zapisywanie wybranego motywu (Systemowy / Jasny / Ciemny) oraz czasu ostatniej synchronizacji w `UserPreferences` (`SharedPreferences`). |
| RF-10 | Obsługa błędów | Wyświetlanie komunikatów przez `SnackbarHost` i karty błędów, tłumaczenie kodów błędów Firebase Auth na język polski oraz przechwytywanie wyjątków w strumieniach `Flow`. |

### 2.2. Wymagania niefunkcjonalne

- Interfejs zbudowany w Jetpack Compose (Material 3) z obsługą jasnego i ciemnego motywu (`Color.kt`, `Theme.kt`) oraz poprawnym zachowaniem przy wysuwaniu klawiatury ekranowej (`imePadding`, przewijane formularze).
- Stan ekranów trzymany w klasach `ViewModel` (`StateFlow`) i `rememberSaveable`, dzięki czemu obrót ekranu nie resetuje danych ani otwartych dialogów.
- Operacje bazodanowe (Room) i sieciowe (Firebase) wykonywane są poza wątkiem głównym przy użyciu Kotlin Coroutines i Flow.
- Przyciski ikonowe i elementy nawigacji mają ustawione opisy `contentDescription`, a podział kodu na warstwy ułatwia testowanie i dopisywanie kolejnych ekranów.

---

## 3. Architektura aplikacji

Kod podzieliliśmy zgodnie z MVVM i założeniami Clean Architecture na cztery główne pakiety:

- `ui` - ekrany w Jetpack Compose (rozbite na komponenty podpięte do ViewModelu i bezstanowe wersje `*Content` używane w testach UI), nawigacja (`CookbookNavHost`, `CookbookBottomBar`) oraz klasy `ViewModel`.
- `domain` - modele danych (`Recipe`, `Ingredient`, `MealPlan`, `ShoppingItem`, `RecipeHistoryEntry`, `AuthUser`, `ThemeMode`) oraz interfejsy repozytoriów.
- `data` - baza Room (`CookbookDatabase`, encje, DAO, konwertery, `SeedData`), `UserPreferences`, mappery oraz obsługa Firebase (`FirebaseAuthRepository`, `FirestoreSyncService`).
- `di` - kontener `AppContainer` tworzony w `CookbookApplication`, dostarczający zależności do fabryk ViewModeli.

```mermaid
flowchart TB
    subgraph UI["Warstwa UI (Jetpack Compose + Material 3)"]
        Screens["Ekrany: Login, Register, Recipes, RecipeDetail, RecipeEditor, MealPlanner, ShoppingList, Profile"]
        VMs["ViewModels (StateFlow UiState)"]
        Nav["CookbookNavHost + BottomBar"]
    end

    subgraph Domain["Warstwa Domain"]
        Models["Modele: Recipe, MealPlan, ShoppingItem, AuthUser, ThemeMode"]
        ReposIf["Interfejsy Repozytoriów"]
        Validators["Walidatory: RecipeValidator, ShoppingItemValidator"]
    end

    subgraph Data["Warstwa Data"]
        ReposImpl["Implementacje Repozytoriów + AppContainer (DI)"]
        RoomDB["Room SQLite (CookbookDatabase + 4 DAO)"]
        Prefs["UserPreferences (SharedPreferences)"]
        Firebase["Firebase Auth + Cloud Firestore (FirestoreSyncService)"]
    end

    Nav --> Screens
    Screens -->|zdarzenia użytkownika| VMs
    VMs -->|StateFlow| Screens
    VMs --> Validators
    VMs --> ReposIf
    ReposImpl -. implementuje .-> ReposIf
    ReposImpl --> RoomDB
    ReposImpl --> Prefs
    ReposImpl --> Firebase
    Firebase <-->|sync po updatedAt| RoomDB
```

---

## 4. Diagram przypadków użycia

```mermaid
flowchart LR
    Guest(["Użytkownik Gość"])
    User(["Użytkownik Zalogowany"])

    UC1["Przeglądanie, wyszukiwanie i filtrowanie przepisów"]
    UC2["Dodawanie, edycja i usuwanie przepisów (CRUD)"]
    UC3["Oznaczanie ulubionych i przeglądanie historii"]
    UC4["Planowanie posiłków na tydzień"]
    UC5["Generowanie, edycja i udostępnianie listy zakupów"]
    UC6["Zmiana motywu aplikacji"]
    UC7["Rejestracja i logowanie (Firebase Auth)"]
    UC8["Synchronizacja danych z chmurą (Firestore)"]

    Guest --> UC1
    Guest --> UC2
    Guest --> UC3
    Guest --> UC4
    Guest --> UC5
    Guest --> UC6
    Guest --> UC7

    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC4
    User --> UC5
    User --> UC6
    User --> UC8
```

---

## 5. Model danych i baza danych

### 5.1. Lokalna baza Room (`cookbook.db`, wersja 1)

Baza zawiera 4 tabele z kluczami obcymi i kaskadowym usuwaniem (`ON DELETE CASCADE`). W tabeli `meal_plans` nałożono unikalny indeks na parę `(date, mealType)`, a w `recipe_history` na kolumnę `recipeId`, żeby nie dublować wpisów. Listy składników i kroków przygotowania zapisujemy w kolumnach tekstowych przez własny `CookbookConverters`.

```mermaid
erDiagram
    RECIPES ||--o{ MEAL_PLANS : "przypisany do (CASCADE)"
    RECIPES ||--o| RECIPE_HISTORY : "ostatnio przeglądany (CASCADE)"
    RECIPES ||--o{ SHOPPING_ITEMS : "źródło składników (opcjonalne)"

    RECIPES {
        TEXT id PK
        TEXT title
        TEXT description
        TEXT category
        INTEGER prepTimeMinutes
        INTEGER servings
        TEXT difficulty
        TEXT ingredients "List<Ingredient> (TypeConverter)"
        TEXT instructions "List<String> (TypeConverter)"
        INTEGER isFavorite
        INTEGER isUserCreated
        INTEGER updatedAt
    }

    MEAL_PLANS {
        TEXT id PK
        TEXT date "YYYY-MM-DD (UNIQUE z mealType)"
        TEXT mealType "BREAKFAST|LUNCH|DINNER|SNACK"
        TEXT recipeId FK
        TEXT recipeTitle
        INTEGER updatedAt
    }

    SHOPPING_ITEMS {
        TEXT id PK
        TEXT name
        REAL amount
        TEXT unit
        INTEGER isPurchased
        TEXT recipeSourceId "nullable"
        INTEGER updatedAt
    }

    RECIPE_HISTORY {
        TEXT id PK
        TEXT recipeId FK "UNIQUE"
        TEXT recipeTitle
        TEXT category
        INTEGER viewedAt
    }
```

### 5.2. Kolekcje w Cloud Firestore

Dane każdego użytkownika trafiają pod jego własny identyfikator `uid` z Firebase Auth:

- `users/{uid}/recipes/{recipeId}`
- `users/{uid}/meal_plans/{mealPlanId}`
- `users/{uid}/shopping_items/{shoppingItemId}`

---

## 6. Bezpieczeństwo i kontrola dostępu

- Logowanie i sesje obsługuje Firebase Authentication, więc aplikacja nie zapisuje nigdzie haseł użytkowników.
- Dostęp do bazy Firestore jest ograniczony regułami bezpieczeństwa wyłącznie do zalogowanego właściciela dokumentów:
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```
- Wszystkie formularze walidują dane wejściowe przed zapisem do Room lub wysłaniem do Firebase.
- Ustawienia lokalne (`UserPreferences`) korzystają z `SharedPreferences` w trybie `Context.MODE_PRIVATE`.

---

## 7. Wykorzystane biblioteki i narzędzia

| Technologia / Biblioteka | Wersja | Zastosowanie |
| :--- | :--- | :--- |
| Kotlin | `2.2.10` | Język projektu |
| AGP / Gradle | `9.5.3` / `9.6.0` | Budowanie projektu |
| Jetpack Compose BOM + Material 3 | `2026.02.01` | Interfejs użytkownika |
| Material Icons Extended | `1.7.8` | Ikony w aplikacji |
| Navigation Compose | `2.8.8` | Nawigacja między 8 ekranami |
| Lifecycle ViewModel & Runtime Compose | `2.8.7` | ViewModel i `collectAsStateWithLifecycle()` |
| Kotlin Coroutines + Play Services | `1.10.1` | Korutyny, `Flow`, `StateFlow`, `await()` dla Firebase |
| Room (`runtime`, `ktx`, `compiler` KSP) | `2.8.5` | Lokalna baza danych SQLite |
| Firebase BoM (`auth`, `firestore`) | `33.10.0` | Uwierzytelnianie i baza w chmurze |
| JUnit 4 / Coroutines Test | `4.13.2` / `1.10.1` | Testy jednostkowe |
| Compose UI Test / Room Testing / Espresso | BOM / `2.8.5` / `3.7.0` | Testy instrumentalne |

---

## 8. Napotkane problemy i zastosowane rozwiązania

- **Serializacja list w Room:** zamiast rozbijać składniki i kroki przygotowania na dodatkowe tabele pośrednie (co skomplikowałoby zapytania i synchronizację), napisaliśmy `CookbookConverters` z escapowaniem separatorów i pokryliśmy go testami na znakach specjalnych.
- **Polski separator dziesiętny w formularzach:** na klawiaturach w Polsce użytkownik często wpisuje ilości z przecinkiem (np. `1,5 kg`). W `RecipeValidator` i `ShoppingItemValidator` dodaliśmy automatyczną zamianę przecinka na kropkę przed parsowaniem na `Double`.
- **Kolejność synchronizacji z Firestore:** tabela `meal_plans` ma klucz obcy do `recipes`. W `FirestoreSyncService` najpierw synchronizowane są przepisy, a dopiero później plan posiłków z dodatkowym sprawdzeniem, czy powiązany `recipeId` istnieje lokalnie w bazie.
- **Konflikty konfiguracji IDE w Git:** przy wspólnej pracy na różnych komputerach pliki z katalogu `.idea/` generowały zbędne różnice w ścieżkach SDK i Gradle, dlatego do commitów dodawaliśmy wyłącznie katalog `app/`, pliki konfiguracyjne Gradle oraz dokumentację.

---

## 9. Instrukcja instalacji i uruchomienia

### Uruchomienie z kodu źródłowego
1. Wymagane jest Android Studio obsługujące AGP `9.5.3` (Android SDK API 37) oraz emulator lub telefon z Androidem 11+ (API 30+).
2. Sklonuj repozytorium:
```bash
git clone https://github.com/MateGie/Cookbook.git
```
3. Otwórz projekt w Android Studio i poczekaj na synchronizację Gradle (plik `app/google-services.json` znajduje się już w repozytorium).
4. Uruchom aplikację przyciskiem **Run** albo zbuduj plik APK komendą `./gradlew assembleDebug`.

### Instalacja z pliku APK
1. Plik `app-debug.apk` (z folderu `app/build/outputs/apk/debug/`) skopiuj na telefon z Androidem 11+ albo przeciągnij na okno emulatora.
2. Zezwól na instalację z nieznanego źródła i otwórz aplikację **Cookbook**.

---

## 10. Przeprowadzone testy i wyniki

### 10.1. Testy jednostkowe (`./gradlew testDebugUnitTest`)

| Klasa testowa | Co sprawdza | Wynik |
| :--- | :--- | :--- |
| `CookbookConvertersTest` | Konwersja składników, kroków i enumów (w tym znaki specjalne) | Zaliczony |
| `SeedDataTest` | Unikalne ID przepisów startowych i pokrycie kategorii | Zaliczony |
| `EntityMappersTest` | Mapowanie między encjami Room a modelami domenowymi | Zaliczony |
| `RecipeRepositoryImplTest` | Seedowanie, CRUD przepisów, ulubione i historia | Zaliczony |
| `MealPlanRepositoryImplTest` | Zapisywanie/nadpisywanie slotów, zakresy dat, czyszczenie tygodnia | Zaliczony |
| `ShoppingListRepositoryImplTest` | Sumowanie duplikatów składników, walidacja ilości, czyszczenie | Zaliczony |
| `RecipeValidatorTest` | Walidacja pól przepisu i liczb z przecinkiem | Zaliczony |
| `ShoppingItemValidatorTest` | Walidacja nazwy, ilości i jednostki produktu | Zaliczony |
| `RecipesViewModelTest` | Wyszukiwarka, filtry zakładek/kategorii/składników, ulubione | Zaliczony |
| `RecipeDetailViewModelTest` | Zapis historii, dodawanie składników do zakupów, usuwanie | Zaliczony |
| `RecipeEditorViewModelTest` | Błędy walidacji, tworzenie i edycja przepisu | Zaliczony |
| `MealPlannerViewModelTest` | Tydzień Pn-Nd, zmiana tygodnia, generowanie listy zakupów | Zaliczony |
| `ShoppingListViewModelTest` | Dodawanie produktu, odznaczanie, postęp, format tekstu do udostępnienia | Zaliczony |
| `AuthViewModelTest` | Logowanie z synchronizacją i obsługa błędów rejestracji | Zaliczony |
| `ProfileViewModelTest` | Statystyki, ręczna synchronizacja, zmiana motywu, historia, wylogowanie | Zaliczony |

### 10.2. Testy instrumentalne (`./gradlew connectedDebugAndroidTest`)

Uruchomione na emulatorze `Pixel` z systemem Android 17 (API 37).

| Klasa testowa | Co sprawdza | Wynik |
| :--- | :--- | :--- |
| `CookbookDatabaseTest` | Kaskadowe usuwanie (`CASCADE`) w Room i sortowanie listy zakupów | Zaliczony |
| `AuthScreensTest` | Walidacja formularzy logowania i rejestracji oraz tryb gościa | Zaliczony |
| `RecipesFlowTest` | Wyszukiwanie, filtry, szczegóły z dialogiem usuwania i edytor | Zaliczony |
| `MealPlannerScreenTest` | Przypisywanie przepisu z BottomSheet, generowanie zakupów, usuwanie | Zaliczony |
| `ShoppingListScreenTest` | Stan pusty, odznaczanie, usuwanie, czyszczenie, udostępnianie i błędy | Zaliczony |
| `ProfileScreenTest` | Tryb gościa, synchronizacja po zalogowaniu, wybór motywu, historia | Zaliczony |

Wszystkie testy jednostkowe i instrumentalne zakończyły się wynikiem `BUILD SUCCESSFUL`.

---

## 11. Zrzuty ekranu

<p>
  <img src="docs/screenshots/01_login.png" width="260" alt="Ekran logowania" />
  <img src="docs/screenshots/02_recipes.png" width="260" alt="Lista przepisów" />
</p>

*Rys. 1. Ekran logowania (`LoginScreen`) oraz lista przepisów z wyszukiwarką i filtrami (`RecipesScreen`).*

<p>
  <img src="docs/screenshots/03_detail.png" width="260" alt="Szczegóły przepisu" />
  <img src="docs/screenshots/04_planner.png" width="260" alt="Planer posiłków" />
</p>

*Rys. 2. Szczegóły przepisu (`RecipeDetailScreen`) oraz tygodniowy planer posiłków (`MealPlannerScreen`).*

<p>
  <img src="docs/screenshots/05_shopping.png" width="260" alt="Lista zakupów" />
  <img src="docs/screenshots/06_profile.png" width="260" alt="Profil i historia" />
</p>

*Rys. 3. Lista zakupów z paskiem postępu (`ShoppingListScreen`) oraz profil z synchronizacją Firebase, motywem i historią (`ProfileScreen`).*
