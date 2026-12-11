# Gondolat – gyors gondolat-rögzítő Android app

## Kontextus (az AI-agentnek)

- A felhasználónak **nulla Kotlin- és app-fejlesztési tapasztalata** van. Minden lépésnél röviden magyarázd el, mit csinálsz és miért. Az Android Studio-s és telefonos teendőket lépésről lépésre írd le.
- Az app **csak saját használatra** készül, Play Store-ba nem kerül. Android Studióból, USB-n vagy Wi-Fi-s debuggal települ a telefonra.
- Célkészülék: **OnePlus 15, OxygenOS 16 (Android 16)**.
- Inspiráció: egy iPhone-os Shortcut, ami egy szövegmezőből 15 perc múlva felugró, fontos Remindert csinált.

## Cél

1–2 szavas vagy mondatos, kidolgozatlan gondolatok (pl. „pokemon kártyák”) **minimális súrlódással** történő rögzítése úgy, hogy kb. 15 perc múlva visszajöjjenek, és addig ne tűnjenek el, amíg a felhasználó ki nem pipálja őket. A gondolatok sorsát a lezárt képernyő értesítései kezelik.

## Funkcionális specifikáció (v1)

1. **Rögzítés**
   - Belépési pont: **Quick Settings csempe** („Gondolat”), lezárt képernyőről is.
   - A csempére bökve egy kis, átlátszó hátterű ablak nyílik egyetlen szövegmezővel. A billentyűzet automatikusan feljön.
   - Enter vagy a küldés gomb menti a gondolatot, és az ablak azonnal bezárul. Üres szövegnél nem történik semmi.
   - Visszagombra vagy az ablakon kívüli koppintásra az ablak mentés nélkül bezárul.
   - Az ablak próbáljon a lezárt képernyő fölött megjelenni (`setShowWhenLocked(true)`). Ha a rendszer csempéről indítva mégis feloldást kér, az elfogadható.

2. **Értesítés**
   - Mentéskor **nincs** azonnali értesítés.
   - **Pontosan 15 perc múlva** megjelenik egy magas prioritású értesítés: hang, rezgés, heads-up, és látszik a lezárt képernyőn is. A szövege maga a gondolat.
   - Egyetlen akciógomb van rajta: **„✓ Kész”**.
   - Nincs snooze gomb.

3. **Elsöprés = vissza 15 perc múlva**
   - Ha a felhasználó elsöpri az értesítést (`deleteIntent`), az app 15 perc múlva újra megjeleníti.
   - Ez a végtelenségig ismétlődik, amíg a gondolat nincs kipipálva.

4. **Kész**
   - A „✓ Kész” gomb eltünteti az értesítést, törli a függő alarmot, és a gondolatot késznek jelöli.
   - Kész gondolat soha többé nem kerül újra értesítésbe.

5. **Több gondolat**
   - Minden gondolat külön értesítés, saját ID-val. Az Android csoportosítsa őket (notification group + summary).

6. **Lista nézet** (az app ikonjára bökve nyílik)
   - Felül a nyitott gondolatok, alattuk a kipipáltak áthúzva. Mindkét csoport időrendben, a legújabb felül. Minden elemnél látszik a rögzítés ideje.
   - Egy elemre bökve ki lehet pipálni, ugyanaz a logika fut le, mint a „✓ Kész” gombnál: az értesítés és az alarm is eltűnik. Kipipált elem visszanyitása nem kell a v1-be.
   - **„Kész elemek törlése”** gomb: csak a kipipáltakat törli, megerősítés után. Máshol nincs törlés.

7. **Adat**: csak lokálisan tárolódik. Nincs fiók, nincs szinkron, nincs internet-engedély.

## Nem része a v1-nek

Snooze-választó, Obsidian-export, megosztás menü, widget, lebegő buborék, szinkron, időkódok a szövegben (`+60`).

## Technikai irányelvek

- **Nyelv/UI:** Kotlin + Jetpack Compose, Material 3, single-module projekt.
- **SDK:** `minSdk 29`, `targetSdk`/`compileSdk` az aktuálisan elérhető legfrissebb stabil verzió.
- **Tárolás:** Room. Egy tábla: `id`, `text`, `createdAt`, `done`, `doneAt`, `nextFireAt`.
- **Időzítés:** `AlarmManager.setExactAndAllowWhileIdle`. Engedély: `USE_EXACT_ALARM` (saját használatú app, nem megy Play-re) vagy `SCHEDULE_EXACT_ALARM` + futásidejű ellenőrzés. Válaszd a megbízhatóbbat, és indokold. A WorkManager **nem** megfelelő, mert nem pontos.
- **Értesítés:** külön notification channel `IMPORTANCE_HIGH` fontossággal, `POST_NOTIFICATIONS` futásidejű engedélykéréssel az első induláskor. A `deleteIntent` és a „Kész” akció egy `BroadcastReceiver`-hez menjen. A PendingIntent-ek legyenek egyediek gondolatonként.
- **Quick Settings csempe:** `TileService`. API 34+ esetén `startActivityAndCollapse(PendingIntent)`, régebbin az Intent-es változat.
- **Rögzítő ablak:** külön, átlátszó/dialógus témájú Activity, `excludeFromRecents`, saját `taskAffinity`, hogy ne hozza előre a lista-nézetet.
- **Újraindítás:** `BOOT_COMPLETED` (és lehetőleg `MY_PACKAGE_REPLACED`) receiverrel az összes nyitott gondolat alarmját újra kell ütemezni. Ha egy alarm a múltban lenne, azonnal jelenjen meg az értesítés.
- **OnePlus-specifikus:** az OxygenOS agresszíven leállítja a háttérben futó appokat. Az első induláskor az app jelezze, ha akkumulátor-optimalizálás alatt áll, és egy gombbal vigyen a megfelelő beállításhoz (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`). A README-ben legyen leírva a kézi beállítás is: Akkumulátor → Nem korlátozott, automatikus indítás engedélyezése.

## Elvárt kimenet

1. A teljes, Android Studióban megnyitható és buildelhető projekt.
2. `README.md` magyarul, kezdőknek:
   - Android Studio telepítése, és a projekt megnyitása.
   - Fejlesztői mód és USB- vagy vezeték nélküli hibakeresés bekapcsolása a OnePlus 15-ön.
   - Futtatás a telefonon (Run).
   - A csempe hozzáadása a gyorsbeállítás-panelhez.
   - Az engedélyek és az akkumulátor-beállítás.
3. Kézi tesztlista:
   - rögzítés lezárt képernyőről;
   - 15 perces értesítés;
   - elsöprés → visszajön;
   - Kész gomb az értesítésen és a listában;
   - több gondolat egyszerre;
   - telefon újraindítása függő gondolattal;
   - „Kész elemek törlése”.

Teszteléshez érdemes egy debug-kapcsoló, amivel a 15 perc 1 percre rövidíthető.
