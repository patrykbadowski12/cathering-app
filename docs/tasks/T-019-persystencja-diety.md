# T-019 — Persystencja agregatu `Diet` (migracja + JPA)

**Status:** DONE · **Etap:** A / E1 · **Kto:** Ty · **Zależy od:** T-018 · **ADR:** 0003, 0010, 0014

## Cel
Agregat `Diet` z wariantami zapisuje się w PostgreSQL i wraca w całości. Baza sama pilnuje tego, co da się wyrazić ograniczeniami.

## Czego się uczysz
- **Zmiana modelu bez przestoju (*expand → migrate → contract*):** nowe tabele powstają obok `diet_plans`, front przechodzi na nowe API (T-022, T-023), a stara tabela znika dopiero w T-024. Nie edytujemy zastosowanej migracji, tylko dodajemy nowe. Zastanów się, co byś zrobił, gdyby w `diet_plans` były już dane produkcyjne.
- **Mapowanie agregatu z kolekcją w JPA:** `@OneToMany` z kaskadą i `orphanRemoval` vs osobne repozytorium wariantów. Problem N+1 przy liście diet i jak go uniknąć (`JOIN FETCH`, `@EntityGraph`, `@BatchSize`).
- **Ograniczenia w bazie jako druga linia obrony:** unikalność `(tenant_id, slug)` i `(diet_id, kcal)`, `CHECK` dla cen i kaloryczności.
- **Encja JPA ≠ model domeny:** mapowanie w obie strony (jak `DietPlanEntity`), szczególnie przy kolekcji.

## Kryteria akceptacji
- [x] Nowa migracja w `module-diet` (konwencja nazw z ADR 0010) tworzy `diets` i `diet_variants` (bez ruszania `diet_plans`) z kluczami, indeksami i ograniczeniami (unikalny slug per tenant, unikalna kaloryczność per dieta, ceny i kcal > 0, poprawne stany).
- [x] Kolumny audytu w obu tabelach (jak w `diet_plans`).
- [x] Port `DietRepository` w domenie i implementacja w `infrastructure`: zapis, odczyt po id i tenancie, odczyt po slugu i tenancie, lista diet tenanta, sprawdzenie zajętości sluga.
- [x] Zapis zmienionego agregatu (np. dodany wariant, zmieniona cena) aktualizuje wiersze, a nie duplikuje ich.
- [x] Testy z Testcontainers (jak T-007):
  - zapis i odczyt diety z wariantami;
  - izolacja tenantów;
  - naruszenie unikalności sluga lub kaloryczności kończy się błędem bazy;
  - lista diet nie robi zapytania na każdą dietę (licznik zapytań Hibernate, jak w `DietPlanRepositoryImplTest`).

## Wskazówki
- `ddl-auto: validate` złapie każdą rozbieżność między encją a migracją przy starcie testów. To Twój najszybszy sygnał.
- Przy `@OneToMany` zwróć uwagę, która strona jest właścicielem relacji i czy potrzebujesz relacji dwukierunkowej.
- Kotlin + JPA: kolekcja w encji musi być mutowalna (`MutableList`), nawet jeśli domena wystawia tylko `List`.

## Kotlin na rozmowę
Do przeczytania przed kodowaniem lub w trakcie. Każdy temat masz w tym zadaniu przed oczami.

**1. Klasy `final` domyślnie a JPA (pluginy kompilatora)**
- W Kotlinie klasy i metody są domyślnie `final`. Hibernate robi lazy loading przez proxy, czyli podklasę encji generowaną w runtime. Klasy `final` nie da się rozszerzyć, więc lazy dla relacji do-jednego (`@ManyToOne(fetch = LAZY)`) po cichu staje się eager (w logach jest tylko warning).
- `plugin.jpa` to w praktyce **no-arg**: dodaje syntetyczny konstruktor bez argumentów dla `@Entity`, `@Embeddable` i `@MappedSuperclass`, bo JPA tworzy obiekt przez refleksję. **Nie otwiera klas.**
- `plugin.spring` to **all-open** dla `@Component`, `@Transactional`, `@Configuration` i podobnych (proxy AOP), ale **nie** dla `@Entity`. Do encji dokłada się `allOpen { annotation("jakarta.persistence.Entity") ... }`.
- Sprawdź `module-diet/build.gradle.kts` i odpowiedz sobie: czy w tym projekcie encje są otwarte? Czy przy `@OneToMany` z `Diet` do wariantów ma to znaczenie? (Podpowiedź: kolekcję Hibernate opakowuje własną implementacją `PersistentBag`/`PersistentSet`, a nie proxy encji.)
- Dlaczego encja nie powinna być `data class`: `equals`/`hashCode` liczone ze wszystkich pól (także z leniwej kolekcji, więc wywołanie może odpalić zapytanie albo `LazyInitializationException`), `hashCode` zmienia się po nadaniu id (obiekt „ginie” w `HashSet`), `toString` chodzi po relacjach (rekurencja w relacji dwukierunkowej), a `copy()` omija invarianty.

**2. `List` vs `MutableList`, wariancja i backing property**
- `List<T>` w Kotlinie to **widok tylko do odczytu, nie kolekcja niemutowalna**. Pod spodem to zwykle `java.util.ArrayList`, a z Javy da się go zrzutować i zmodyfikować.
- `List<out E>` jest **kowariantna** (`List<Dog>` jest `List<Animal>`), a `MutableList<E>` **inwariantna**, bo przyjmuje `E` na wejściu (`add`). Na rozmowie pada: „co znaczą `in`/`out`” i „czym to się różni od `? extends`/`? super` w Javie”. Odpowiedź: declaration-site variance w Kotlinie vs use-site variance w Javie (PECS); Kotlin ma też use-site (projekcje typów).
- W `Diet` masz **backing property** (`_dietVariants` + publiczne `dietVariants`). Getter robi `toList()`, więc kopiuje listę **przy każdym odczycie**. Policz, ile kopii powstaje w `deactivateVariant`. Alternatywa: zwrócić `_dietVariants` jako `List` (bez kopii, ale da się zrzutować) albo opakować raz w niemodyfikowalny widok. To kompromis między bezpieczeństwem a kosztem, warto umieć go nazwać.
- Wskazówka do zadania („encja musi mieć `MutableList`”) wynika stąd, że Hibernate podmienia kolekcję na swoją i potrzebuje ją modyfikować.

**3. `internal`, `private constructor` i `value class`**
- `internal` = widoczne **w obrębie modułu Kotlina**, czyli kompilowanego razem zestawu plików (u nas: source set modułu Gradle), a **nie** w obrębie pakietu. Java nie ma odpowiednika; w bajtkodzie to `public` z „zmanglowaną” nazwą metody.
- `DietVariantAdminResponse` ma `private constructor`, a warstwa `infrastructure` musi odtworzyć wariant z bazy z istniejącym id i stanem. Skoro `infrastructure` leży w tym samym module Gradle co `domain`, które narzędzie widoczności z tej sekcji pozwala to zrobić bez otwierania konstruktora dla całego świata?
- `DietId` to `data class`, a `DietVariantId` i `Money` to `@JvmInline value class`. `value class` w runtime zwykle jest samą wartością (`UUID`, `Long`), bez obiektu-opakowania, ale **boxuje się**, gdy jest nullable, użyta jako typ generyczny (np. `List<Money>`) albo jako interfejs (`Comparable<Money>`). Funkcje przyjmujące `value class` mają zmanglowane nazwy, więc Java (i część refleksji: JPA, starsze wersje Jacksona) słabo je widzi. Dlatego encja trzyma surowe `UUID`/`Long`, a mapowanie na typy domenowe robisz sam.

Pytania próbne do tych tematów dostaniesz na życzenie po zrobieniu zadania.
