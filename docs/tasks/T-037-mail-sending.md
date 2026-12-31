# T-037 — Mail sending: Spring Mail and Mailpit

**Status:** DONE · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** — · **ADR:** 0016, 0004

## Cel
Aplikacja umie wysłać mail. Lokalnie trafia on do Mailpit, na AWS (E7) do SES bez zmian w kodzie modułów.

## Decyzje (2026-12-29)
- Nowy moduł `module-notification`: port `MailSender` w `application`, adapter SMTP (Spring Mail) w `infrastructure`. Inne moduły nie wołają go bezpośrednio: publikują zdarzenia domenowe, a listenery w tym module wysyłają maile (ADR 0004).
- Szablony Thymeleaf (`mail/<nazwa>.html` i `.txt`), z automatycznym escapowaniem zmiennych w HTML; sam silnik Thymeleaf, bez startera MVC.
- Mail wychodzi po zatwierdzeniu transakcji: listenery `@TransactionalEventListener(AFTER_COMMIT)`, pierwszy w T-039. Nieudana wysyłka nie przerywa żądania, tylko trafia do logu; ponawianie (outbox) w E8.
- Uwaga na E8: zdarzenia z jawnym tokenem lub kodem (aktywacja, logowanie) nie mogą trafić do outboxu w bazie.
- Treść po polsku: tekst + HTML z szablonu; nadawca z konfiguracji (`catering.mail.from`, `from-name`).
- Testy adaptera na GreenMail (serwer SMTP w JVM, bez Dockera).

## Kryteria akceptacji
- [x] Mailpit w `compose.yaml`; w README, jak podejrzeć maile.
- [x] Adapter wysyła część tekstową i HTML z szablonu, escapuje zmienne w HTML, a niedostępny serwer SMTP nie przerywa wywołania (testy).
- [x] Mail nie wychodzi, gdy transakcja się wycofa – test razem z pierwszym listenerem w T-039 (`AccountActivationApiTest`).
- [x] `./gradlew build` zielony.
- [x] CI zielone.
