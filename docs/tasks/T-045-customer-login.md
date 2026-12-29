# T-045 — Customer login in the shop

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-042, T-044 · **ADR:** 0016

## Cel
Klient loguje się w sklepie kodem z maila; drugi obszar sesji obok panelu.

## Decyzje (2026-12-29)
- Te same kody i limity co w panelu; sesja klienta nie daje dostępu do `/api/v1/admin`, sesja panelu nie daje dostępu do konta klienta.

## Kryteria akceptacji
- [ ] Endpointy prośby o kod, logowania, „kim jestem” i wylogowania dla sklepu; opisane w OpenAPI.
- [ ] Testy rozdzielenia obu obszarów.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
