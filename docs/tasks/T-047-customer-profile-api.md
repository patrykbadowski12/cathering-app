# T-047 — Shop API: profile and household members

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-045 · **ADR:** 0016

## Cel
Zalogowany klient zmienia swoje dane i adres oraz zarządza osobami na koncie.

## Decyzje (2026-12-29)
- Dostęp wyłącznie do własnego konta; usunięcie konta przez klienta w E9.

## Kryteria akceptacji
- [ ] Endpointy: profil (odczyt, zmiana), osoby (lista, dodanie, zmiana imienia, usunięcie); opisane w OpenAPI.
- [ ] Testy: brak sesji → 401, ostatnia osoba, walidacja.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
