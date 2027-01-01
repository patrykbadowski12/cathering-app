# T-043 — Rate limits for login codes

**Status:** TODO · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-042 · **ADR:** 0016

## Cel
Ograniczenie wysyłek kodów, żeby nikt nie zasypał skrzynki ani nie zgadywał kodów masowo.

## Decyzje (2026-12-29)
- Limity na adres e-mail i na IP (wartości w konfiguracji); przekroczenie → 429 z `Retry-After`.
- Limit nieudanych prób wpisania kodu na adres w czasie (np. 10 na godzinę), po którym kody dla adresu przez jakiś czas nie wychodzą; blokada mija sama, bez odblokowywania przez właściciela (ustalone przy T-041).
- Liczniki w pamięci na start; przeniesienie do Redisa przy kilku instancjach (E7), razem z sesjami (ustalone przy T-042).

## Kryteria akceptacji
- [ ] Testy przekroczenia limitów dla e-maila i IP.
- [ ] `openapi.json` odświeżony; `./gradlew build` i CI zielone.
