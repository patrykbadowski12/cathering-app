# T-044 — Customer account with household members

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-039 · **ADR:** 0016

## Cel
Konto klienta w `module-account`: dane kontaktowe, adres dostawy i osoby (domownicy). Bez endpointów.

## Decyzje (2026-12-29)
- Konto klienta: tenant, e-mail (unikalny w tenancie), imię i nazwisko, telefon, adres dostawy (opcjonalny), status nieaktywne / aktywne.
- Osoby: tylko imię; domyślnie jedna – właściciel konta; nie można usunąć ostatniej.
- Osobna tabela od kont panelu (ten sam e-mail może mieć oba konta).

## Decyzje (2027-01-02)
- Adres tylko domowy, jeden na konto, opcjonalny: ulica, numer domu, numer lokalu (opcjonalny), kod pocztowy w formacie `00-000` (przyjmujemy też `00000`), miasto, informacje dla kierowcy (jedno pole, opcjonalne).
- Telefon wymagany, również zagraniczny (np. klienci z Ukrainy): opcjonalny `+` i 9–15 cyfr; spacje i myślniki przy wpisywaniu dozwolone. Zapis z kierunkowym (`+48600100200`); numer bez `+` musi mieć 9 cyfr i jest traktowany jako polski.
- Imię i nazwisko w jednym polu.
- Domownicy to „dla kogo jest pudełko”, niezależnie od tego, czy właściciel konta je. Pierwszy domownik dostaje imię właściciela konta (pierwsze słowo), można go przemianować; ostatniego nie można usunąć.
- Alergie i preferencje pomijamy (dane o zdrowiu – szczególna kategoria w RODO).
- Statusy tylko nieaktywne / aktywne. Blokada i usunięcie konta (RODO) – osobne zadanie T-056, przy zamówieniach.
- Link aktywacyjny dla klienta już teraz: typ konta `CUSTOMER` w aktywacjach (i w kodach logowania), `IssueCustomerActivationUseCase`, a `ActivateAccountUseCase` aktywuje też klienta przez istniejący endpoint. Wywołanie przy zakładaniu konta – T-046.
- Drobne decyzje przy implementacji: najwyżej 10 domowników na konto; imiona domowników unikalne w koncie bez względu na wielkość liter; wspólne wydawanie linku (`ActivationLinks`) dla zespołu i klientów.

## Kryteria akceptacji
- [x] Agregat i migracje; testy reguł (ostatnia osoba, unikalność e-maila) i repozytorium na Postgresie.
- [x] Link aktywacyjny dla klienta (testy use case’ów).
- [x] `./gradlew build` zielony.
- [ ] CI zielone.
