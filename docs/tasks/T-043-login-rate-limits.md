# T-043 — Rate limits for login codes

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-042 · **ADR:** 0016

## Cel
Ograniczenie wysyłek kodów, żeby nikt nie zasypał skrzynki ani nie zgadywał kodów masowo.

## Decyzje (2026-12-29)
- Limity na adres e-mail i na IP (wartości w konfiguracji); przekroczenie → 429 z `Retry-After`.
- Limit nieudanych prób wpisania kodu na adres w czasie (np. 10 na godzinę), po którym kody dla adresu przez jakiś czas nie wychodzą; blokada mija sama, bez odblokowywania przez właściciela (ustalone przy T-041).
- Liczniki w pamięci na start; przeniesienie do Redisa przy kilku instancjach (E7), razem z sesjami (ustalone przy T-042).

## Decyzje (2027-01-02)
- Na razie limitujemy tylko prośbę o kod; limit nieudanych prób na adres i ochronę przed blokowaniem cudzego konta odkładamy.
- Limity (w `application.yaml`, `catering.security.login-code-limits.email` i `.ip`): na adres 1 na minutę i 5 na godzinę, na IP 10 na godzinę. Przekroczenie → 429 z `Retry-After` w sekundach.
- Po review: limit na adres to reguła biznesowa – sprawdza go `RequestTeamMemberLoginCodeUseCase` przez port `LoginCodeRequestLimiter` (implementacja z Bucket4j w `infrastructure`); zastępuje regułę „nowy kod najwcześniej po minucie” z domeny. Limit na IP to sprawa HTTP – `HandlerInterceptor` w warstwie web, do ponownego użycia przy logowaniu klientów (T-045). Wyjątki na 401/429 tłumaczy `AccountExceptionHandler` modułu.
- Limit na adres liczony przed zajrzeniem do bazy, więc 429 wygląda tak samo dla istniejących i nieistniejących adresów. Klucz: tenant + adres.
- Bucket4j 8.23.0 (token bucket, Apache 2.0) + Caffeine (wiadra w pamięci, nieużywane znikają po godzinie). Liczniki giną przy restarcie – akceptujemy.
- IP z połączenia (`remoteAddr`). Do zrobienia przed wdrożeniem (E7): za load balancerem czytać IP z zaufanego `X-Forwarded-For`, inaczej wszyscy będą mieli IP balancera.

## Kryteria akceptacji
- [x] Testy przekroczenia limitów dla e-maila i IP (jednostkowe z własnym zegarem + API; sprawdzone curlem: 202, potem 429 z `Retry-After: 60`).
- [x] `openapi.json` odświeżony; `./gradlew build` zielony.
- [ ] CI zielone.
