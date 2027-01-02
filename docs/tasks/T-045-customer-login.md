# T-045 — Customer login in the shop

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-042, T-044 · **ADR:** 0016

## Cel
Klient loguje się w sklepie kodem z maila; drugi obszar sesji obok panelu.

## Decyzje (2026-12-29)
- Te same kody i limity co w panelu; sesja klienta nie daje dostępu do `/api/v1/admin`, sesja panelu nie daje dostępu do konta klienta.

## Decyzje (2027-01-02)
- Jedna sesja naraz: zalogowanie w sklepie kończy sesję panelu w tej przeglądarce i odwrotnie (nowy identyfikator sesji, nowy principal).
- Nieaktywny klient, który prosi o kod, dostaje nowy link aktywacyjny (poprzedni przestaje działać); odpowiedź ta sama (202), te same limity. Dla zespołu nie – link zaproszonej osobie wysyła ponownie właściciel (T-048).
- Wspólna pula limitów na adres dla panelu i sklepu; kody osobne per typ konta (kod do panelu nie loguje do sklepu).
- Sesja wygasa po braku aktywności: klient 30 min, panel 2 h (zamiast 6 h z T-042); `catering.security.session.*`.
- Uogólnienie: `RequestLoginCodeUseCase` i `VerifyLoginCodeUseCase` przyjmują typ konta, `LoginAccounts` szuka konta po typie; w sesji `AccountPrincipal` (tenant, typ, id). `/api/v1/admin/**` wymaga konta zespołu, `/api/v1/shop/auth/me` i `/api/v1/shop/account/**` konta klienta; zły typ → 403.
- Endpointy sklepu: `POST /api/v1/shop/auth/login-codes`, `POST`/`DELETE /api/v1/shop/auth/session`, `GET /api/v1/shop/auth/me`.
- Testy napisane przed implementacją i zaakceptowane przed nią (nowy tryb pracy).
- Do zrobienia przed wdrożeniem (E7): zapisywać sesję jako JSON zamiast obiektu Javy, żeby zmiana klasy w sesji nie psuła zalogowanych użytkowników. Lokalnie bez migracji – bazę można wyczyścić.

## Kryteria akceptacji
- [x] Endpointy prośby o kod, logowania, „kim jestem” i wylogowania dla sklepu; opisane w OpenAPI.
- [x] Testy rozdzielenia obu obszarów.
- [x] `openapi.json` odświeżony; `./gradlew build` zielony.
- [ ] CI zielone.
