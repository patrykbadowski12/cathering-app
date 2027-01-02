# Tablica zadań

Statusy: `TODO` · `IN PROGRESS` · `REVIEW` · `CHANGES` · `DONE`
Kto: właściciel zadania. **Ty** (backend, infrastruktura, chmura: decydujesz i robisz review, Claude implementuje) · **Claude** (frontend; Ty akceptujesz efekt)

## Etap 0 — Fundament (Faza 1)

Cel etapu: stabilna baza (repo, kompilacja, prawdziwa baza danych, migracje, testy, wymuszone granice modułów, szkielet frontu i kontrakt API), zanim zaczniemy dokładać funkcje.

| ID | Zadanie | Kto | Status | Zależy od |
|---|---|---|---|---|
| [T-001](tasks/T-001-repo-i-struktura.md) | Git i porządek w strukturze katalogów | Ty | DONE | — |
| [T-002](tasks/T-002-sciezka-diet-dziala.md) | Projekt się kompiluje, POST/GET `/diet-plans` działa | Ty | DONE | T-001 |
| [T-003](tasks/T-003-testy-domeny-diet.md) | Testy jednostkowe domeny `DietPlan` | Ty | DONE | T-002 |
| [T-004](tasks/T-004-tenant-context.md) | `TenantContext` z domyślnym tenantem z YAML (ADR 0007) | Ty | DONE | T-002 |
| [T-005](tasks/T-005-postgres-docker.md) | PostgreSQL w Docker Compose | Ty | DONE | T-002 |
| [T-006](tasks/T-006-flyway.md) | Flyway: pierwsza migracja i `ddl-auto: validate` | Ty | DONE | T-005 |
| [T-007](tasks/T-007-test-repozytorium-testcontainers.md) | Test integracyjny repozytorium z Testcontainers | Claude | DONE | T-006 |
| [T-008](tasks/T-008-granice-modulow.md) | Decyzja i implementacja: wymuszenie granic modułów | Claude | DONE | T-002 |
| [T-009](tasks/T-009-wspolna-persystencja.md) | `AuditableEntity` we wspólnym miejscu (odłożone do startu E3) | Ty | TODO | E3 |
| [T-010](tasks/T-010-ktlint.md) | ktlint i `.editorconfig`: jeden styl, bez wildcard importów | Claude | DONE | — |
| [T-011](tasks/T-011-testy-web-i-konfiguracji.md) | Testy warstwy web (`@WebMvcTest`) i konfiguracji tenanta | Ty | DONE | T-004, T-014 |
| [T-012](tasks/T-012-szkielet-frontendu.md) | Szkielet frontendu w `frontend/` (ADR 0011) | Claude | DONE | — |
| [T-013](tasks/T-013-openapi.md) | Kontrakt API: OpenAPI generowane przez backend | Ty | DONE | — |
| [T-014](tasks/T-014-bledy-api-problem-detail.md) | Błędy API jako `ProblemDetail` (400 z polami zamiast 500) | Ty | DONE | — |
| [T-015](tasks/T-015-klient-api-i-pierwszy-ekran.md) | Typowany klient API + pierwszy ekran end-to-end (lista diet) | Claude | DONE | T-012, T-013 |
| [T-016](tasks/T-016-jadlospis-w-sklepie.md) | Jadłospis tygodniowy w sklepie (dane przykładowe, kształt API z E2) | Claude | DONE | T-012 |

## Etap A / E1 — Diety (ADR 0014)

Cel: dieta z wariantami kalorycznymi i ceną zastępuje `DietPlan`; sklep pokazuje ceny i szczegóły diety, panel pozwala nią zarządzać. Stary i nowy model żyją obok siebie do T-024 (*expand → migrate → contract*), więc `main` cały czas działa. Kolejność: [roadmap.md](roadmap.md).

| ID | Zadanie | Kto | Status | Zależy od |
|---|---|---|---|---|
| [T-018](tasks/T-018-agregat-diety.md) | Agregat `Diet` z wariantami i `Money` (domena) | Ty | DONE | — |
| [T-019](tasks/T-019-persystencja-diety.md) | Persystencja agregatu `Diet` (migracja + JPA) | Ty | DONE | T-018 |
| [T-020](tasks/T-020-api-panelu-diety.md) | API panelu: zarządzanie dietami i wariantami | Ty | DONE | T-019 |
| [T-021](tasks/T-021-api-sklepu-diety.md) | API sklepu: aktywne diety i szczegóły po slugu | Ty | DONE | T-019 |
| [T-022](tasks/T-022-sklep-diety-i-szczegoly.md) | Sklep: karty diet z ceną i strona szczegółów | Claude | DONE | T-021 |
| [T-023](tasks/T-023-panel-zarzadzanie-dietami.md) | Panel: zarządzanie dietami i wariantami | Claude | DONE | T-020 |
| [T-024](tasks/T-024-usuniecie-diet-plan.md) | Usunięcie starego modelu `DietPlan` | Ty | DONE | T-022, T-023 |
| [T-017](tasks/T-017-ci-github-actions.md) | CI: GitHub Actions dla backendu i frontendu | Ty | IN PROGRESS | — |

## Etap A / E2 — Jadłospis

Cel: właściciel układa w panelu jadłospis diety, a sklep pokazuje prawdziwy jadłospis na tydzień dla wybranej diety i kaloryczności (zamiast danych przykładowych z T-016). Model: [ADR 0015](decisions/0015-model-jadlospisu.md). Kolejność: T-026 → T-027 → T-028 i T-029; front (T-030, T-031) rusza, gdy jest kontrakt jego API. Na koniec podpowiedzi posiłków w edytorze: T-032 → T-033.

| ID | Zadanie | Kto | Status | Zależy od |
|---|---|---|---|---|
| [T-025](tasks/T-025-model-jadlospisu-adr.md) | ADR 0015: model jadłospisu | Ty | DONE | — |
| [T-026](tasks/T-026-domena-jadlospisu.md) | Domena jadłospisu: `module-menu` i agregat `MenuDay` | Ty | DONE | T-025 |
| [T-027](tasks/T-027-persystencja-jadlospisu.md) | Persystencja jadłospisu (migracja + JPA) | Ty | DONE | T-026 |
| [T-028](tasks/T-028-api-panelu-jadlospis.md) | API panelu: jadłospis diety (odczyt zakresu, zapis dnia) | Ty | DONE | T-027 |
| [T-029](tasks/T-029-api-sklepu-jadlospis.md) | API sklepu: jadłospis diety na zakres dat i kaloryczność | Ty | DONE | T-027 |
| [T-030](tasks/T-030-sklep-prawdziwy-jadlospis.md) | Sklep: prawdziwy jadłospis zamiast danych przykładowych | Claude | DONE | T-029 |
| [T-031](tasks/T-031-panel-edytor-jadlospisu.md) | Panel: edytor jadłospisu | Claude | DONE | T-028 |
| [T-032](tasks/T-032-api-podpowiedzi-posilkow.md) | API panelu: podpowiedzi nazw posiłków z wcześniejszych jadłospisów | Ty | DONE | T-028 |
| [T-033](tasks/T-033-panel-podpowiedzi-posilkow.md) | Panel: podpowiedzi nazw posiłków w edytorze | Claude | DONE | T-031, T-032 |

## Etap A / E4 — Konta i logowanie (ADR 0016)

Cel: właściciel i jego zespół logują się do panelu, a klient zakłada konto w sklepie i zarządza domownikami; logowanie bez haseł (link aktywacyjny, kod z maila). Na tym stoją zapytania (E3), zamówienia (E5) i panel klienta (E9). Małe zadania, jedno na PR. Pierwszy klikalny efekt: T-037 → T-042 i T-050 (logowanie do panelu); potem konta klientów (T-044–T-047, T-051, T-053, T-054) i zespół (T-048, T-049, T-052).

| ID | Zadanie | Kto | Status | Zależy od |
|---|---|---|---|---|
| [T-037](tasks/T-037-mail-sending.md) | Mail sending: Spring Mail and Mailpit | Ty | DONE | — |
| [T-038](tasks/T-038-account-module-panel-user.md) | Account module and panel user | Ty | DONE | T-037 |
| [T-039](tasks/T-039-activation-link.md) | Activation link | Ty | DONE | T-038 |
| [T-040](tasks/T-040-local-dev-owner.md) | Local dev data: active owner | Ty | DONE | T-039 |
| [T-041](tasks/T-041-login-codes.md) | Login codes: request and verify | Ty | DONE | T-040 |
| [T-042](tasks/T-042-panel-session-security.md) | Panel login session and protected admin API | Ty | DONE | T-041 |
| [T-043](tasks/T-043-login-rate-limits.md) | Rate limits for login codes | Ty | DONE | T-042 |
| [T-044](tasks/T-044-customer-account-model.md) | Customer account with household members | Ty | REVIEW | T-039 |
| [T-045](tasks/T-045-customer-login.md) | Customer login in the shop | Ty | TODO | T-042, T-044 |
| [T-046](tasks/T-046-customer-sign-up-api.md) | Shop API: customer sign-up | Ty | TODO | T-045 |
| [T-047](tasks/T-047-customer-profile-api.md) | Shop API: profile and household members | Ty | TODO | T-045 |
| [T-048](tasks/T-048-team-invitations-api.md) | Admin API: team list and invitations | Ty | TODO | T-042 |
| [T-049](tasks/T-049-team-roles-api.md) | Admin API: role change and access disable | Ty | TODO | T-048 |
| [T-050](tasks/T-050-panel-login-screen.md) | Admin panel: login and protected area | Claude | TODO | T-042 |
| [T-051](tasks/T-051-shop-login-activation-screens.md) | Shop: login and account activation | Claude | TODO | T-045, T-050 |
| [T-052](tasks/T-052-team-screen.md) | Admin panel: team screen | Claude | TODO | T-049, T-050 |
| [T-053](tasks/T-053-shop-sign-up-screen.md) | Shop: sign-up | Claude | TODO | T-046, T-051 |
| [T-054](tasks/T-054-customer-account-screen.md) | Shop: my account with household members | Claude | TODO | T-047, T-051 |

## Backlog (rozpisane wcześniej)

| ID | Zadanie | Kto | Status | Zależy od |
|---|---|---|---|---|
| [T-055](tasks/T-055-tenant-onboarding.md) | Tenant onboarding | Ty | TODO | — |
| [T-056](tasks/T-056-customer-account-removal.md) | Customer account blocking and removal (GDPR) | Ty | TODO | T-044, E5 |

## Landing page

Cel: strona produktu dla cateringów, która tłumaczy, czym jest platforma, mówi uczciwie, co już działa, i zbiera zgłoszenia do pilotażu. Statyczna, w `landing/`, wdrażana automatycznie (bez backendu). Kolejność: T-034 → T-035 i T-036.

| ID | Zadanie | Kto | Status | Zależy od |
|---|---|---|---|---|
| [T-034](tasks/T-034-landing-page.md) | Product landing page in `landing/` (Astro, content in data files, CI job) | Claude | REVIEW | — |
| [T-035](tasks/T-035-landing-deployment.md) | Cloudflare Pages deployment and domain | Ty | TODO | T-034 |
| [T-036](tasks/T-036-landing-waitlist-privacy.md) | Waitlist submissions and privacy policy | Ty | TODO | T-034 |

## Epiki (pionowe kawałki: backend + frontend; rozpisujemy, gdy dojdziemy)

Kolejność i uzasadnienie: [roadmap.md](roadmap.md).

Każdy epik kończy się czymś, co da się kliknąć. Backend (Ty) dostarcza kontrakt w OpenAPI, frontend (Claude) ekran na jego podstawie.

| Epik | Backend (Ty) | Frontend (Claude) |
|---|---|---|
| E1 — Diety | agregat `Diet` z wariantami (ADR 0014), cena jako `Money`, aktywna/nieaktywna, slug do URL-i; endpointy w `/api/v1/shop` i `/api/v1/admin` | sklep: lista i szczegóły diety z wyborem kaloryczności · panel: zarządzanie dietami i wariantami |
| E2 — Jadłospis | model: dieta → dzień → posiłki, edycja, odczyt na zakres dat | sklep: jadłospis na tydzień · panel: edytor jadłospisu |
| E3 — Zapytania z konta | zapytanie z pozycjami per osoba (ADR 0016), zakłada konto klienta, mail do właściciela | sklep: formularz zapytania · panel: lista zapytań ze statusem |
| E4 — Konta i logowanie | konta właściciela i klienta (ADR 0016): link aktywacyjny, logowanie kodem z maila, osoby na koncie; Spring Security, sesja + CSRF, tenant użytkownika = tenant z hosta | logowanie (sklep i panel), chroniona strefa `/admin`, konto klienta z domownikami |
| E5 — Zamówienia w panelu | `module-order`: właściciel wprowadza ustalone zamówienie (zwykle z zapytania); model do ustalenia przed E3 | panel: tworzenie i edycja zamówień, lista |
| E6 — Lista produkcyjna | zestawienie na dzień: ile jakich posiłków (z zamówień + jadłospisu) | panel: widok dnia, wydruk |
| E7 — Deploy | obraz Docker, ECR, AWS, wysyłka maili (SES), domena, deploy frontu (otwarta decyzja w ADR); CI wcześniej w T-017 | build frontu w pipeline |
| E8 — Powiadomienia | outbox (ADR 0004), mail/SMS do właściciela, przypomnienie klientowi o końcu diety | panel: ustawienia powiadomień |
| E9 — Panel klienta | kalendarz dostaw per osoba, przerwy do godziny granicznej, powiadomienie właściciela | sklep: kalendarz klienta i zgłaszanie przerw |
| E10 — Obserwowalność | logi strukturalne, metryki, tracing, alerty | — |

Kolejność (ADR 0016): E4 → E3 → E5 → E9 → E6 → E7.
