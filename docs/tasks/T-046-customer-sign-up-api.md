# T-046 — Shop API: customer sign-up

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-045 · **ADR:** 0016

## Cel
Klient zakłada konto w sklepie i aktywuje je linkiem. W E3 to samo wykona formularz zapytania.

## Decyzje (2026-12-29)
- Pola: imię i nazwisko, e-mail, telefon, zgoda na regulamin i politykę prywatności.
- Rejestracja na e-mail z istniejącym kontem: ta sama odpowiedź, a na adres idzie mail „masz już konto, zaloguj się”.

## Kryteria akceptacji
- [ ] Endpoint rejestracji opisany w OpenAPI; walidacja pól jako `ProblemDetail`.
- [ ] Testy: nowe konto, istniejący e-mail, aktywacja po rejestracji.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
