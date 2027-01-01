# T-040 — Local dev data: active owner

**Status:** REVIEW · **Etap:** A / E4 · **Kto:** Ty · **Zależy od:** T-039 · **ADR:** 0016

## Cel
Lokalnie da się zalogować do panelu bez onboardingu: przy starcie aplikacji w profilu `local` tenant z YAML-a dostaje zespół z aktywnym właścicielem.

## Decyzje (2027-01-01)
- Zakładanie cateringu (tabela tenantów, subdomeny, zespół z właścicielem, mail z linkiem) odkładamy do osobnego zadania: [T-055](T-055-tenant-onboarding.md). Tenant nadal pochodzi z YAML-a.
- Tylko profil `local`: jeśli tenant nie ma zespołu, powstaje zespół z od razu aktywnym właścicielem (bez linku aktywacyjnego). Adres z `catering.dev.owner-email`, domyślnie `owner@catering.local`.
- Istniejący zespół zostaje bez zmian; na serwerze nic się nie uruchamia.

## Kryteria akceptacji
- [x] Pierwszy start w profilu `local` tworzy zespół z aktywnym właścicielem; kolejne starty niczego nie zmieniają (test + sprawdzone lokalnie).
- [x] Log bez adresu e-mail.
- [x] `./gradlew build` zielony.
- [ ] CI zielone.
