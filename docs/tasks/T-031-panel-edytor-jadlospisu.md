# T-031 — Panel: edytor jadłospisu

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Claude · **Zależy od:** T-028 · **ADR:** 0011, 0015

## Cel
Właściciel układa w panelu jadłospis diety tydzień po tygodniu: wpisuje posiłki dnia, zapisuje go albo usuwa i kopiuje gotowe dni.

## Kryteria akceptacji
- [x] Wejście do edytora z menu panelu („Jadłospis” → wybór diety, `/admin/jadlospis`), z listy diet i ze strony edycji diety (`/admin/jadlospis/:dietId`).
- [x] Widok tygodnia z nawigacją poprzedni/następny/bieżący. Każdy dzień pokazuje stan: uzupełniony, pusty albo przeszły (tylko do odczytu).
- [x] Formularz dnia: 5 typów posiłków. Każdy można pominąć; dla wypełnionego wymagane są nazwa i kcal, opcjonalne „wegetariański”. Widoczna suma kcal dnia i informacja, że w sklepie porcje przeliczą się na każdy wariant.
- [x] Zapis i usunięcie dnia (z potwierdzeniem). Błędy z API (przeszła data, walidacja posiłku) przy właściwych polach.
- [x] Kopiowanie: „Skopiuj z poprzedniego dnia” w formularzu oraz „Skopiuj poprzedni tydzień” do pustych przyszłych dni tygodnia, z podsumowaniem, ile dni skopiowano.
- [x] Testy (msw): zapis dnia, walidacja, przeszły dzień tylko do odczytu, kopiowanie tygodnia, błąd z API.
- [x] Typecheck, lint, format, testy i build frontu zielone.
