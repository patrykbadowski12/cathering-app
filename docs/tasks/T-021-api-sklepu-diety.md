# T-021 — API sklepu: aktywne diety i szczegóły po slugu

**Status:** REVIEW · **Etap:** A / E1 · **Kto:** Ty · **Zależy od:** T-019 · **ADR:** 0008, 0012, 0014

## Cel
Sklep przez `/api/v1/shop/diets` pokazuje klientowi tylko to, co właściciel włączył, a szczegóły diety są dostępne pod czytelnym adresem ze slugiem.

## Czego się uczysz
- **Różne DTO dla różnych odbiorców** (ADR 0012): sklep nie widzi nieaktywnych diet ani wariantów ani pól wewnętrznych.
- **Slug w URL-u** (ADR 0008): identyfikator dla ludzi i wyszukiwarek, ale klucz w bazie to dalej UUID.
- **Pole wyliczane w odpowiedzi** („cena od”): liczone w domenie, w use case'ie czy w mapperze DTO? Gdzie powinna leżeć taka logika?

## Kryteria akceptacji
- [ ] Lista: tylko aktywne diety, w każdej tylko aktywne warianty posortowane po kaloryczności, plus najniższa cena („od X zł”).
- [ ] Szczegóły po slugu: nazwa, opis, aktywne warianty z ceną. Nieaktywna lub nieistniejąca dieta → `404` jako `ProblemDetail`.
- [ ] Odpowiedzi nie zawierają `tenantId` ani stanu (w sklepie wszystko jest aktywne).
- [ ] Stare `/api/v1/shop/diet-plans` dalej działa (usuwamy je w T-024).
- [ ] OpenAPI odświeżone; testy slice + integracyjny (izolacja tenantów, ukrywanie nieaktywnych).

## Wskazówki
- Filtrowanie aktywnych: w zapytaniu do bazy czy w pamięci po załadowaniu agregatu? Przy kilkunastu dietach na tenanta oba działają. Uzasadnij wybór.
- Jadłospis w sklepie (T-016) wybiera dietę po id w adresie (`?dieta=<id>`). Po tym zadaniu przejdzie na slug; zrobię to w T-022.

## Kotlin na rozmowę
Do przeczytania przy review. Każdy temat dotyczy kodu z tego zadania.

**1. Właściwość z getterem czy funkcja** (`Diet.isVisibleInShop`, `activeVariants` vs `lowestActivePrice()`)
- `val x: T get() = ...` nie ma pola w obiekcie (*backing field*): wartość liczy się przy każdym odczycie. W bajtkodzie to zwykła metoda `getX()`.
- Konwencja z dokumentacji Kotlina: właściwość, gdy odczyt jest tani, nie ma efektów ubocznych, nie rzuca wyjątków i przy niezmienionym stanie daje ten sam wynik. W pozostałych przypadkach, albo gdy chcesz podkreślić, że coś jest **liczone**, wybierasz funkcję.
- Pułapka: `activeVariants` za każdym razem tworzy nową listę. W pętli lepiej odczytać ją raz do zmiennej lokalnej.

**2. `checkNotNull` vs `requireNotNull` vs `!!`** (`DietShopResponse.fromDomain`)
- `requireNotNull` rzuca `IllegalArgumentException`: zły argument, czyli wina wywołującego. `checkNotNull` rzuca `IllegalStateException`: zły stan, czyli złamany niezmiennik. `!!` rzuca `NullPointerException` bez komunikatu.
- „Cena od” może być `null` tylko wtedy, gdy aktywna dieta nie ma aktywnego wariantu, a tego zabrania domena. Dlatego `checkNotNull` z komunikatem: jeśli niezmiennik kiedyś pęknie, log powie dokładnie, co się stało.
- Wszystkie trzy mają kontrakt `returns() implies (x != null)`, więc po wywołaniu działa smart cast.

**3. `takeIf` + elvis** (`GetShopDietUseCase`)
- `find(...)?.takeIf { it.isVisibleInShop } ?: throw ...` łączy w jednym wyrażeniu „nie ma” i „jest, ale ukryta”, bo `takeIf` zwraca `null`, gdy warunek nie jest spełniony.
- `takeUnless` to odwrotność. Pytanie z rozmów: czym `takeIf` różni się od `let`? `takeIf` zwraca odbiorcę albo `null`, a `let` zwraca wynik lambdy.
