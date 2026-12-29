# T-039 — Activation link

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-038 · **ADR:** 0016

## Cel
Konto aktywuje się linkiem z maila. Mechanizm posłuży też zaproszeniom do zespołu i rejestracji klientów.

## Decyzje (2026-12-29)
- Token losowy, ważny 48 h, jednorazowy; w bazie tylko skrót tokenu.
- Nowy link unieważnia poprzedni dla tego samego konta.

## Kryteria akceptacji
- [ ] Endpoint aktywacji opisany w OpenAPI; wygasły, użyty lub nieznany token → ten sam błąd.
- [ ] Mail z linkiem aktywacyjnym (Mailpit).
- [ ] Testy: aktywacja, wygaśnięcie, ponowne użycie, unieważnienie przez nowy link.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
