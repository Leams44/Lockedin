# 🔒 Locked In

Android appka na dni bez alkoholu.

- **Widget** na ploche – počet dní bez alkoholu, o polnoci sa pripočíta deň. Ťuknutím sa otvorí appka.
- **Ranná notifikácia** (predvolene 7:30) – motivačná správa. Notifikácia visí, kým sa v appke nezamkneš – tlačidlo **🔒 Som locked in** treba **podržať 2 sekundy**.
- **Večerná pripomienka** (predvolene 21:00) – journal, urge alebo ťažký moment.
- **Zápisy** – journal, urges (sila 1–10 + spúšťač) a ťažké momenty. História s možnosťou mazania.
- **Záloha** – „Uložiť zálohu“ vytvorí jeden súbor (napr. na Google Drive). Na novom telefóne ho načítaš cez „Obnoviť zo zálohy“ a máš späť počítadlo, rekord, locked-in dni aj zápisy.
- **Relaps** – „začať odznova“ vynuluje počítadlo, rekord ostane uložený.

Všetky dáta sú len v telefóne (nič sa nikam neposiela).

---

## Možnosť A: Android Studio (odporúčané)

1. Stiahni a nainštaluj **Android Studio**: https://developer.android.com/studio
2. Rozbaľ `LockedIn.zip`.
3. V Android Studiu: **File → Open** → vyber priečinok `LockedIn`.
4. Počkaj, kým dobehne „Gradle sync“ (prvýkrát to stiahne veľa vecí, môže trvať 5–10 min).
   Ak sa objaví ponuka na upgrade (AGP Upgrade Assistant), môžeš ju zatiaľ ignorovať.
5. Na telefóne zapni **režim vývojára**: Nastavenia → Informácie o telefóne → 7× ťukni na „Číslo zostavy“.
6. V **Možnostiach pre vývojárov** zapni **Ladenie cez USB**.
7. Pripoj telefón káblom, povoľ ladenie na telefóne.
8. V Android Studiu hore vyber svoj telefón a stlač zelené ▶ **Run**.

Appka sa nainštaluje a spustí.

## Možnosť B: GitHub (bez Android Studia)

1. Vytvor nový repozitár na GitHube a nahraj doň obsah priečinka `LockedIn`.
2. Choď na záložku **Actions** – build sa spustí sám (alebo ťukni „Run workflow“).
3. Po ~5 min otvor dokončený beh → dole v **Artifacts** stiahni `LockedIn-apk`.
4. Rozbaľ, pošli si `app-debug.apk` do telefónu a nainštaluj (telefón sa spýta na povolenie inštalácie z neznámych zdrojov).

---

## Po inštalácii

1. **Povoľ notifikácie**, keď sa appka spýta.
2. V nastaveniach appky nastav **„Bez alkoholu od“** – dátum, kedy si prestal.
3. Pridaj widget: podrž prst na ploche → **Widgety** → **Locked In** → potiahni na plochu.
4. Ťukni **„Vyskúšať rannú notifikáciu“**, nech vidíš, že to funguje.
5. **Dôležité pri Samsung / Xiaomi / Huawei:** nastav appke batériu na **„Neobmedzené“**
   (Nastavenia → Aplikácie → Locked In → Batéria), inak môže systém notifikácie zabíjať.

## Ako to funguje (pre zvedavých)

| Súbor | Čo robí |
|---|---|
| `Store.kt` | ukladá dáta (dátum začiatku, locked-in dni, zápisy v `entries.json`) |
| `Scheduler.kt` | plánuje budíky – polnoc, ráno, večer (`AlarmManager`) |
| `Receivers.kt` | čo sa stane, keď budík zazvoní / po reštarte telefónu |
| `Notifs.kt` | ranná a večerná notifikácia |
| `CounterWidget.kt` | widget na ploche |
| `Messages.kt` | motivačné texty a míľniky (1, 7, 30, 100… dní) – **pokojne si ich prepíš** |
| `MainActivity.kt` | hlavná obrazovka |
| `EntryActivity.kt` | nový zápis |
| `HistoryActivity.kt` | história zápisov |
| `res/layout/*.xml` | vzhľad obrazoviek |

Step by step – day by day. 💪
