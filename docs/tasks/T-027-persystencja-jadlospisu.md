# T-027 — Persystencja jadłospisu (migracja + JPA)

**Status:** TODO · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-026 · **ADR:** 0003, 0010, 0015

## Cel
Dni jadłospisu zapisują się w PostgreSQL. Repozytorium umie zwrócić dni diety z zakresu dat jednym zapytaniem.

## Czego się uczysz
- **Kolekcja value objectów w JPA:** posiłki jako `@ElementCollection` czy encja podrzędna (jak warianty w T-019). Wybór i uzasadnienie przy review.
- **Odczyt zakresu bez N+1:** dni z posiłkami za tydzień w jednym albo dwóch zapytaniach.
- **Unikalność w bazie jako ostatnia linia obrony:** dwa równoległe zapisy tego samego dnia.

## Decyzje na start
- Mapowanie posiłków: `@ElementCollection` vs encja.
- Zapis dnia: upsert w repozytorium (znajdź albo utwórz) czy osobne `insert`/`update` jak w `Diet`.

## Kryteria akceptacji
- [ ] Migracja w `module-menu` (`V<data>__create_menu_days.sql`): tabela dni z unikalnością (tenant, dieta, data) i tabela posiłków z unikalnością (dzień, typ) oraz `CHECK` dla kcal i typu.
- [ ] Adapter `MenuDayRepository`: zapis, odczyt dnia (tenant, dieta, data), odczyt zakresu dat (tenant, dieta, od, do) posortowany po dacie, usunięcie dnia.
- [ ] Wyścig dwóch zapisów tego samego dnia kończy się błędem domenowym, a nie `500` (wzór z `DietSlugAlreadyTakenException`).
- [ ] Odczyt zakresu nie robi zapytania per dzień (sprawdzone w teście albo logach SQL).
- [ ] Test integracyjny z Testcontainers: zapis, nadpisanie posiłków, zakres dat, izolacja tenantów.
- [ ] `./gradlew build` i CI zielone.
