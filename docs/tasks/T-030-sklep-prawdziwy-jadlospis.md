# T-030 — Sklep: prawdziwy jadłospis zamiast danych przykładowych

**Status:** TODO · **Etap:** A / E2 · **Kto:** Claude · **Zależy od:** T-029 · **ADR:** 0011, 0015

## Cel
Sekcja „Jadłospis na ten tydzień” pokazuje dane z API dla wybranej diety i kaloryczności. Dane przykładowe z T-016 znikają.

## Kryteria akceptacji
- [ ] `fetchWeeklyMenu` korzysta z wygenerowanego klienta (`/api/v1/shop/diets/{slug}/menu`) dla bieżącego tygodnia i wybranej kaloryczności. Przykładowe dania i skalowanie po stronie frontu są usunięte.
- [ ] Kcal posiłków z dopiskiem „ok.” (to porcje przeskalowane do wariantu, ADR 0015), suma dnia bez „ok.”, bo równa się kaloryczności wariantu.
- [ ] Dzień bez jadłospisu: „Jadłospis na ten dzień pojawi się wkrótce”. Tydzień bez żadnego dnia: jeden komunikat zamiast pustych zakładek.
- [ ] Zmiana diety albo kaloryczności (także zapamiętanej, z T-023) pobiera właściwy jadłospis. Wybrany dzień zostaje.
- [ ] Stany ładowania i błędu z ponowieniem.
- [ ] Testy (msw): jadłospis z API, dzień bez jadłospisu, zmiana kaloryczności zmienia kcal posiłków.
- [ ] Typecheck, lint, format, testy i build frontu zielone.
