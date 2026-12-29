# T-040 — First owner from configuration

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-039 · **ADR:** 0016

## Cel
Przy starcie aplikacji powstaje konto pierwszego właściciela domyślnego cateringu z e-maila w konfiguracji.

## Decyzje (2026-12-29)
- E-mail właściciela w `application.yaml` (na serwerze ze zmiennej środowiskowej), nie w migracji.
- Tworzone tylko wtedy, gdy catering nie ma jeszcze właściciela; ponowny start niczego nie dubluje.

## Kryteria akceptacji
- [ ] Zaproszone konto właściciela i mail z linkiem aktywacyjnym po pierwszym starcie.
- [ ] Test integracyjny: pierwszy start tworzy konto, drugi nie.
- [ ] `./gradlew build` i CI zielone.
