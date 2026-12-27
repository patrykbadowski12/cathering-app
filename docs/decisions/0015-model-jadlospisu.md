# 0015 — Model jadłospisu: dzień diety z posiłkami, porcje skalowane do wariantu

**Status:** Accepted · **Data:** 2026-12-27 · **Wdrożenie:** E2 (T-026–T-031) · **Rozwija:** 0014

## Kontekst
ADR 0014 ustalił, że jadłospis należy do diety, a nie do wariantu: wszystkie kaloryczności mają te same dania i różnią się porcjami. Sklep pokazuje dziś jadłospis z danych przykładowych (T-016). W E2 właściciel układa go w panelu, a klient widzi go dla wybranej diety i kaloryczności. Z jadłospisu będzie też korzystać lista produkcyjna (E6).

Rozważane opcje, pytanie po pytaniu:
- **Kaloryczność posiłków w wariantach:** (A) wpisana raz i skalowana do wariantu; (B) wpisana osobno dla każdego wariantu, czyli przy 5 posiłkach, 4 wariantach i 7 dniach 140 liczb na tydzień; (C) bez kcal posiłków, tylko stały podział procentowy według typu posiłku, co jest prostsze, ale mniej prawdziwe.
- **Granica agregatu:** dzień, tydzień albo pojedynczy posiłek. Tydzień to tylko sposób wyświetlania. Pojedynczy posiłek nie ma gdzie pilnować reguł dnia (np. jeden obiad).
- **Moduł:** w `module-diet` (mniej kodu) albo w nowym `module-menu`. Dieta zmienia się rzadko, a jadłospis codziennie. Ma innych odbiorców, w tym listę produkcyjną.
- **Typy posiłków:** stała lista albo konfigurowalna per dieta.
- **Widoczność:** stan „opublikowany” albo pokazywanie od razu tego, co wpisane.

## Decyzja
- **Agregat `MenuDay`** (dzień jadłospisu diety): tenant, dieta (`DietId`), data i posiłki. Na tenant, dietę i datę przypada najwyżej jeden dzień. Tożsamość to UUIDv7 (ADR 0008).
- **Posiłek (`Meal`)**, value object: typ, nazwa, kcal (> 0) i oznaczenie „wegetariański”. W dniu każdy typ występuje najwyżej raz, a dzień ma co najmniej jeden posiłek. Kolejność posiłków wynika z typu.
- **Typy posiłków (`MealType`)** to stała lista: śniadanie, II śniadanie, obiad, podwieczorek, kolacja. Dzień może mieć tylko część z nich (np. dieta 3-posiłkowa). Konfiguracja per dieta pojawi się dopiero wtedy, gdy poprosi o nią właściciel.
- **Kaloryczność (opcja A):** właściciel wpisuje kcal posiłków raz, dla dowolnej porcji (np. swojej typowej 2000). Dla wariantu porcje skalują się proporcjonalnie, tak żeby suma dnia była równa kaloryczności wariantu. Zaokrąglenia rozkładamy tak, żeby suma zgadzała się co do kalorii. Skalowanie jest regułą domeny, a nie widoku.
- **Moduł `module-menu`** z warstwami jak w pozostałych modułach. Do diety odwołuje się wyłącznie przez publiczne `domain` modułu `module-diet` (ADR 0004, 0013), np. żeby sprawdzić, czy dieta istnieje, albo zamienić slug na id.
- **Bez stanu „opublikowany”:** sklep pokazuje to, co jest wpisane, a dla dni bez jadłospisu informuje, że jadłospis będzie wkrótce. Sklep pokazuje jadłospis tylko aktywnej diety.
- **Przeszłość jest tylko do odczytu:** dni z datą wcześniejszą niż dziś nie można utworzyć, zmienić ani usunąć. „Dziś” liczy domena z wstrzykniętego `Clock`, w strefie `Europe/Warsaw`.
- **Oznaczenia dań w E2:** tylko „wegetariański”. Alergeny to osobna decyzja (backlog: słownik alergenów, wymogi prawne).

## Konsekwencje
- Nowy moduł Gradle `module-menu` zależny od `shared-kernel` i `module-diet`. To pierwsza zależność między modułami funkcjonalnymi, więc trzeba sprawdzić, czy ArchUnit przepuszcza tylko dostęp przez `domain`.
- Tabela dni z unikalnością (tenant, dieta, data) i tabela posiłków z unikalnością (dzień, typ).
- Zmiana dnia to podmiana całej listy posiłków (`PUT` dnia), a nie edycja pojedynczego posiłku. To proste i idempotentne, a w panelu właściciel i tak edytuje cały dzień.
- Lista produkcyjna (E6) będzie liczyć porcje z tego samego skalowania, więc musi żyć w domenie, a nie w API sklepu.
- Dezaktywacja diety lub wariantu nie usuwa jadłospisu: wraca razem z dietą.
- Jadłospisu z przeszłości nie da się poprawić. Gdyby to było potrzebne (literówka), dodamy to świadomie.
