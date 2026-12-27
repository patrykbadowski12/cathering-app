# T-026 — Domena jadłospisu: moduł `module-menu` i agregat `MenuDay`

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-025 · **ADR:** 0005, 0013, 0015

## Cel
Jest nowy moduł `module-menu`. Jego domena pilnuje reguł dnia jadłospisu i umie przeliczyć posiłki na kaloryczność wariantu. Na razie bez bazy i API.

## Czego się uczysz
- **Nowy moduł w modularnym monolicie:** zależność od innego modułu tylko przez jego `domain` i sprawdzenie, że ArchUnit tego pilnuje.
- **Czas w domenie:** reguła „nie edytujemy przeszłości” z `Clock` zamiast `LocalDate.now()`, żeby dało się ją przetestować.
- **Zaokrąglanie z zachowaniem sumy:** skalowanie, w którym suma posiłków równa się dokładnie kaloryczności wariantu.

## Decyzje (2026-12-27)
- `DietId` przeniesiony do `shared-kernel` (`com.cateringplatform.shared.diet`). `module-menu` nie zależy od `module-diet`. Jak menu sprawdzi dietę (zależność od domeny diet czy port w menu z adapterem w `app`), rozstrzygamy na starcie T-028.
- „Dziś” liczy use case z `Clock` (strefa `Europe/Warsaw`) i przekazuje do domeny jako `LocalDate`. Domena nie zna zegara.

## Kryteria akceptacji
- [x] Moduł `module-menu` w `settings.gradle.kts`, zależny tylko od `shared-kernel`, podpięty w `app`. Pakiety `com.cateringplatform.menu.(domain|application|infrastructure|web)`.
- [x] `MenuDay`: id (UUIDv7), tenant, dieta, data, posiłki. Tworzenie i podmiana posiłków odrzucają daty wcześniejsze niż dziś.
- [x] `Meal` (value object): typ, nazwa (niepusta, maks. 200 znaków), kcal > 0, `vegetarian`. `MealType`: 5 stałych typów w kolejności dnia.
- [x] Niezmienniki dnia: co najmniej jeden posiłek, każdy typ najwyżej raz. Posiłki zawsze zwracane w kolejności typów.
- [x] `MenuDay.scaledTo(kcal)`: kcal posiłków proporcjonalnie do wariantu, suma równa `kcal` (metoda największych reszt), żaden posiłek z 0 kcal.
- [x] Port `MenuDayRepository` w domenie (implementacja w T-027).
- [x] Błędy domeny pasują do istniejącego mapowania na `ProblemDetail` z polami (wzór z `Diet`).
- [x] Testy jednostkowe domeny: niezmienniki, przeszłe daty, skalowanie (w tym przypadki z resztami i bardzo małe posiłki).
- [x] `DietId` w `shared-kernel`; `module-diet` korzysta z niego bez zmian w zachowaniu. ArchUnit (czyste `shared`) dalej zielony.
- [x] `./gradlew build` i CI zielone.

## Kotlin na rozmowę
**`data class` a niezmienniki (`Meal`)**
- Walidacja w bloku `init` działa przy każdym utworzeniu obiektu, także przez `copy()`, bo `copy` woła główny konstruktor. Dzięki temu `meal.withKcal(0)` nie przejdzie, a w domenie nie da się trzymać niepoprawnego posiłku.
- Czego `data class` nie pilnuje: konstruktor i `copy` są publiczne, a `equals`/`hashCode` liczone są tylko z właściwości konstruktora głównego. Właściwości z ciała klasy w nich nie biorą udziału.
- Pytanie z rozmów: jak ukryć `copy` albo konstruktor? Prywatny konstruktor `data class` daje ostrzeżenie, że `copy` go omija. Od Kotlina 2.0.20 `copy` ma tę samą widoczność co konstruktor (`@ConsistentCopyVisibility`).

**`enum class` i porządek (`MealType`)**
- Enum ma `ordinal` i implementuje `Comparable` według kolejności deklaracji, więc `sortedBy { it.type }` układa posiłki od śniadania do kolacji bez osobnego pola „kolejność”.
- Pułapka: zmiana kolejności stałych w kodzie zmienia sortowanie. W bazie zapisujemy więc nazwę (`EnumType.STRING`), a nie `ordinal`, bo dodanie typu w środku listy przesunęłoby zapisane liczby.
- `MealType.entries` (Kotlin 1.9+) zamiast `values()`: zwraca niezmienną listę tworzoną raz, a `values()` kopiuje tablicę przy każdym wywołaniu.
