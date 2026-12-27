# T-025 — ADR 0015: model jadłospisu

**Status:** REVIEW · **Etap:** A / E2 · **Kto:** Ty · **Zależy od:** — · **ADR:** 0014, 0015

## Cel
Przed pierwszą linijką kodu E2 decyzje o modelu jadłospisu są podjęte i spisane w ADR 0015, a kolejne zadania E2 (T-026–T-031) są rozpisane na ich podstawie.

## Decyzje do podjęcia
1. Kaloryczność posiłków w wariantach: skalowanie z jednej bazy czy wpisywanie per wariant.
2. Granica agregatu: dzień, tydzień czy pojedynczy posiłek.
3. Moduł: `module-diet` czy nowy `module-menu`.
4. Typy posiłków: stała lista czy konfigurowalna per dieta.
5. Widoczność i edycja: publikacja, blokada przeszłych dni.
6. Oznaczenia dań: zakres w E2.

## Decyzje (2026-12-27)
Wszystkie według rekomendacji: kcal wpisane raz i skalowane (1A), agregat dnia, `module-menu`, stałe typy posiłków, bez publikacji i z przeszłością tylko do odczytu, w E2 tylko „wegetariański”. Szczegóły: ADR 0015.

## Kryteria akceptacji
- [x] ADR 0015 (Accepted) opisuje kontekst, rozważane opcje, decyzje i konsekwencje; wpis w `docs/decisions/README.md`.
- [x] Słownik uzupełniony o pojęcia jadłospisu.
- [x] Pliki zadań T-026–T-031 z kryteriami akceptacji; board zaktualizowany.
