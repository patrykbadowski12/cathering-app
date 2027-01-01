# T-041 — Login codes: request and verify

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-040 · **ADR:** 0016

## Cel
Domena jednorazowych kodów logowania i endpoint „wyślij kod” dla panelu. Samo logowanie (sesja) w T-042.

## Decyzje (2026-12-29)
- Kod: 6 cyfr, ważny 10 min, najwyżej 3 próby, nowy kod najwcześniej po minucie; w bazie tylko skrót.
- Odpowiedź na prośbę o kod jest taka sama bez względu na to, czy konto istnieje i czy jest aktywne.

## Decyzje (2027-01-01)
- Zostajemy przy kodach zamiast haseł. Skrót kodu to HMAC-SHA256 z kluczem serwera (`catering.security.login-code-key`, na serwerze ze zmiennej `LOGIN_CODE_KEY`), więc sama wykradziona baza nie pozwala odgadnąć kodów.
- Kod dostaje tylko aktywny członek zespołu; zaproszony, wyłączony i nieznany adres – ta sama odpowiedź (202), bez maila.
- Dla konta działa zawsze tylko najnowszy kod; nowy unieważnia poprzedni. Prośba w ciągu minuty od poprzedniego kodu jest po cichu pomijana.
- 3 nieudane próby unieważniają kod (zamiast 5); konta nie blokujemy. Limit nieudanych prób na adres w czasie (blokada, która sama mija) – w T-043.
- Tu tylko logika sprawdzania kodu (`VerifyTeamMemberLoginCodeUseCase`, zwraca członka zespołu); endpoint logowania w T-042. Nieudana próba zapisuje się mimo błędu (`noRollbackFor`).
- Osobna tabela `login_codes` z typem konta (jak aktywacje), żeby w T-045 obsłużyć klientów.
- Kodu nie ma w temacie maila ani w logach; różnicę w czasie odpowiedzi na tym etapie pomijamy.
- Do zrobienia przed wdrożeniem (E7): na serwerze klucz musi przyjść ze zmiennej środowiskowej, nie z wartości domyślnej.

## Kryteria akceptacji
- [x] Endpoint prośby o kod (`POST /api/v1/admin/auth/login-codes`) opisany w OpenAPI; mail z kodem (sprawdzone w Mailpit).
- [x] Testy: wygaśnięcie, limit prób, odstęp między kodami, jednakowa odpowiedź, zapis nieudanych prób.
- [x] `openapi.json` odświeżony; `./gradlew build` zielony.
- [ ] CI zielone.
