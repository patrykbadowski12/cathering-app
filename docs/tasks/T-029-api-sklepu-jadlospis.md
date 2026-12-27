# T-029 — API sklepu: jadłospis diety dla kaloryczności

**Status:** TODO · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-027 · **ADR:** 0012, 0015

## Cel
Klient pobiera jadłospis aktywnej diety na wybrany zakres dat, z kcal posiłków przeliczonymi na wybrany wariant.

## Czego się uczysz
- **Model odczytu dla sklepu:** ta sama domena, inna odpowiedź niż w panelu (przeskalowane kcal, bez danych wewnętrznych).
- **Odwołanie po slugu z innego modułu:** zamiana sluga na dietę przez publiczne `domain` modułu diet.

## Kontrakt (propozycja, do potwierdzenia na starcie)
- `GET /api/v1/shop/diets/{slug}/menu?from=&to=&kcal=` → `{ from, to, kcal, days: [{ date, meals: [{ type, name, kcal, vegetarian }] }] }`.
- Dni bez jadłospisu nie występują na liście; front pokazuje dla nich „Jadłospis wkrótce”.

## Decyzje na start
- Brak `kcal` w zapytaniu: najniższy aktywny wariant czy `400`.
- `kcal`, którego dieta nie ma (albo wariant nieaktywny): `400` z polem czy najniższy wariant.

## Kryteria akceptacji
- [ ] Endpoint jak wyżej, opisany w OpenAPI. Suma kcal każdego dnia równa kaloryczności wariantu.
- [ ] Dieta nieaktywna albo nieistniejąca → `404` (jak szczegóły diety w T-021).
- [ ] Zły zakres dat → `400` z polem; maksymalny zakres jak w T-028.
- [ ] Testy: slice i integracyjny (wpisany dzień → odczyt w sklepie dla dwóch wariantów).
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
