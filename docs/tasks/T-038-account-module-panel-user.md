# T-038 — Account module and panel user

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-037 · **ADR:** 0016, 0008, 0013

## Cel
Nowy moduł `module-account` z kontem panelu (właściciel lub pracownik). Bez endpointów – sam model, reguły i zapis.

## Decyzje (2026-12-29)
- Konto panelu: tenant, e-mail (unikalny w tenancie, zapisany małymi literami), rola `OWNER`/`STAFF`, status zaproszone / aktywne / wyłączone.
- Reguła: catering ma zawsze co najmniej jednego aktywnego właściciela (pilnowana przy zmianie roli i wyłączeniu).

## Kryteria akceptacji
- [ ] Moduł z warstwami, sprawdzany przez ArchUnit; migracja tabeli kont panelu.
- [ ] Testy jednostkowe reguł (ostatni właściciel, przejścia statusów) i test repozytorium na Postgresie.
- [ ] `./gradlew build` i CI zielone.
