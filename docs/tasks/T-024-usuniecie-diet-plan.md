# T-024 — Usunięcie starego modelu `DietPlan`

**Status:** REVIEW · **Etap:** A / E1 · **Kto:** Ty · **Zależy od:** T-022, T-023 · **ADR:** 0014

## Cel
Po przejściu frontu na `/diets` w kodzie i bazie nie zostaje nic ze starego modelu `DietPlan`. To ostatni krok zmiany modelu *expand → migrate → contract*.

## Czego się uczysz
- **Kontrakcja po migracji:** usuwamy dopiero wtedy, gdy nikt już nie korzysta ze starego API. Jak byś to sprawdził na produkcji (logi, metryki wywołań), gdyby korzystali z niego też inni klienci?
- **Migracja usuwająca dane:** `DROP TABLE` jest nieodwracalny. Kiedy warto najpierw zrobić kopię albo zostawić tabelę na jedno wydanie dłużej?

## Kryteria akceptacji
- [ ] Usunięte: `DietPlan` (domena, wyjątki, repozytorium), encja i repozytorium JPA, use case'y, kontrolery `/diet-plans`, DTO i testy.
- [ ] Nowa migracja usuwa tabelę `diet_plans` (stara migracja zostaje bez zmian).
- [ ] OpenAPI odświeżone: w kontrakcie nie ma `/diet-plans`. Front po `api:generate` dalej się kompiluje.
- [ ] Słownik: `Diet` bez dopisku o `DietPlan`.
- [ ] `./gradlew check` i testy frontu zielone.

## Kotlin na rozmowę
Usuwanie kodu daje mało Kotlina, ale jeden temat pasuje tu idealnie: jak wycofywać API, gdy nie można go po prostu skasować (biblioteka, inne moduły, inni klienci).

**`@Deprecated` i jego poziomy**
- `@Deprecated("Use Diet", ReplaceWith("Diet"))`: IntelliJ podkreśla użycia i proponuje automatyczną zamianę (Alt+Enter), bo `ReplaceWith` podaje gotowe wyrażenie zastępcze.
- `level = DeprecationLevel.WARNING` (domyślny): ostrzeżenie kompilatora. `ERROR`: kod używający elementu przestaje się kompilować, ale element dalej istnieje w bajtkodzie, więc już skompilowane biblioteki działają. `HIDDEN`: elementu nie widać w kodzie źródłowym, a zostaje tylko dla zgodności binarnej.
- Typowa ścieżka w bibliotece: `WARNING` w jednym wydaniu, `ERROR` w kolejnym, `HIDDEN` albo usunięcie w następnym. To ten sam *expand → migrate → contract* co w E1, tylko na poziomie kodu, a nie API HTTP.
- Pytanie z rozmów: czym różni się zgodność źródłowa (*source compatibility*) od binarnej (*binary compatibility*)? Przykład: dodanie parametru z wartością domyślną nie psuje kodu źródłowego, ale zmienia sygnaturę w bajtkodzie. Stare skompilowane wywołania dostaną `NoSuchMethodError`, chyba że dodasz `@JvmOverloads` albo zostawisz starą sygnaturę.
