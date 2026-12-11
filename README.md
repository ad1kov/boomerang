<p align="center"><img src="docs/icon-512.png" width="128" alt="Boomerang ikon"></p>

# Boomerang

Gyors gondolat-rögzítő Android app. Lehúzod az értesítési panelt, rábökve a **Boomerang**
csempére beírsz pár szót (pl. „pokemon kártyák”), és Entert nyomsz. **15 perc múlva** a gondolat
értesítésként visszajön. Ha elsöpröd, újabb 15 perc múlva megint visszajön, egészen addig,
amíg meg nem nyomod rajta a **„✓ Kész”** gombot.

Csak saját használatra készült: nincs fiók, nincs szinkron, nincs internet-engedély, minden a
telefonon marad.

---

## 1. Android Studio telepítése

Az Android Studio a Google hivatalos fejlesztőkörnyezete. Ebben nyílik meg a projekt, és ez
telepíti az appot a telefonra.

1. Töltsd le innen: <https://developer.android.com/studio>.
   - Arch Linuxon egyszerűbb az AUR-ból: `yay -S android-studio` (vagy a JetBrains Toolboxszal).
2. Indítsd el. Az első indításkor egy telepítő varázsló fogad: válaszd a **Standard** beállítást,
   és fogadd el a licenceket. Ez letölti az Android SDK-t (pár GB, eltarthat egy darabig).

## 2. A projekt megnyitása

1. Android Studio → **File → Open…** → válaszd ki ezt a mappát (`boomerang`).
2. Ha megkérdezi, hogy megbízol-e a projektben, válaszd a **Trust Project** gombot.
3. Alul egy folyamatjelző mutatja a **Gradle sync**-et. Ez letölti a szükséges könyvtárakat, és
   az első alkalommal több percig is tarthat. Ha kész, a bal oldali fában megjelenik az `app` modul.
   - Ha hiányzó SDK-platformra panaszkodik (pl. „Android SDK Platform 37.2”), kattints a
     hibaüzenetben lévő **Install** linkre.

> **Mi micsoda a projektben?**
> - `app/src/main/java/hu/kadam/boomerang/`: a Kotlin forráskód
>   - `ui/CaptureActivity.kt`: a csempéről nyíló kis beviteli ablak
>   - `ui/MainActivity.kt`: a lista nézet
>   - `tile/CaptureTileService.kt`: a gyorsbeállítás-csempe
>   - `core/ThoughtRepository.kt`: a teljes logika (mentés, kész, elsöprés, újraütemezés)
>   - `core/Notifier.kt`: az értesítések
>   - `core/AlarmScheduler.kt`: a pontos időzítés
>   - `receiver/`: az ébresztőt, a gombokat és az újraindulást fogadó részek
>   - `data/`: az adatbázis (Room)
> - `app/src/main/AndroidManifest.xml`: az app „személyi igazolványa” (engedélyek, részek)
> - `app/src/main/res/`: ikonok, szövegek, témák

## 3. Fejlesztői mód és hibakeresés a OnePlus 15-ön

Az appot a Studio „hibakereső” (debug) kapcsolaton keresztül telepíti a telefonra. Ezt egyszer kell
bekapcsolni.

### Fejlesztői mód bekapcsolása

1. **Beállítások → A készülékről** (*About device*) → **Verzió** (*Version*).
2. Bökj a **Buildszám** (*Build number*) sorra **7-szer**, amíg ki nem írja: „Ön már fejlesztő”.
   A telefon kérheti a PIN-kódodat.
3. Megjelenik egy új menü: **Beállítások → Rendszer és frissítések → Fejlesztői beállítások**
   (*System & updates → Developer options*).

### A) USB-s hibakeresés (a legegyszerűbb)

1. Fejlesztői beállítások → kapcsold be: **USB-hibakeresés** (*USB debugging*).
2. Dugd be a telefont USB-kábellel a gépbe.
3. A telefonon felugrik: „Engedélyezed az USB-hibakeresést?” → pipáld be a **Mindig engedélyezd
   erről a számítógépről** opciót → **Engedélyezés**.
4. Linuxon, ha a Studio nem látja a telefont, telepítsd az udev-szabályokat: Arch-on
   `sudo pacman -S android-udev`, majd húzd ki és dugd vissza a kábelt.

### B) Vezeték nélküli hibakeresés (Wi-Fi)

A telefonnak és a gépnek ugyanazon a Wi-Fi-hálózaton kell lennie.

1. Fejlesztői beállítások → **Vezeték nélküli hibakeresés** (*Wireless debugging*) → bekapcsolás.
2. Android Studio: a felső eszközválasztó legördülőben → **Pair Devices Using Wi-Fi**.
3. A telefonon: Vezeték nélküli hibakeresés → **Eszköz párosítása QR-kóddal** → olvasd be a Studio
   által mutatott QR-kódot.

## 4. Futtatás a telefonon

1. A Studio tetején, az eszközválasztóban válaszd ki a telefonodat (pl. „OnePlus CPH…”).
2. Mellette a konfiguráció legyen **app**.
3. Nyomd meg a zöld **▶ Run** gombot (vagy `Shift+F10`).
4. Az első build pár percig tart. Utána az app települ, és elindul a telefonon.

Az app ettől kezdve a telefonon marad, a kábel kihúzható. Ha módosítod a kódot, újra a ▶ gombbal
frissítheted.

## 5. A csempe hozzáadása a gyorsbeállításokhoz

1. Húzd le kétszer az értesítési panelt, hogy a teljes gyorsbeállítás-rács látszódjon.
2. Bökj a **ceruza / szerkesztés** ikonra.
3. Keresd meg a **Boomerang** csempét (bumeráng ikon), és húzd fel az aktív csempék közé, lehetőleg
   az első sorba, hogy egyetlen lehúzással elérhető legyen.
4. Kész: rábökve megnyílik a beviteli ablak, és feljön a billentyűzet.

## 6. Engedélyek és akkumulátor (fontos!)

### Értesítések

Az első indításkor az app engedélyt kér az értesítésekhez: válaszd az **Engedélyezés** gombot.
Ha véletlenül elutasítottad, a lista tetején megjelenik egy piros sáv, amelynek gombja a megfelelő
beállításhoz visz.

OnePlus-on ellenőrizd azt is, hogy az értesítések **felugróként** és a **lezárt képernyőn** is
megjelenhetnek:
**Beállítások → Értesítések és állapotsor → Értesítések kezelése → Boomerang → Visszatérő
gondolatok**. Itt legyen bekapcsolva a **Lebegő értesítések / Banner**, a **Lezárási képernyő**,
a **Hang** és a **Rezgés**.

### Akkumulátor-optimalizálás (OxygenOS)

Az OxygenOS agresszíven leállítja a háttérben futó appokat. Emiatt az értesítések késhetnek, vagy
el is maradhatnak. Ha az app optimalizálás alatt áll, a lista tetején egy sáv jelzi, és a gombjával
egy kattintással kikapcsolhatod.

Biztonság kedvéért állítsd be kézzel is:

1. **Beállítások → Alkalmazások → Alkalmazáskezelés → Boomerang**.
2. **Akkumulátorhasználat** (*Battery usage*):
   - válaszd a **Nem korlátozott** (*Unrestricted*) / **Háttértevékenység engedélyezése** opciót;
   - kapcsold be az **Automatikus indítás engedélyezése** (*Allow auto launch*) kapcsolót.
3. Opcionális: a legutóbbi appok listájában az app kártyáját lefelé húzva vagy a menüjéből
   **zárolhatod**, hogy a „mindent bezár” gomb se lője ki.

A menüpontok neve OxygenOS-verziónként kicsit eltérhet. Ha nem találod őket, a Beállítások
keresőjébe írd be: „automatikus indítás”, illetve „akkumulátor-optimalizálás”.

## 7. Teszt mód: 1 perc 15 helyett

A Studióból futtatott (debug) appban a lista alján van egy **„Teszt mód: 15 perc helyett 1 perc”**
kapcsoló. Bekapcsolva minden új gondolat és minden elsöprés után 1 perc múlva jön az értesítés.
A már időzített gondolatokra ez nem hat vissza. A kapcsoló csak debug buildben látszik.

---

## Kézi tesztlista

Kapcsold be a teszt módot, hogy ne kelljen 15 percet várni (a végén egyszer érdemes 15 perccel
is kipróbálni).

- [ ] **Rögzítés lezárt képernyőről**: zárd le a telefont, kapcsold be a kijelzőt, húzd le a
      panelt, és bökj a Boomerang csempére. Megnyílik az ablak (a rendszer kérhet feloldást, ez
      rendben van), és feljön a billentyűzet. Írj be valamit, nyomj Entert: az ablak bezárul, és
      **nem** jön azonnali értesítés.
- [ ] **Üres mentés**: az ablakban üres szöveggel Enter → nem történik semmi.
- [ ] **Bezárás mentés nélkül**: vissza gomb, illetve a sötét háttérre koppintás → bezárul, és
      nem kerül be semmi a listába.
- [ ] **Visszatérés**: 1 (vagy 15) perc múlva hanggal és rezgéssel felugró értesítés jön, a
      gondolat szövegével. Lezárt képernyőn is látszik.
- [ ] **Elsöprés → visszajön**: söpörd el az értesítést. 1 (vagy 15) perc múlva újra megjelenik.
      Próbáld ki a „Mindet törli” gombbal is.
- [ ] **Kész az értesítésen**: nyomd meg a „✓ Kész” gombot. Az értesítés eltűnik, a listában
      áthúzva jelenik meg, és többé nem jön vissza.
- [ ] **Kész a listában**: egy nyitott gondolatra bökve a listában kipipálódik, és ha épp látszott
      az értesítése, az is eltűnik. Később sem jön vissza.
- [ ] **Több gondolat**: rögzíts 3 gondolatot gyors egymásutánban. Mind külön értesítésként jön,
      egy csoportba fogva. Egyenként kipipálhatók és elsöpörhetők.
- [ ] **Újraindítás**: rögzíts egy gondolatot, és még a visszatérése előtt indítsd újra a telefont.
      Feloldás után időben megjön (ha az idő már lejárt, azonnal). Egy éppen látható értesítés
      újraindítás után szintén visszajön.
- [ ] **Kész elemek törlése**: a lista alján a gomb rákérdez, megerősítés után csak a kipipáltak
      törlődnek, a nyitottak megmaradnak.
- [ ] **Lista sorrend**: felül a nyitottak, alattuk a kipipáltak, mindkettő a legújabbal kezdve,
      a rögzítés idejével.

---

## Technikai döntések (röviden)

- **Pontos időzítés: `USE_EXACT_ALARM`.** Ezt az engedélyt telepítéskor automatikusan megkapja az
  app, és a felhasználó sem tudja véletlenül visszavonni. A `SCHEDULE_EXACT_ALARM`-ot Android 14
  óta alapból megtagadja a rendszer, így futás közben külön engedélyt kellene kérni hozzá.
  A Play Store csak óra- és naptár-appoknak engedi a `USE_EXACT_ALARM`-ot, de ez az app oda nem
  kerül. A WorkManager nem jó ide, mert nem pontos.
- **`setAlarmClock` a `setExactAndAllowWhileIdle` helyett.** A OnePlus 15-ön mérve az OxygenOS a
  „pontos” ébresztőket is késleltette (1 perces időzítésnél 45 mp-et, 15 percesnél ez akár 11 perc
  lenne). Az ébresztőóra-típusú ébresztőt a rendszer nem tolja el. Mellékhatás: amíg van úton lévő
  gondolat, a státuszsávon egy kis ébresztőóra-ikon látszik.
- **Egyetlen ébresztő.** Nem gondolatonként állítunk be ébresztőt, hanem mindig csak a legközelebb
  esedékes gondolatra. Amikor megszólal, az összes esedékes gondolatot megjeleníti, és beállítja a
  következőt. Ennek oka, hogy mélyalvás (Doze) közben az Android appenként ritkítja a pontos
  ébresztőket, így sok külön ébresztő késhetne.
- **Önjavítás.** Újraindításkor, app-frissítéskor és a lista megnyitásakor az app átnézi a nyitott
  gondolatokat. Ami esedékes, de nem látszik, azt azonnal megjeleníti, a többinek újra beállítja az
  ébresztőt.
- **Adat:** Room-adatbázis egyetlen `thoughts` táblával (`id`, `text`, `createdAt`, `done`, `doneAt`,
  `nextFireAt`).
- **Ikonok:** az Android-erőforrások az `app/src/main/res/` mappában vannak, a szerkeszthető SVG-források
  a `docs/icon-src/` mappában.
