# T-027 — Persystencja jadłospisu (migracja + JPA)

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** T-026 · **ADR:** 0003, 0010, 0015

## Cel
Dni jadłospisu zapisują się w PostgreSQL. Repozytorium umie zwrócić dni diety z zakresu dat jednym zapytaniem.

## Czego się uczysz
- **Kolekcja value objectów w JPA:** posiłki jako `@ElementCollection` czy encja podrzędna (jak warianty w T-019). Wybór i uzasadnienie przy review.
- **Odczyt zakresu bez N+1:** dni z posiłkami za tydzień w jednym albo dwóch zapytaniach.
- **Unikalność w bazie jako ostatnia linia obrony:** dwa równoległe zapisy tego samego dnia.

## Decyzje (2026-12-28)
- Posiłki jako `@ElementCollection` (tabela `menu_day_meals`, klucz: dzień + typ). Zmiana posiłków usuwa i wstawia je od nowa; brak zmian nie generuje żadnego zapisu.
- Zapis jak w `Diet`: odczyt po id, potem aktualizacja albo `insert` przez `saveAndFlush`. Drugi dzień dla tej samej diety i daty → `MenuDayAlreadyExistsException` (w T-028 → `409`).
- `AuditableEntity` skopiowana do `module-menu` z `TODO(T-009)`.

## Kryteria akceptacji
- [x] Migracja w `module-menu` (`V<data>__create_menu_days.sql`): tabela dni z unikalnością (tenant, dieta, data) i tabela posiłków z unikalnością (dzień, typ) oraz `CHECK` dla kcal i typu.
- [x] Adapter `MenuDayRepository`: zapis, odczyt dnia (tenant, dieta, data), odczyt zakresu dat (tenant, dieta, od, do) posortowany po dacie, usunięcie dnia.
- [x] Wyścig dwóch zapisów tego samego dnia kończy się błędem domenowym, a nie `500` (wzór z `DietSlugAlreadyTakenException`).
- [x] Odczyt zakresu nie robi zapytania per dzień (sprawdzone w teście albo logach SQL).
- [x] Test integracyjny z Testcontainers: zapis, nadpisanie posiłków, zakres dat, izolacja tenantów.
- [x] `./gradlew build` i CI zielone.

## Kotlin na rozmowę
**`equals` w kolekcjach: `List` a `Set`**
- `data class` daje `equals` po wartościach, a `List.equals` porównuje elementy po kolei, więc ta sama zawartość w innej kolejności daje `false`. `Set.equals` kolejności nie bierze pod uwagę.
- W `MenuDayEntity.updateFromDomain` porównujemy `toSet()`, bo Hibernate czyta posiłki z bazy w dowolnej kolejności, a domena je sortuje. Porównanie list za każdym razem stwierdzało „zmianę” i przepisywało posiłki.
- Druga pułapka z tego samego miejsca: kolekcja wczytana przez Hibernate to `PersistentBag`, którego `equals` porównuje referencje, a nie zawartość. Dlatego najpierw kopia (`toSet()`/`toList()`), potem porównanie.

**`data class` jako `@Embeddable`**
- Plugin `kotlin("plugin.jpa")` dodaje bezargumentowy konstruktor, którego wymaga JPA, a który w kodzie Kotlina nie istnieje. Hibernate ustawia potem pola przez refleksję, także te z `val`.
- Embeddable nie ma tożsamości, więc `equals` po wszystkich polach (z `data class`) jest tu poprawny. Dla encji z `@Id` byłby błędem: `equals` zmieniałby się razem z polami, a encja ginęłaby w `HashSet`.
