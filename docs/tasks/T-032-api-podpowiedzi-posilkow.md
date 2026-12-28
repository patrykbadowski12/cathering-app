# T-032 — API panelu: podpowiedzi nazw posiłków

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-028 · **ADR:** 0012, 0015

## Cel
Przy wpisywaniu posiłku w edytorze jadłospisu panel podpowiada nazwy wpisane już wcześniej w tym cateringu (np. „gulasz” → „Gulasz wołowy”, „Gulasz wieprzowy”), razem z ostatnio użytymi kcal i flagą „wegetariański”. Źródło to wyłącznie posiłki zapisane w jadłospisach, bez osobnego słownika do utrzymywania.

## Czego się uczysz
- **Zapytanie odczytowe obok agregatu:** podpowiedzi to projekcja danych (`DISTINCT`, grupowanie, sortowanie), a nie operacja na `MenuDay`, więc nie przechodzą przez agregat.
- **Wyszukiwanie tekstu w PostgreSQL:** `ILIKE` z ucieczką znaków `%` i `_`, limit wyników; kiedy warto `pg_trgm`.

## Kontrakt
- `GET /api/v1/admin/menu/meal-suggestions?q=&type=` → `[{ name, kcal, vegetarian }]`, najwyżej 10 pozycji.
- `q` wymagane, 2–200 znaków po przycięciu; `type` opcjonalny (posiłki tego typu wyżej na liście).

## Decyzje (2026-12-28)
- Zakres: posiłki ze wszystkich diet cateringu (ta sama kuchnia).
- Dopasowanie: „zawiera” (`ILIKE '%q%'`), bez względu na wielkość liter; `%`, `_` i `\` w `q` traktowane dosłownie. Polskie znaki rozróżniane (bez `unaccent`).
- Kolejność: nazwy użyte przy podanym `type` wyżej → częściej używane → ostatnio użyte → alfabetycznie. Nazwa, `kcal` i `vegetarian` z ostatniego użycia (najpóźniejsza data dnia).
- Zapytanie odczytowe w SQL (`JdbcClient`, port `MealSuggestions` w `application`), poza agregatem `MenuDay`.
- Bez indeksu `pg_trgm` na start; dodamy, gdy zapytanie zacznie być wolne.

## Kryteria akceptacji
- [x] Endpoint jak wyżej, opisany w OpenAPI; tylko posiłki własnego tenanta.
- [x] Ta sama nazwa (bez względu na wielkość liter) występuje na liście raz.
- [x] `q` krótsze niż 2 znaki → `400` z polem `q`; `%` i `_` w `q` traktowane dosłownie.
- [x] Testy: zapytanie na Postgresie (Testcontainers) i slice `@WebMvcTest`.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.

## Kotlin na rozmowę
- **Raw string (`"""`) i `trimIndent()`.** SQL w `JdbcMealSuggestions` to raw string: nie ma w nim sekwencji ucieczki, więc `ESCAPE '\'` to dosłownie jeden backslash (w zwykłym stringu trzeba by pisać `'\\'`). `trimIndent()` usuwa wspólne wcięcie linii, `trimMargin()` — wszystko do znacznika `|`. Interpolacja `$zmienna` działa w raw stringach normalnie (dosłowny dolar to `${'$'}`), dlatego parametry idą przez `:nazwa` w `JdbcClient`, a nie przez sklejanie tekstu (SQL injection).
- **`object :` — wyrażenie obiektowe (anonimowa implementacja interfejsu).** W `SuggestMealsUseCaseTest` port `MealSuggestions` jest zaimplementowany w miejscu, bez klasy i bez Mockito. Lambda zamknięta w `object` widzi zmienne z otoczenia (`calls`) i może je modyfikować — w Javie musiałyby być effectively final. Pytanie z rozmowy: czym różni się `object :` od `object Nazwa` (wyrażenie, nowa instancja przy każdym wykonaniu, vs deklaracja — singleton)?
- **Lambda z dwoma parametrami i `_`.** `query { resultSet, _ -> ... }` implementuje `RowMapper` (interfejs SAM z Javy) lambdą; nieużywany numer wiersza oznaczamy `_`, żeby kompilator i czytelnik wiedzieli, że pominięcie jest celowe.
