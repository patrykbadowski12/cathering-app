# T-037 — Mail sending: Spring Mail and Mailpit

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** — · **ADR:** 0016, 0004

## Cel
Aplikacja umie wysłać mail. Lokalnie trafia on do Mailpit, na AWS (E7) do SES bez zmian w kodzie modułów.

## Decyzje (2026-12-29)
- Port wysyłki maila w `application`, adapter Spring Mail (SMTP) w `infrastructure`; w testach atrapa portu.
- Mail wychodzi po zatwierdzeniu transakcji; ponawianie (outbox) dopiero w E8.
- Treść po polsku: tekst + HTML z szablonu; nadawca z konfiguracji.

## Kryteria akceptacji
- [ ] Mailpit w `compose.yaml`; w README, jak podejrzeć maile.
- [ ] Mail nie wychodzi, gdy transakcja się wycofa (test).
- [ ] `./gradlew build` i CI zielone.
