# T-041 — Login codes: request and verify

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-040 · **ADR:** 0016

## Cel
Domena jednorazowych kodów logowania i endpoint „wyślij kod” dla panelu. Samo logowanie (sesja) w T-042.

## Decyzje (2026-12-29)
- Kod: 6 cyfr, ważny 10 min, najwyżej 5 prób, nowy kod najwcześniej po minucie; w bazie tylko skrót.
- Odpowiedź na prośbę o kod jest taka sama bez względu na to, czy konto istnieje i czy jest aktywne.

## Kryteria akceptacji
- [ ] Endpoint prośby o kod opisany w OpenAPI; mail z kodem (Mailpit).
- [ ] Testy: wygaśnięcie, limit prób, odstęp między kodami, jednakowa odpowiedź.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
