# T-023 — Panel: zarządzanie dietami i wariantami

**Status:** DONE · **Etap:** A / E1 · **Kto:** Claude · **Zależy od:** T-020 · **ADR:** 0011, 0012, 0014

## Cel
Właściciel w `/admin/diety` tworzy dietę z wariantami, edytuje ją i włącza/wyłącza diety i warianty, a błędy z API widzi przy właściwych polach.

## Kryteria akceptacji
- [x] Lista diet: nazwa, warianty (kcal + cena), status; nieaktywne wyraźnie oznaczone.
- [x] Formularz nowej diety: nazwa, opis i pierwszy wariant (kcal + cena w złotych); po utworzeniu przejście do edycji, gdzie dodaje się kolejne warianty. Kwoty wpisywane w złotych z przecinkiem, wysyłane w formacie z kontraktu.
- [x] Edycja diety: nazwa i opis, dodanie wariantu, zmiana ceny, włączenie/wyłączenie diety i wariantu z potwierdzeniem.
- [x] Błędy reguł domeny (np. wyłączenie ostatniego aktywnego wariantu) pokazane przy właściwym miejscu.
- [x] Obecny formularz dodawania `DietPlan` usunięty; panel nie korzysta już z `/diet-plans`.
- [x] Testy komponentów: tworzenie z wariantami, walidacja, wyłączanie, błąd z API.
