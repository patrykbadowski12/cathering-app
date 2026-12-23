# T-022 — Sklep: karty diet z ceną i strona szczegółów diety

**Status:** DONE · **Etap:** A / E1 · **Kto:** Claude · **Zależy od:** T-021 · **ADR:** 0011, 0012, 0014

## Cel
Klient widzi jedną kartę na dietę z ceną „od X zł/dzień” i wchodzi w szczegóły diety, gdzie wybiera kaloryczność i widzi cenę wybranego wariantu.

## Kryteria akceptacji
- [x] Klient API wygenerowany z nowego kontraktu; sklep nie korzysta już z `/diet-plans`.
- [x] Karta diety: nazwa, krótki opis, zakres kaloryczności, „od X zł/dzień” (cena brutto, format polski: `59,90 zł`), link do szczegółów.
- [x] Strona `/diety/:slug`: opis, wybór kaloryczności, cena wybranego wariantu za dzień, link do jadłospisu diety. Wybrany wariant w adresie, żeby dało się go udostępnić.
- [x] Nieistniejąca lub wyłączona dieta → czytelna strona „nie znaleziono”.
- [x] Jadłospis (T-016) wybiera dietę po slugu zamiast po id.
- [x] Przycisk zapytania na stronie diety przygotowany pod E3 (na razie nieaktywny).
- [x] Testy komponentów: lista, szczegóły, wybór wariantu, `404`.
