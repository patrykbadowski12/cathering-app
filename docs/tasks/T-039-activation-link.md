# T-039 — Activation link

**Status:** DONE · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-038 · **ADR:** 0016

## Cel
Konto aktywuje się linkiem z maila. Mechanizm posłuży też zaproszeniom do zespołu i rejestracji klientów.

## Decyzje (2026-12-29)
- Token losowy, ważny 48 h, jednorazowy; w bazie tylko skrót tokenu.
- Nowy link unieważnia poprzedni dla tego samego konta.

## Decyzje (2026-12-31)
- Osobna tabela `account_activations` (typ konta + id konta), wspólna dla członków zespołu i (od T-044) klientów.
- Token: 32 losowe bajty (Base64 URL), w bazie skrót SHA-256; tokenu nie ma w logach ani w `toString()` zdarzeń.
- Link prowadzi do strony frontu `/aktywacja?token=…` (adres bazowy `catering.mail.link-base-url`), a strona wysyła token przez `POST /api/v1/shop/account-activations`. Samo otwarcie linku (np. przez skaner poczty) niczego nie zużywa. Strona w T-051.
- Przepływ: `module-account` tworzy token i publikuje `ActivationLinkIssued`; `module-notification` wysyła mail po zatwierdzeniu transakcji (`AFTER_COMMIT`).
- Aktywacja konta, którego zaproszenie anulowano, daje ten sam błąd co nieznany link.

## Kryteria akceptacji
- [x] Endpoint aktywacji opisany w OpenAPI; wygasły, użyty lub nieznany token → ten sam błąd.
- [x] Mail z linkiem aktywacyjnym (szablon `account-activation`); pierwszy realny mail w Mailpit przy zaproszeniach (T-048) albo onboardingu (T-055).
- [x] Testy: aktywacja, wygaśnięcie, ponowne użycie, unieważnienie przez nowy link, brak maila po wycofaniu transakcji.
- [x] `openapi.json` odświeżony; `./gradlew build` zielony.
- [x] CI zielone.
