# CrossCourt Android — build APK-a preko GitHub-a (bez instalacije)

## 1. Proveri URL sajta
Otvori `app/src/main/java/rs/crosscourt/app/MainActivity.kt` (može i u Notepad-u)
i proveri liniju:

    const val BASE_URL = "https://crosscourt.vercel.app"

Ako ti je production domen drugačiji — upiši svoj.

## 2. Napravi novi GitHub repo i pushuj ovaj folder
Na github.com → New repository → nazovi ga npr. `crosscourt-android` (može private).

Zatim u terminalu, iz ovog foldera:

    git init
    git add .
    git commit -m "CrossCourt Android app"
    git branch -M main
    git remote add origin https://github.com/TVOJ_USERNAME/crosscourt-android.git
    git push -u origin main

(isto kao što si radio za sajt, samo drugi repo)

## 3. Sačekaj build
Na GitHub-u otvori repo → tab **Actions** → videćeš "Build APK" kako radi
(žuti krug). Traje 3–6 minuta. Kad postane zelena kvačica — gotovo.

## 4. Skini APK
Klikni na taj završeni build → skroluj dole do sekcije **Artifacts** →
klikni **CrossCourt-APK** → skine se ZIP → unutra je `app-debug.apk`.

## 5. Instaliraj na telefon
Prebaci `app-debug.apk` na telefon (WhatsApp poruka samom sebi, USB, Drive...),
tapni na njega → telefon pita da dozvoliš instalaciju iz nepoznatih izvora →
dozvoli → instaliraj. Na home screenu se pojavi **CrossCourt** ikonica.

## Ponovni build
Svaki sledeći `git push` na main automatski pravi novi APK.
Možeš i ručno: Actions → Build APK → **Run workflow**.

## Bitno
- Vercel Authentication mora biti ISKLJUČEN na projektu sajta,
  inače aplikacija prikazuje Vercel login umesto sajta.
