# T-020 — API panelu: zarządzanie dietami i wariantami

**Status:** DONE · **Etap:** A / E1 · **Kto:** Ty · **Zależy od:** T-019 · **ADR:** 0009, 0012, 0014

## Cel
Właściciel przez `/api/v1/admin/diets` tworzy diety z wariantami, edytuje je i włącza/wyłącza. Kontrakt jest opisany w OpenAPI, więc front (T-023) generuje z niego klienta.

## Czego się uczysz
- **Projektowanie REST dla agregatu:** zasób zagnieżdżony (`/diets/{id}/variants`) vs płaski; zmiana stanu jako `PATCH` pola vs osobna akcja (`POST /{id}/deactivate`). Zdecyduj i uzasadnij przy review.
- **Use case'y jako granica transakcji** (ADR 0009): jeden use case = jedna operacja właściciela.
- **Reguła wymagająca repozytorium:** unikalność sluga w obrębie tenanta sprawdza warstwa `application`, bo domena nie widzi innych diet. Co, jeśli dwa requesty wpadną naraz? Tu wraca ograniczenie w bazie z T-019.
- **Reprezentacja pieniędzy w JSON-ie:** grosze jako liczba całkowita czy kwota dziesiętna jako tekst. Front tylko formatuje to, co dostanie.

## Kryteria akceptacji
- [x] Endpointy panelu:
  - lista wszystkich diet tenanta (także nieaktywnych) z wariantami;
  - szczegóły diety;
  - utworzenie diety z dokładnie jednym, pierwszym wariantem (`201` + `Location`);
  - zmiana nazwy i opisu;
  - dodanie kolejnego wariantu (osobny endpoint) i zmiana ceny wariantu;
  - aktywacja/dezaktywacja diety i wariantu.
- [x] Slug zajęty w obrębie tenanta → zamiast błędu dostaje przyrostek (`keto`, `keto-2`), albo `409`/`400` z polem. Wybierz zachowanie i opisz je w OpenAPI.
- [x] Błędy jako `ProblemDetail` z polami (T-014): walidacja requestu i reguły domeny z T-018 (np. ostatni aktywny wariant).
- [x] `404` dla diety innego tenanta.
- [x] OpenAPI odświeżone (`openapi.json`), odpowiedzi błędów opisane.
- [x] Stare `/api/v1/admin/diet-plans` dalej działa (front przechodzi na nowe API w T-023, a stare usuwamy w T-024).
- [x] Testy: slice `@WebMvcTest` (wzór z T-011) i jeden test integracyjny ścieżki „utwórz → dezaktywuj wariant → odczytaj”.

## Wskazówki
- Najpierw rozpisz sobie kontrakt (ścieżki, requesty, odpowiedzi), zanim napiszesz kontroler. Daj mi go do przeglądu, bo front zależy od jego kształtu.
- Tworzenie przyjmuje jeden wariant (decyzja z 2026-10-20): `Diet.create` dostaje pierwszy wariant, kolejne idą przez `addVariant`, więc unikalność kcal sprawdza tylko `addVariant`. Zagnieżdżony obiekt wariantu w requeście wymaga `@Valid`, żeby jego pola były walidowane.
- Po zmianie API: `-Dopenapi.update=true`, a potem daj znać, żebym wygenerował klienta na froncie.

## Kontrakt (uzgodniony 2026-12-09)
Decyzje: zasoby zagnieżdżone, zmiana stanu przez akcje, zajęty slug → `409`, cena w groszach jako liczba całkowita.

Baza: `/api/v1/admin/diets`

| Metoda | Ścieżka | Body | Sukces | Błędy |
|---|---|---|---|---|
| GET | `/` | — | `200` `DietAdminResponse[]` | — |
| GET | `/{dietId}` | — | `200` `DietAdminResponse` | `404` |
| POST | `/` | `CreateDietRequest` | `201` + `Location: /api/v1/admin/diets/{dietId}` + `DietAdminResponse` | `400`, `409` |
| PUT | `/{dietId}` | `UpdateDietRequest` | `200` `DietAdminResponse` | `400`, `404` |
| POST | `/{dietId}/activate` | — | `200` `DietAdminResponse` | `400` (brak aktywnego wariantu), `404` |
| POST | `/{dietId}/deactivate` | — | `200` `DietAdminResponse` | `404` |
| POST | `/{dietId}/variants` | `AddVariantRequest` | `201` + `DietAdminResponse` | `400` (m.in. powtórzone kcal), `404` |
| PATCH | `/{dietId}/variants/{variantId}` | `ChangeVariantPriceRequest` | `200` `DietAdminResponse` | `400`, `404` |
| POST | `/{dietId}/variants/{variantId}/activate` | — | `200` `DietAdminResponse` | `404` |
| POST | `/{dietId}/variants/{variantId}/deactivate` | — | `200` `DietAdminResponse` | `400` (ostatni aktywny wariant), `404` |

```jsonc
// CreateDietRequest
{ "name": "Keto", "description": "…", "variant": { "kcal": 1500, "price": 5990 } }
// UpdateDietRequest
{ "name": "Keto Plus", "description": "…" }
// AddVariantRequest
{ "kcal": 2000, "price": 6990 }
// ChangeVariantPriceRequest
{ "price": 6490 }
// DietAdminResponse
{
  "id": "uuid", "name": "Keto", "slug": "keto", "description": "…", "state": "ACTIVE",
  "variants": [ { "id": "uuid", "kcal": 1500, "price": 5990, "state": "ACTIVE" } ]
}
```

- Każda operacja zmieniająca zwraca całą dietę, więc front podmienia stan z odpowiedzi bez dodatkowego GET.
- `price` to `int64` w groszach; opisz to w OpenAPI (`description`), bo z samej nazwy nie wynika.
- Warianty w odpowiedzi posortowane po `kcal`.
- Slug nie zmienia się przy zmianie nazwy (tak już działa domena), więc linki do sklepu są stabilne.
- `409` dla zajętego sluga: `ProblemDetail` z polem `name`, bo slug powstaje z nazwy i to nazwę użytkownik poprawia. Ten sam `409` także wtedy, gdy wyścig przejdzie przez `exists` i zatrzyma go constraint `uq_diets_tenant_id_slug`.
- `404` jednakowo dla nieistniejącej diety, diety innego tenanta i nieistniejącego wariantu.
- Brak `GET` pojedynczego wariantu, dlatego `POST /variants` nie zwraca `Location`.

## Kotlin na rozmowę
Do przeczytania przed kodowaniem lub w trakcie. Każdy temat dotyczy kodu, który tu napiszesz.

**1. Nullowalne pola w requeście, `!!` i adnotacje na zagnieżdżonym obiekcie**
- W `CreateDietPlanRequest` pola są `String?`/`Int?`, a kontroler robi `request.name!!`. Dlaczego nie `String`? Jackson (moduł Kotlina) tworzy obiekt przez konstruktor. Brak pola dla parametru non-null to wyjątek **przy deserializacji**, czyli przed Bean Validation, i klient dostaje ogólny błąd zamiast `ProblemDetail` z polem. Nullowalny typ przepuszcza `null` do walidacji, a `@NotNull` zwraca ładny błąd pola.
- Koszt: `!!` w kontrolerze. Na rozmowie: „`!!` to asercja, która rzuca NPE. Używam jej tylko tam, gdzie wcześniejszy krok (tu walidacja) gwarantuje wartość”. Alternatywy: metoda `toCommand()` na requeście, która mapuje raz w jednym miejscu, albo `requireNotNull(x) { "..." }` z czytelnym komunikatem.
- Zagnieżdżony wariant w requeście tworzenia potrzebuje `@Valid`, i to z właściwym **use-site targetem** (`@field:Valid`). Bez niego adnotacja może trafić na parametr konstruktora, a walidacja zagnieżdżonego obiektu po cichu się nie wykona. Sprawdź to testem.

**2. `sealed` i wyczerpujący `when`**
- Musisz zdecydować, co się dzieje przy zajętym slugu i przy naruszeniu reguł domeny. Masz dwie drogi: wyjątki mapowane w `@RestControllerAdvice` albo wynik use case'a jako `sealed interface` (np. utworzono / slug zajęty), obsługiwany w kontrolerze przez `when`.
- `when` na typie `sealed` jest **wyczerpujący**: dodasz nowy przypadek, a kompilator wskaże każde miejsce, które go nie obsługuje. Przy wyjątkach tego nie dostaniesz.
- Pytania z rozmów: `sealed class` vs `enum` (enum to stała pula instancji, `sealed` to stała pula **typów**, które mogą mieć różne pola); `sealed class` vs `sealed interface` (klasa może dziedziczyć tylko po jednej klasie, a interfejsów implementować wiele); dlaczego Kotlin nie ma checked exceptions i jak modelować błędy oczekiwane (wynik) vs nieoczekiwane (wyjątek).

**3. Funkcje rozszerzające do mapowania**
- Dotychczas mapujesz przez `companion object { fun fromDomain(...) }`. Alternatywa to `fun Diet.toAdminResponse()` w pakiecie `web`. Domena nic nie wie o DTO, a wywołanie czyta się jak metoda.
- Na rozmowie: funkcje rozszerzające są **rozwiązywane statycznie**, według zadeklarowanego typu zmiennej, a nie typu w runtime, więc nie są polimorficzne. Nie widzą elementów `private` klasy. Jeśli klasa ma metodę o tej samej sygnaturze, **wygrywa metoda klasy**. W bajtkodzie to statyczna metoda, która przyjmuje obiekt jako pierwszy parametr.
- Kiedy companion, a kiedy rozszerzenie: fabryka, która potrzebuje prywatnego konstruktora, idzie do companion; mapowanie między warstwami, w których jedna nie powinna znać drugiej, robisz rozszerzeniem.

Pytania próbne do tych tematów dostaniesz na życzenie po zrobieniu zadania.
