# T-049 — Admin API: role change and access disable

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-048 · **ADR:** 0016

## Cel
Właściciel zmienia rolę osoby i wyłącza lub przywraca jej dostęp.

## Decyzje (2026-12-29)
- Wyłączenie zamiast usuwania; wyłączenie kończy wszystkie sesje tej osoby.
- Ostatni aktywny właściciel nie może zostać wyłączony ani zmieniony na pracownika (także sam przez siebie).

## Kryteria akceptacji
- [ ] Endpointy zmiany roli, wyłączenia i włączenia; opisane w OpenAPI.
- [ ] Testy reguły ostatniego właściciela i kończenia sesji.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
