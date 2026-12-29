# Landing page

Statyczna strona produktu (Astro + Tailwind), niezależna od aplikacji i API.

- `npm run dev` – podgląd lokalny, `npm run build` – wynik w `dist/`.
- Treść, która się zmienia: `src/data/site.json` (nazwa, kontakt, adres formularza, administrator danych) i `src/data/status.json` („Działa już / W budowie”).
- Pusty `waitlistFormAction` wyłącza formularz; pusty administrator lub kontakt pokazuje zastępczą politykę prywatności.
