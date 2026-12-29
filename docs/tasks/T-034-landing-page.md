# T-034 — Landing page: product page in `landing/`

**Status:** REVIEW · **Etap:** Landing · **Kto:** Claude · **Zależy od:** — · **ADR:** —

## Cel
Statyczna strona produktu dla cateringów (nie sklep cateringu): co to jest, dla kogo, co już działa, a co budujemy, i zapisy na listę oczekujących. Wygląd i teksty według zaakceptowanego szkicu.

## Decyzje (2026-12-29)
- Osobny projekt `landing/` w repo, statyczny (Astro + Tailwind), bez backendu i bez zależności od API.
- Treść, która się zmienia, w plikach danych: `src/data/site.json` (nazwa, kontakt, adres formularza, administrator danych) i `src/data/status.json` („Działa już / W budowie”).
- Fonty hostowane razem ze stroną (bez ładowania z Google), żeby strona nie wysyłała danych odwiedzających do zewnętrznych serwerów.
- Nazwa robocza do czasu decyzji; miejsca do uzupełnienia oznaczone w `site.json`.

## Kryteria akceptacji
- [x] Sekcje: nagłówek z obietnicą i makietą sklepu, problem, „Jak to działa” w 3 krokach, „Działa już / W budowie”, pytania, zapisy, stopka z polityką prywatności.
- [x] Lista „Działa już / W budowie” zgodna z tablicą i roadmapą, czytana z `status.json`.
- [x] Formularz zapisów wysyła dane na adres z `site.json`; bez skonfigurowanego adresu pokazuje, że zapisy ruszą wkrótce, i nie da się go wysłać.
- [x] Strona działa na telefonie (od 360 px), ma tytuł, opis i znaczniki Open Graph, `lang="pl"`.
- [x] Job „Landing” w CI: instalacja, sprawdzenie formatowania i build.

## Uwagi
- Zrzuty ekranu ze szkicu zastąpione makietą sklepu w nagłówku; prawdziwe zrzuty w T-035.
- „W budowie” odpowiada epikom E3–E7 z roadmapy (zapytania, logowanie, zamówienia, lista produkcyjna, wdrożenie), a nie liście ze szkicu.
