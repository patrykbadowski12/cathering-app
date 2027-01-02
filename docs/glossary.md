# Słownik domeny (ubiquitous language)

Te same słowa w rozmowie, w kodzie i w bazie. Jeśli nazwa w kodzie różni się od tej tutaj, to jest sygnał do poprawki (albo do aktualizacji słownika).

| Pojęcie (PL) | W kodzie | Znaczenie |
|---|---|---|
| Tenant / catering | `Tenant`, `TenantId` | Firma cateringowa korzystająca z platformy, z własną subdomeną i wyglądem |
| Slug | `slug` | Czytelny identyfikator dla ludzi (`[a-z0-9-]`, np. `brokul`). **Nigdy** nie jest kluczem, służy do logów, URL-i i subdomen (ADR 0008) |
| Dieta | `Diet` | Oferowana dieta tenanta (np. Keto): nazwa, opis, slug, stan (aktywna/nieaktywna) i co najmniej jeden wariant (ADR 0014) |
| Wariant diety | `DietVariant` | Kaloryczność diety z ceną brutto za dzień, np. Keto 1500 kcal za 60 zł. Wszystkie warianty diety mają ten sam jadłospis |
| Cena | `Money` | Kwota brutto w groszach, w PLN. Płatność poza systemem (przelew po ustaleniach z właścicielem) |
| Jadłospis | `MenuDay` (dzień jadłospisu) | Posiłki danej diety na dany dzień, wspólne dla wszystkich jej wariantów. Tworzy go właściciel; dni z przeszłości są tylko do odczytu (ADR 0015) |
| Posiłek | `Meal`, `MealType` | Danie w dniu jadłospisu: typ (śniadanie, II śniadanie, obiad, podwieczorek, kolacja), nazwa, kcal i oznaczenie „wegetariański”. Każdy typ najwyżej raz w dniu |
| Skalowanie porcji | `MenuDay.scaledTo(kcal)` | Przeliczenie kcal posiłków na wybrany wariant tak, by suma dnia była równa kaloryczności wariantu |
| Zapytanie | _do ustalenia_ | Wiadomość klienta końcowego ze sklepu: wybrany wariant diety, kontakt i preferencje. Trafia mailem do właściciela i na listę w panelu |
| Zamówienie | _do ustalenia_ | Ustalona z klientem dostawa diety, wprowadzana przez właściciela w panelu (zwykle na podstawie zapytania) |
| Klient końcowy | `CustomerAccount` | Osoba zamawiająca jedzenie u cateringu (nie nasz klient!) |
| Konto klienta | `CustomerAccount` | Konto klienta końcowego w jednym cateringu: e-mail, imię i nazwisko, telefon, adres dostawy, status (nieaktywne do kliknięcia linku, aktywne) i domownicy |
| Domownik | `HouseholdMember` | Osoba pod kontem klienta, dla której zamawiane są pudełka; tylko imię. Konto ma co najmniej jednego (na start: imię właściciela konta) |
| Adres dostawy | `DeliveryAddress` | Jeden adres domowy konta: ulica, numer domu i lokalu, kod pocztowy `00-000`, miasto, informacje dla kierowcy |
| Telefon | `PhoneNumber` | Numer zapisany z kierunkowym, np. `+48600100200`; numer bez `+` traktujemy jako polski |
| Zespół | `Team` | Osoby z dostępem do panelu cateringu; jeden zespół na tenanta. Pilnuje, by catering miał co najmniej jednego aktywnego właściciela (ADR 0016) |
| Członek zespołu | `TeamMember` | Osoba z dostępem do panelu: e-mail, rola i status (zaproszony, aktywny, wyłączony). Kont się nie usuwa, tylko wyłącza |
| Właściciel | `TeamRole.OWNER` | Członek zespołu z pełnym dostępem, także do zarządzania zespołem; zwykle nasz płacący klient |
| Pracownik | `TeamRole.STAFF` | Członek zespołu z dostępem do panelu bez zarządzania zespołem |
| Adres e-mail | `EmailAddress` | Adres przycięty i zapisany małymi literami; ten sam adres może mieć osobne konta w różnych cateringach |
| Sklep | `/`, `/api/v1/shop` | Publiczna część strony tenanta dla klienta końcowego: diety, jadłospis, zgłoszenie zamówienia (ADR 0012) |
| Panel | `/admin`, `/api/v1/admin` | Część strony tenanta dla zalogowanego właściciela: zamówienia, lista produkcyjna, diety, jadłospisy (ADR 0012) |
| Lista produkcyjna | _do ustalenia (E6)_ | Zestawienie na dany dzień: ile jakich posiłków przygotować, wyliczone z zamówień i jadłospisu |
