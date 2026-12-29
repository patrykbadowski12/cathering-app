# T-048 — Admin API: team list and invitations

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-042 · **ADR:** 0016

## Cel
Właściciel widzi zespół i zaprasza nowe osoby mailem.

## Decyzje (2026-12-29)
- Zaproszenie = konto panelu w stanie „zaproszone” + link aktywacyjny; ponowne wysłanie unieważnia poprzedni link.
- Pracownik nie zarządza zespołem (403).

## Kryteria akceptacji
- [ ] Endpointy: lista zespołu, zaproszenie z rolą, ponowne wysłanie; opisane w OpenAPI.
- [ ] Testy: zaproszenie istniejącego e-maila, pracownik → 403.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
