# T-032 — API panelu: podpowiedzi nazw posiłków

**Status:** TODO · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-028 · **ADR:** 0012, 0015

## Cel
Przy wpisywaniu posiłku w edytorze jadłospisu panel podpowiada nazwy wpisane już wcześniej w tym cateringu (np. „gulasz” → „Gulasz wołowy”, „Gulasz wieprzowy”), razem z ostatnio użytymi kcal i flagą „wegetariański”. Źródło to wyłącznie posiłki zapisane w jadłospisach, bez osobnego słownika do utrzymywania.

## Czego się uczysz
- **Zapytanie odczytowe obok agregatu:** podpowiedzi to projekcja danych (`DISTINCT`, grupowanie, sortowanie), a nie operacja na `MenuDay`, więc nie przechodzą przez agregat.
- **Wyszukiwanie tekstu w PostgreSQL:** `ILIKE` z ucieczką znaków `%` i `_`, limit wyników; kiedy warto `pg_trgm`.

## Kontrakt (propozycja, do potwierdzenia na starcie)
- `GET /api/v1/admin/menu/meal-suggestions?q=&type=` → `[{ name, kcal, vegetarian }]`, najwyżej 10 pozycji.
- `q` wymagane, co najmniej 2 znaki po przycięciu; `type` opcjonalny (posiłki tego typu wyżej na liście).

## Decyzje na start
- Zakres: wszystkie diety cateringu (propozycja: tak, ta sama kuchnia) czy tylko bieżąca dieta.
- Kolejność: częstość użycia czy ostatnie użycie; `kcal` i `vegetarian` z ostatniego użycia nazwy.
- Typ posiłku: wszystkie typy, ten sam typ wyżej (propozycja) czy tylko ten sam typ.
- Porównanie nazw: bez względu na wielkość liter; „żurek” i „zurek” traktowane jako różne nazwy (bez `unaccent` na start).

## Kryteria akceptacji
- [ ] Endpoint jak wyżej, opisany w OpenAPI; tylko posiłki własnego tenanta.
- [ ] Ta sama nazwa (bez względu na wielkość liter) występuje na liście raz.
- [ ] `q` krótsze niż 2 znaki → `400` z polem `q`; `%` i `_` w `q` traktowane dosłownie.
- [ ] Testy: zapytanie na Postgresie (Testcontainers) i slice `@WebMvcTest`.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
