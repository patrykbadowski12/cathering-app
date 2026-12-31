# T-038 — Account module and panel user

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-037 · **ADR:** 0016, 0008, 0013

## Cel
Nowy moduł `module-account` z kontem panelu (właściciel lub pracownik). Bez endpointów – sam model, reguły i zapis.

## Decyzje (2026-12-29)
- Konto panelu: tenant, e-mail (unikalny w tenancie, zapisany małymi literami), rola `OWNER`/`STAFF`, status zaproszone / aktywne / wyłączone.
- Reguła: operacja nie może zmniejszyć liczby aktywnych właścicieli do zera (pilnowana przy zmianie roli i wyłączeniu). Zaproszony właściciel się nie liczy.

## Decyzje (2026-12-30)
- Agregat `Team` (jeden na tenanta) z członkami `TeamMember`; reguła ostatniego właściciela w agregacie.
- Równoczesne zmiany zespołu: wersja agregatu; zapis podbija ją warunkowo (`version = version + 1 WHERE version = :read`), a nieaktualna wersja kończy się `TeamConcurrentlyModifiedException`.
- `EmailAddress` w `shared-kernel`: przycięty, małymi literami, prosta walidacja formatu, najwyżej 254 znaki.
- Przejścia: zaproszony → aktywny; zaproszony lub aktywny → wyłączony (wyłączenie zaproszonego = anulowanie zaproszenia). Ponowne włączenie w T-049.
- `AuditableEntity` skopiowane do modułu (trzecia kopia; wspólne miejsce w T-009).

## Kryteria akceptacji
- [x] Moduł z warstwami, sprawdzany przez ArchUnit; migracja tabeli kont panelu.
- [x] Testy jednostkowe reguł (ostatni właściciel, przejścia statusów) i test repozytorium na Postgresie.
- [x] `./gradlew build` zielony.
- [ ] CI zielone.
