# T-033 — Panel: podpowiedzi nazw posiłków w edytorze jadłospisu

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Claude · **Zależy od:** T-031, T-032 · **ADR:** 0011

## Cel
Pole „Nazwa” posiłku w edytorze jadłospisu podpowiada wcześniej wpisane dania; wybór podpowiedzi uzupełnia też kcal i „wegetariański”.

## Kryteria akceptacji
- [x] Po wpisaniu co najmniej 2 znaków pod polem pojawia się lista podpowiedzi z API (T-032), z opóźnieniem, żeby nie pytać API przy każdym znaku.
- [x] Wybór myszą albo klawiaturą (strzałki, Enter, Escape) wpisuje nazwę, kcal i „wegetariański”; wszystkie pola można potem zmienić.
- [x] Pole działa jak combobox (ARIA): czytnik ekranu ogłasza listę i wybraną pozycję.
- [x] Brak podpowiedzi albo błąd API nie blokuje wpisywania (lista po prostu się nie pokazuje).
- [x] Testy (msw): podpowiedzi po wpisaniu, wybór uzupełnia kcal, obsługa klawiatury.
- [x] Typecheck, lint, format, testy i build frontu zielone.
