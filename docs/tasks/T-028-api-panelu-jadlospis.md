# T-028 — API panelu: jadłospis diety

**Status:** TODO · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-027 · **ADR:** 0009, 0012, 0015

## Cel
Właściciel przez `/api/v1/admin/diets/{dietId}/menu` odczytuje jadłospis na wybrany zakres dat oraz zapisuje i usuwa pojedyncze dni. Kontrakt jest w OpenAPI, więc z niego korzysta edytor w panelu (T-031).

## Czego się uczysz
- **`PUT` jako idempotentny zapis całego zasobu:** dzień pod adresem z datą (`/menu/{date}`) zamiast `POST` + id.
- **Daty w API:** `LocalDate` w ścieżce i parametrach, format ISO, walidacja zakresu (`from` ≤ `to`, maksymalna długość).
- **Komunikacja między modułami:** use case jadłospisu sprawdza dietę przez publiczne `domain` modułu diet.

## Kontrakt (propozycja, do potwierdzenia na starcie)
- `GET /api/v1/admin/diets/{dietId}/menu?from=&to=` → dni z posiłkami w kcal wpisanych przez właściciela (bez skalowania).
- `PUT /api/v1/admin/diets/{dietId}/menu/{date}` → body: lista posiłków; tworzy albo podmienia dzień; zwraca dzień.
- `DELETE /api/v1/admin/diets/{dietId}/menu/{date}` → `204`.

## Kryteria akceptacji
- [ ] Endpointy jak wyżej, opisane w OpenAPI razem z błędami.
- [ ] Dieta nieistniejąca albo innego tenanta → `404`. Dieta nieaktywna: jadłospis można edytować.
- [ ] Data z przeszłości przy `PUT`/`DELETE` → `400` z polem `date`. Zły zakres (`from` > `to`, za długi) → `400` z polem.
- [ ] Walidacja posiłków (pusta lista, powtórzony typ, kcal ≤ 0, pusta nazwa) → `400` z polami wskazującymi posiłek.
- [ ] Testy: slice `@WebMvcTest` i jeden integracyjny „zapisz dzień → nadpisz → odczytaj tydzień → usuń”.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
