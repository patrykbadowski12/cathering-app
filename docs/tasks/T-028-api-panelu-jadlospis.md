# T-028 — API panelu: jadłospis diety

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-027 · **ADR:** 0009, 0012, 0015

## Cel
Właściciel przez `/api/v1/admin/diets/{dietId}/menu` odczytuje jadłospis na wybrany zakres dat oraz zapisuje i usuwa pojedyncze dni. Kontrakt jest w OpenAPI, więc z niego korzysta edytor w panelu (T-031).

## Czego się uczysz
- **`PUT` jako idempotentny zapis całego zasobu:** dzień pod adresem z datą (`/menu/{date}`) zamiast `POST` + id.
- **Daty w API:** `LocalDate` w ścieżce i parametrach, format ISO, walidacja zakresu (`from` ≤ `to`, maksymalna długość).
- **Komunikacja między modułami:** use case jadłospisu sprawdza dietę przez publiczne `domain` modułu diet.

## Kontrakt
- `GET /api/v1/admin/diets/{dietId}/menu?from=&to=` → dni z posiłkami w kcal wpisanych przez właściciela (bez skalowania).
- `PUT /api/v1/admin/diets/{dietId}/menu/{date}` → body: lista posiłków; tworzy albo podmienia dzień; zwraca dzień.
- `DELETE /api/v1/admin/diets/{dietId}/menu/{date}` → `204`.

## Decyzje (2026-12-27)
- `module-menu` zależy od `module-diet` i sprawdza dietę przez jego `domain` (`DietRepository`), zgodnie z ADR 0015. Ten sam dostęp przyda się w T-029 (warianty kaloryczne).
- `PUT` zwraca zawsze `200` z dniem (utworzenie i podmiana). `DELETE` dnia bez jadłospisu → `404`.
- `from` i `to` obowiązkowe, oba włącznie, najwyżej 31 dni (`MenuPeriod` w domenie, błąd na polu `to`).
- Kolejność błędów przy `PUT`/`DELETE`: dieta (`404`) → data z przeszłości (`400`, `date`) → brak dnia (`404`).
- „Dziś” z beana `Clock` w strefie Europe/Warsaw (`ClockConfig` w `app`).
- Równoległe utworzenie tego samego dnia (`MenuDayAlreadyExistsException`) → `409`.

## Kryteria akceptacji
- [x] Endpointy jak wyżej, opisane w OpenAPI razem z błędami.
- [x] Dieta nieistniejąca albo innego tenanta → `404`. Dieta nieaktywna: jadłospis można edytować.
- [x] Data z przeszłości przy `PUT`/`DELETE` → `400` z polem `date`. Zły zakres (`from` > `to`, za długi) → `400` z polem.
- [x] Walidacja posiłków (pusta lista, powtórzony typ, kcal ≤ 0, pusta nazwa) → `400` z polami wskazującymi posiłek.
- [x] Testy: slice `@WebMvcTest` i jeden integracyjny „zapisz dzień → nadpisz → odczytaj tydzień → usuń”.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.

## Kotlin na rozmowę
- **Nullable pola w DTO + `!!` po walidacji.** `MealRequest` ma `type: MealType?` itd., bo przy nie-nullowym typie brak pola w JSON wywaliłby się w deserializacji (Jackson + Kotlin) zamiast dojść do Bean Validation z czytelnym błędem `meals[1].kcal`. Po `@Valid` wiadomo, że nulli nie ma, więc `!!` w `toDomain()` jest bezpieczne. Pytanie z rozmowy: „kiedy `!!` jest uzasadnione?” — gdy niezmiennik gwarantuje coś, czego kompilator nie widzi.
- **`init` w `data class` jako walidacja (`MenuPeriod`, `Meal`).** Każda instancja, także z `copy()`, przechodzi przez konstruktor główny, więc nie da się zbudować niepoprawnego obiektu. Haczyk: jeśli konstruktor `data class` jest `private`/`internal`, wygenerowane `copy()` długo było publiczne i pozwalało tworzyć instancje z pominięciem tej widoczności. Od Kotlina 2.0.20 kompilator ostrzega, a `@ConsistentCopyVisibility` dopasowuje widoczność `copy()` do konstruktora.
- **Rozstrzyganie przeciążeń: metoda instancji vs `companion`.** `MenuDay` ma `ensureEditable(today)` na instancji i `ensureEditable(date, today)` w `companion`. Wewnątrz klasy wywołanie z dwoma argumentami trafia do `companion`, bo składowe obu zakresów są widoczne bez kwalifikatora i wybiera się je po sygnaturze. Z zewnątrz: `MenuDay.ensureEditable(date, today)` vs `day.ensureEditable(today)`.
