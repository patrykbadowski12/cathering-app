# T-036 — Landing page: waitlist submissions and privacy policy

**Status:** TODO · **Etap:** Landing · **Kto:** Ty · **Zależy od:** T-034 · **ADR:** —

## Cel
Zgłoszenia z formularza trafiają do Ciebie (mail i lista), a strona ma politykę prywatności zgodną z tym, jak zbieramy dane.

## Decyzje na start
- Usługa formularzy (np. Formspree, Tally) albo mała funkcja na Cloudflare wysyłająca mail.
- Administrator danych (osoba czy firma), adres kontaktowy, okres przechowywania zgłoszeń.
- Ochrona przed spamem (pole-pułapka, limit, captcha usługi).

## Kryteria akceptacji
- [ ] Adres formularza w `site.json`; zgłoszenie testowe dochodzi mailem.
- [ ] Polityka prywatności bez miejsc do uzupełnienia: administrator, cel, podstawa, okres, odbiorcy (usługa formularzy), prawa osoby.
- [ ] Ochrona przed spamem działa i nie utrudnia wysłania formularza ludziom.
