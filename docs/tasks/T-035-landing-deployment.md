# T-035 — Landing page: Cloudflare Pages deployment and domain

**Status:** TODO · **Etap:** Landing · **Kto:** Ty · **Zależy od:** T-034 · **ADR:** —

## Cel
Strona z `landing/` jest publicznie dostępna pod własną domeną po HTTPS i wdraża się sama po każdym merge'u do `main`, który zmienia `landing/`.

## Decyzje na start
- Nazwa produktu i domena (zakup po Twojej stronie).
- Wdrożenie: integracja Cloudflare z GitHubem czy job w GitHub Actions (`wrangler`) z tokenem w sekretach repo.

## Kryteria akceptacji
- [ ] Adres publiczny podany dalej dopiero po T-036 (aktywny formularz i pełna polityka prywatności).
- [ ] Projekt w Cloudflare Pages budujący `landing/` (polecenie `npm run build`, katalog `dist`).
- [ ] Własna domena z HTTPS; adres `pages.dev` przekierowuje na nią albo nie jest nigdzie podawany.
- [ ] Merge zmieniający `landing/` publikuje nową wersję; podgląd dla PR (opcjonalnie).
- [ ] `site` w konfiguracji Astro ustawione na docelowy adres; dodana mapa strony.
- [ ] Prawdziwe zrzuty ekranu sklepu i edytora na stronie.
