# T-044 — Customer account with household members

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-039 · **ADR:** 0016

## Cel
Konto klienta w `module-account`: dane kontaktowe, adres dostawy i osoby (domownicy). Bez endpointów.

## Decyzje (2026-12-29)
- Konto klienta: tenant, e-mail (unikalny w tenancie), imię i nazwisko, telefon, adres dostawy (opcjonalny), status nieaktywne / aktywne.
- Osoby: tylko imię; domyślnie jedna – właściciel konta; nie można usunąć ostatniej.
- Osobna tabela od kont panelu (ten sam e-mail może mieć oba konta).

## Kryteria akceptacji
- [ ] Agregat i migracje; testy reguł (ostatnia osoba, unikalność e-maila) i repozytorium na Postgresie.
- [ ] `./gradlew build` i CI zielone.
