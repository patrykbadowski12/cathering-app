# T-029 — API sklepu: jadłospis diety dla kaloryczności

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-027 · **ADR:** 0012, 0015

## Cel
Klient pobiera jadłospis aktywnej diety na wybrany zakres dat, z kcal posiłków przeliczonymi na wybrany wariant.

## Czego się uczysz
- **Model odczytu dla sklepu:** ta sama domena, inna odpowiedź niż w panelu (przeskalowane kcal, bez danych wewnętrznych).
- **Odwołanie po slugu z innego modułu:** zamiana sluga na dietę przez publiczne `domain` modułu diet.

## Kontrakt
- `GET /api/v1/shop/diets/{slug}/menu?from=&to=&kcal=` → `{ from, to, kcal, days: [{ date, meals: [{ type, name, kcal, vegetarian }] }] }`.
- Dni bez jadłospisu nie występują na liście; front pokazuje dla nich „Jadłospis wkrótce”.

## Decyzje (2026-12-27)
Zasada: bez cichych podmian, tylko jawne wybory.
- `kcal` opcjonalne: bez niego najniższy aktywny wariant; odpowiedź zawsze zwraca użyte `kcal`.
- `kcal`, którego dieta nie ma albo wariant nieaktywny → `400` z polem `kcal` (`UnavailableKcalException`), bez podmiany na inny wariant.
- Zakres jak w panelu (`MenuPeriod`, oba włącznie, najwyżej 31 dni, błąd na polu `to`); przeszłe dni dostępne, bo sklep pokazuje tydzień od poniedziałku.
- Dzień w odpowiedzi bez `totalKcal`, bo zawsze równa się `kcal`.

## Kryteria akceptacji
- [x] Endpoint jak wyżej, opisany w OpenAPI. Suma kcal każdego dnia równa kaloryczności wariantu.
- [x] Dieta nieaktywna albo nieistniejąca → `404` (jak szczegóły diety w T-021).
- [x] Zły zakres dat → `400` z polem; maksymalny zakres jak w T-028.
- [x] Testy: slice i integracyjny (wpisany dzień → odczyt w sklepie dla dwóch wariantów).
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.

## Kotlin na rozmowę
- **`?.takeIf { }` `?:` `throw`.** `findBySlugAndTenantId(...)?.takeIf { it.isVisibleInShop } ?: throw ...` zamienia „nie ma” i „jest, ale niewidoczna” w jeden przypadek. `takeIf` zwraca obiekt albo `null`, a `?:` z `throw` działa, bo `throw` jest wyrażeniem typu `Nothing` — podtypem każdego typu, więc całe wyrażenie ma typ `Diet` (nie `Diet?`).
- **`checkNotNull` / `require` / `check`.** `require` — zły argument (`IllegalArgumentException`), `check` / `checkNotNull` — złamany niezmiennik stanu (`IllegalStateException`). W `chooseKcal` aktywna dieta bez aktywnego wariantu to błąd programu, nie użytkownika, więc `checkNotNull`, a nie `400`. Kontrakt `checkNotNull` mówi kompilatorowi, że wynik nie jest `null` (smart cast).
- **Nullable parametr zamiast wartości domyślnej.** `kcal: Int?` w kontrolerze i use case'ie oznacza „nie podano”, a decyzję, co wtedy, podejmuje use case. Wartość domyślna w sygnaturze (`kcal: Int = 1500`) ukryłaby regułę biznesową w warstwie web.
