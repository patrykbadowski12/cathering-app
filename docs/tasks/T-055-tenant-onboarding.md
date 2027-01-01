# T-055 — Tenant onboarding

**Status:** TODO · **Etap:** C · **Kto:** Ty · **Zależy od:** — · **ADR:** 0007, 0012, 0016

## Cel
Zakładanie nowego cateringu: wpis na listę obsługiwanych cateringów (slug = subdomena), zespół z właścicielem i mail z linkiem aktywacyjnym na końcu, gdy wszystko działa. Aplikacja rozpoznaje tenanta po subdomenie z bazy zamiast z YAML-a.

## Ustalenia z rozmowy (2027-01-01)
- Jeden tenant = jedna subdomena = jeden zespół.
- Tabela `tenants` jest listą obsługiwanych cateringów; nieznana subdomena → „nie ma takiego cateringu” (404 albo przekierowanie na landing).
- DNS: jeden rekord `*.<domena>` i certyfikat wildcard (E7); osobna konfiguracja tylko dla własnych domen cateringów.
- Na start endpoint uruchamiający onboarding tylko lokalnie; zabezpieczenie i miejsce na serwerze do ustalenia.
- Ponowne wysłanie linku właścicielowi, gdy poprzedni wygaśnie (ręcznie, przez nas).

## Kryteria akceptacji
Do rozpisania, gdy dojdziemy do zadania.
