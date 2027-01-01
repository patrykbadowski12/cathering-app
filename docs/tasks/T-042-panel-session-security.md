# T-042 — Panel login session and protected admin API

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-041 · **ADR:** 0016, 0012

## Cel
Logowanie kodem do panelu tworzy sesję; `/api/v1/admin/**` wymaga sesji konta panelu z tego samego tenanta.

## Decyzje (2026-12-29)
- Spring Security, sesja po stronie serwera w ciasteczku `HttpOnly` + CSRF; sesje w bazie (Spring Session JDBC).
- Tenant konta musi być równy tenantowi z żądania.

## Decyzje (2027-01-01)
- Sesje w bazie, nie w Redisie: mały ruch panelu, brak dodatkowej infrastruktury, sesje przetrwają restart. Przejście na Redisa razem z licznikami T-043, gdy będzie kilka instancji (E7) – zmiana zależności i konfiguracji, bez zmian w kodzie.
- Sesja wygasa po 6 godzinach bez aktywności (`spring.session.timeout`). Ciasteczko `SESSION`: `HttpOnly`, `SameSite=Lax`.
- Przy każdym żądaniu sprawdzamy w bazie, czy konto jest nadal aktywne (bez cache): wyłączony członek zespołu traci dostęp od razu, zmiana roli działa od razu.
- Role: sesja niesie `ROLE_OWNER`/`ROLE_STAFF`; na razie obie widzą to samo. Ograniczenia właściciela w API od T-048/T-049, wyszarzenie w UI w T-052.
- Każde nieudane logowanie (zły, wygasły, zużyty kod, nieaktywne lub nieznane konto) → 401 z tą samą treścią; zły format pól → 400.
- CSRF na wszystkich żądaniach zmieniających dane (też w sklepie): token w ciasteczku `XSRF-TOKEN`, frontend odsyła go w nagłówku `X-XSRF-TOKEN`. Po zalogowaniu nowy token i nowy identyfikator sesji.
- Zabezpieczenia w module kont (`account.web.security`): to on wie, kto jest zalogowany; `ArchitectureTest` nie pozwala aplikacji sięgać do warstwy `application` modułu.
- Testy panelu używają pomocnika z zalogowanym właścicielem (`LoggedInPanelUserConfiguration`); pełna ścieżka logowania w `PanelSessionApiTest`.
- Do zrobienia przed wdrożeniem (E7): ciasteczka z flagą `Secure` (HTTPS).

## Kryteria akceptacji
- [x] Endpointy: logowanie kodem (`POST /api/v1/admin/auth/session`), „kim jestem” (`GET .../me`), wylogowanie (`DELETE .../session`); opisane w OpenAPI.
- [x] `/api/v1/admin/**` bez sesji → 401, sesja innego tenanta → 403; sklep publiczny bez zmian.
- [x] Testy: CSRF, wylogowanie, wyłączenie konta w trakcie sesji, czas sesji; istniejące testy panelu działają z zalogowanym użytkownikiem.
- [x] Frontend dołącza token CSRF do żądań zmieniających dane.
- [x] `openapi.json` odświeżony; `./gradlew build` zielony; sprawdzone lokalnie (curl: kod z Mailpit → sesja → `me`).
- [ ] CI zielone.
