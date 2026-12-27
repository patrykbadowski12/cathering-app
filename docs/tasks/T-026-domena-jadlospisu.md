# T-026 — Domena jadłospisu: moduł `module-menu` i agregat `MenuDay`

**Status:** TODO · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-025 · **ADR:** 0005, 0013, 0015

## Cel
Jest nowy moduł `module-menu`. Jego domena pilnuje reguł dnia jadłospisu i umie przeliczyć posiłki na kaloryczność wariantu. Na razie bez bazy i API.

## Czego się uczysz
- **Nowy moduł w modularnym monolicie:** zależność od innego modułu tylko przez jego `domain` i sprawdzenie, że ArchUnit tego pilnuje.
- **Czas w domenie:** reguła „nie edytujemy przeszłości” z `Clock` zamiast `LocalDate.now()`, żeby dało się ją przetestować.
- **Zaokrąglanie z zachowaniem sumy:** skalowanie, w którym suma posiłków równa się dokładnie kaloryczności wariantu.

## Decyzje na start (przedstawię opcje z rekomendacją)
- Skąd `module-menu` bierze `DietId`: import z `module-diet` domain czy przeniesienie `DietId` do `shared-kernel`.
- Czy „dziś” przekazuje do domeny use case (parametr `today: LocalDate`), czy domena dostaje `Clock`.

## Kryteria akceptacji
- [ ] Moduł `module-menu` w `settings.gradle.kts`, zależny od `shared-kernel` i `module-diet`, podpięty w `app`. Pakiety `com.cateringplatform.menu.(domain|application|infrastructure|web)`.
- [ ] `MenuDay`: id (UUIDv7), tenant, dieta, data, posiłki. Tworzenie i podmiana posiłków odrzucają daty wcześniejsze niż dziś.
- [ ] `Meal` (value object): typ, nazwa (niepusta, maks. 200 znaków), kcal > 0, `vegetarian`. `MealType`: 5 stałych typów w kolejności dnia.
- [ ] Niezmienniki dnia: co najmniej jeden posiłek, każdy typ najwyżej raz. Posiłki zawsze zwracane w kolejności typów.
- [ ] `MenuDay.scaledTo(kcal)`: kcal posiłków proporcjonalnie do wariantu, suma równa `kcal` (metoda największych reszt), żaden posiłek z 0 kcal.
- [ ] Port `MenuDayRepository` w domenie (implementacja w T-027).
- [ ] Błędy domeny pasują do istniejącego mapowania na `ProblemDetail` z polami (wzór z `Diet`).
- [ ] Testy jednostkowe domeny: niezmienniki, przeszłe daty, skalowanie (w tym przypadki z resztami i bardzo małe posiłki).
- [ ] ArchUnit: test lub sprawdzenie, że `module-menu` nie sięga do `application`/`infrastructure`/`web` modułu diet.
- [ ] `./gradlew build` i CI zielone.
