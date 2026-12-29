# T-042 — Panel login session and protected admin API

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-041 · **ADR:** 0016, 0012

## Cel
Logowanie kodem do panelu tworzy sesję; `/api/v1/admin/**` wymaga sesji konta panelu z tego samego tenanta.

## Decyzje (2026-12-29)
- Spring Security, sesja po stronie serwera w ciasteczku `HttpOnly` + CSRF; sesje w bazie (Spring Session JDBC).
- Tenant konta musi być równy tenantowi z żądania.

## Kryteria akceptacji
- [ ] Endpointy: logowanie kodem, „kim jestem”, wylogowanie; opisane w OpenAPI.
- [ ] `/api/v1/admin/**` bez sesji → 401, sesja innego tenanta → 403; sklep publiczny bez zmian.
- [ ] Testy: CSRF, wylogowanie, istniejące testy panelu działają z zalogowanym użytkownikiem.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
