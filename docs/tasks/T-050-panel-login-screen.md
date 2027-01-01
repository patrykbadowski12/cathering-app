# T-050 — Admin panel: login and protected area

**Status:** TODO · **Etap:** A / E4 · **Kto:** Claude · **Zależy od:** T-042 · **ADR:** 0016, 0011

## Cel
Logowanie do panelu kodem z maila i chroniona strefa `/admin`.

## Kryteria akceptacji
- [ ] Logowanie w dwóch krokach: e-mail → kod (ponowne wysłanie z odliczaniem, komunikaty o złym i wygasłym kodzie).
- [ ] `/admin` bez sesji przekierowuje do logowania i po nim wraca do strony docelowej; wylogowanie w panelu.
- [x] Token CSRF dołączany do zapytań klienta API (zrobione w T-042).
- [ ] Testy (msw), typecheck, lint, format, build zielone.
