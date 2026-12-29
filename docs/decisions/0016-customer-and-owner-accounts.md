# 0016 — Customer and panel accounts: passwordless login, team roles, households, inquiry from an account

**Status:** Accepted · **Data:** 2026-12-29 · **Wdrożenie:** E4, E3, E9 · **Zmienia kolejność:** roadmapa Etapu A

## Kontekst
Roadmapa zakładała, że klient wysyła anonimowe zapytanie (E3), właściciel wpisuje zamówienie w panelu (E5), a klient dostaje do niego tylko link z maila (E9). Konta klientów były w backlogu. Przegląd konkurencji pokazał, że panel klienta z kalendarzem dostaw i przerwami to w cateringach standard. Gdyby konta powstały po zapytaniach i zamówieniach, istniejące dane trzeba by dopasowywać do kont po adresie e-mail (literówki, wspólne adresy, kilka adresów jednej osoby).

W małym cateringu cena i szczegóły są często do dogadania, więc zamówienie z natychmiastową płatnością nie pasuje na start. Często jedna osoba zamawia dla całego domu, a domownicy mają różne diety.

Rozważane opcje:
- **Kolejność:** (A) obecna roadmapa, konta po deployu; (B) od razu sklep z kontem, zamówieniem i płatnością; (C) najpierw konta, potem zapytanie z konta, zamówienia i panel klienta, płatności po deployu.
- **Logowanie:** hasło (z resetem), kod jednorazowy na maila, kod SMS, logowanie przez Google.
- **Domownicy:** osobne konto dla każdej osoby, wspólny dostęp kilku osób do jednego konta, osoby jako profile w jednym koncie.

## Decyzja
- **Kolejność C:** najpierw konta (właściciel i klient), potem zapytanie z konta, zamówienia, panel klienta z kalendarzem; płatności po pierwszym deployu.
- **Bez haseł.** Konto aktywuje link wysłany na e-mail. Logowanie: e-mail, potem jednorazowy kod wysłany na ten e-mail. Nie ma resetu hasła, bo nie ma haseł. Kod SMS i logowanie przez Google mogą dojść później jako dodatkowe sposoby.
- **Ten sam mechanizm logowania dla właściciela i klienta;** różnią się rolą i obszarem (`/admin` i panel klienta w sklepie). Konto właściciela nie powstaje przez rejestrację w sklepie.
- **Zespół w panelu:** konta panelu i konta klientów są osobne (ten sam e-mail może mieć oba). Role na start: **właściciel** (wszystko i zarządzanie zespołem) i **pracownik** (wszystko poza zespołem); węższe role (kuchnia, kierowca) dojdą z ich ekranami. Właściciel zaprasza osoby mailem (link aktywacyjny) i może wyłączyć dostęp; konta się nie usuwa, wyłączenie kończy sesje, a catering zawsze ma co najmniej jednego aktywnego właściciela.
- **Pierwszy właściciel** w Fazie 1 powstaje z konfiguracji przy starcie aplikacji (e-mail z ustawień, link aktywacyjny), w Etapie C z samoobsługowej rejestracji cateringu.
- **Konto klienta należy do jednego cateringu (tenanta).** Ten sam e-mail w dwóch cateringach to dwa niezależne konta; klient nie widzi, że cateringi działają na wspólnej platformie.
- **Zapytanie zakłada konto:** klient podaje dane kontaktowe i pozycje zapytania; w jednym kroku powstaje zapytanie i nieaktywne konto, a na e-mail idzie link aktywacyjny.
- **Domownicy:** jedno konto zarządza jedna osoba. Konto ma listę osób (profil z imieniem, bez własnego logowania); domyślnie jedną, właściciela konta. Zapytanie i zamówienie mają pozycje przypisane do osób (osoba, dieta, wariant, termin).
- **Cena ustalana przez właściciela:** zapytanie nie jest zamówieniem. Właściciel kontaktuje się z klientem i zamienia zapytanie w zamówienie z uzgodnioną ceną, która może różnić się od cennika.
- **Minimum danych wrażliwych:**
  - płatności (gdy przyjdą) wyłącznie przez stronę operatora (np. link do zapłaty na uzgodnioną kwotę); przechowujemy tylko identyfikator i status płatności, nigdy danych kart ani kont;
  - o domownikach tylko imię;
  - alergii i innych danych o zdrowiu nie zbieramy w ustrukturyzowanych polach (osobna decyzja przy alergenach z backlogu); klient może dopisać uwagę do zapytania.

## Konsekwencje
- E4 obejmuje konta klientów, a nie tylko logowanie właściciela; jest większy, ale reszta Etapu A na nim stoi. Potrzebna wysyłka maili już w E4 (lokalnie Mailpit), a nie dopiero w E3.
- E3 wymaga konta; formularz zapytania przestaje być anonimowy, co ogranicza też spam. E9 (link z maila do zamówienia) zastępuje panel klienta i wchodzi do Etapu A.
- Bezpieczeństwo przenosi się z haseł na kody i linki: krótkie czasy ważności, jednorazowość, limity prób i wysyłek, przechowywanie wyłącznie skrótów. Szczegóły w zadaniach E4.
- Zapytanie z adresem e-mail, który ma już konto, nie może po cichu trafić do tego konta (ktoś mógłby podać cudzy adres); wymaga potwierdzenia przez właściciela adresu. Szczegóły w E3.
- Pozycje na osoby trafią na listę produkcyjną (E6), a później na etykiety, więc model zamówienia (E5) od początku ma osobę w pozycji.
- Utrata dostępu do skrzynki e-mail oznacza utratę dostępu do konta; zmiana adresu przez właściciela cateringu lub przez klienta po zalogowaniu.
