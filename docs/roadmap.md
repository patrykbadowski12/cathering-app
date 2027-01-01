# Roadmapa

Kolejność prac od dziś do produktu, który da się pokazać i sprzedać. Wizja produktu i fazy: `plan-projektu-fazy.md`. Bieżące zadania i statusy: `board.md`.

## Zasady wyboru
- **Cel:** nauka i portfolio (przygotowanie do Seniora), a sprzedaż, jeśli produkt okaże się solidny. Wybieramy rzeczy, które dają jednocześnie wartość dla właściciela cateringu i temat do nauki.
- **Głębia przed szerokością:** kilka funkcji zrobionych produkcyjnie (testy, ADR, deploy, monitoring) jest warte więcej niż wiele zrobionych w połowie.
- **Działające demo** pod publicznym adresem, z przykładowym cateringiem, to najważniejszy element portfolio.
- **Model projektujemy pod przyszłe funkcje, ale budujemy je dopiero, gdy są potrzebne** (np. przerwy w zamówieniu od razu mają autora, choć panel klienta przyjdzie później).
- **Podział pracy (od 2026-12-22):** właściciel projektu jest tech leadem: podejmuje decyzje (kontrakt, model, kompromisy) i robi review. Claude implementuje cały kod. Zadania backendu, infrastruktury i chmury należą do właściciela, frontendu do Claude.

## Etap A — MVP Fazy 1 (do pierwszego deployu)

| # | Co | Dlaczego w tym miejscu | Czego się uczysz (backend) |
|---|---|---|---|
| 1 | **E1 — Diety** (ADR 0014) | wszystko inne odwołuje się do diety i wariantu | agregat z kolekcją i niezmiennikami, value object `Money`, migracja zmieniająca model, slug, wersjonowanie API |
| 2 | **T-017 — CI** (GitHub Actions) | od tej chwili każdy PR jest sprawdzany automatycznie; tanie, a zwraca się od razu | pipeline, cache Gradle i npm, Testcontainers w CI |
| 3 | **E2 — Jadłospis** | sklep przestaje używać danych przykładowych z T-016 | modelowanie w czasie (dieta → dzień → posiłki), odczyt na zakres dat, edycja kolekcji |
| 4 | **E4 — Konta i logowanie** (ADR 0016) | zapytania, zamówienia i panel klienta należą od początku do konta; bez dopasowywania danych po mailu | Spring Security, sesja + CSRF, logowanie kodem z maila i link aktywacyjny (tokeny, czas ważności, limity prób), wysyłka maili, użytkownik powiązany z tenantem |
| 5 | **E3 — Zapytania z konta** | klient wysyła zapytanie dla siebie i domowników; właściciel dzwoni i ustala cenę | nowy moduł, zdarzenie domenowe → mail, pozycje zapytania per osoba; tu wraca T-009 (`AuditableEntity`) |
| 6 | **E5 — Zamówienia w panelu** | właściciel zamienia zapytanie w zamówienie z uzgodnioną ceną albo wpisuje je dla klienta z telefonu | agregat zamówienia: pozycje per osoba z okresem i dniami tygodnia, przerwy z autorem (właściciel/klient), reguły dat |
| 7 | **E9 — Panel klienta** | klient sam widzi kalendarz dostaw i zgłasza przerwy; mniej telefonów | reguły czasowe w domenie (godzina graniczna zmian), uprawnienia klienta do własnych danych, powiadomienie właściciela |
| 8 | **E6 — Lista produkcyjna** | główna wartość dla kuchni: ile czego ugotować danego dnia, dla kogo | zapytania raportowe (SQL vs domena), wydajność, testy na danych granicznych (przerwy, weekendy) |
| 9 | **E7 — Deploy** | MVP pod publicznym adresem, z kontem demo | Docker, AWS (ECR, ECS/App Runner, RDS), SES, domena i TLS, sekrety, migracje przy deployu |

**Gotowe, gdy:** na publicznym adresie klient może obejrzeć diety i jadłospis, wysłać zapytanie dla siebie i domowników (zakładając przy tym konto) i po zamówieniu widzieć swój kalendarz dostaw oraz zgłaszać przerwy; właściciel dostaje maila, loguje się do panelu, zamienia zapytanie w zamówienie i drukuje listę produkcyjną.

## Etap B — funkcje pokazowe (produkt + tematy na rozmowę)

| # | Co | Wartość dla właściciela | Czego się uczysz |
|---|---|---|---|
| 10 | **E8 — Powiadomienia** (mail, później SMS); przypomnienie klientowi o końcu diety | nie przegapia zapytań; przypomnienie o przedłużeniu to bezpośrednio więcej sprzedaży | transactional outbox (ADR 0004, Spring Modulith), ponawianie, idempotencja, zadania cykliczne |
| 11 | **E10 — Obserwowalność** | szybkie wykrywanie problemów u klientów | logi strukturalne z tenantem, metryki, tracing (OpenTelemetry), alerty |

## Etap C — wielu klientów (Faza 2 i 3 z `plan-projektu-fazy.md`)
- Rozpoznawanie tenanta po hoście (kierunek w ADR 0007), tabela tenantów, własne domeny.
- Wygląd per tenant (`theme_config`): kolory, logo, teksty.
- Do przegadania: własna strona główna per catering (inny układ, ten sam backend i przebieg zamawiania), np. gotowe szablony do wyboru i bloki do układania w panelu; strona na zamówienie przez nasze API jako płatny dodatek. Przy okazji wraca SEO sklepu (renderowanie po stronie serwera, ADR 0011).
- Onboarding cateringu (T-055): lista cateringów i subdomen w bazie, zespół z właścicielem, mail z linkiem; potem samoobsługowe zakładanie konta cateringu i abonament.

## Backlog pomysłów (bez kolejności; wybieramy według potrzeb prawdziwych właścicieli)

| Pomysł | Wartość dla właściciela | Temat do nauki |
|---|---|---|
| Raporty: przychód w miesiącu, kończące się diety, aktywni klienci | decyzje biznesowe bez Excela | zapytania analityczne, widoki/materializacja |
| Etykiety na pudełka i lista dla kierowcy (po miejscowościach) | koniec ręcznej roboty w Wordzie | generowanie PDF, druk |
| Alergeny i składniki w jadłospisie | obowiązek prawny (rozporządzenie UE 1169/2011) | modelowanie słowników, walidacja |
| Strefy dostaw (kody pocztowe / miejscowości) | mniej pustych zapytań | reguły per tenant, walidacja w formularzu |
| SMS o nowym zapytaniu | szybsza reakcja właściciela | integracja z zewnętrznym API, koszty, limity |
| Logowanie klienta przez Google albo kodem SMS (ADR 0016: dodatkowe sposoby) | szybsze logowanie | OAuth2/OIDC przy wielu domenach tenantów, koszty i limity SMS |
| Płatności online: link do zapłaty uzgodnionej kwoty u operatora (ADR 0016) | szybsze rozliczenia | webhooki, idempotencja, podpisy; bez danych płatniczych u nas |
| Historia zmian (kto i kiedy zmienił cenę lub zamówienie) | rozstrzyganie sporów z klientami | Envers albo dziennik zdarzeń |
| Wybór posiłków przez klienta | funkcja premium, wyższa cena diety | złożony model jadłospisu, terminy wyboru |
