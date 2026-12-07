# RMXP Player – RPG Maker XP auf Android

Fork von [BookerRues9/mkxp-z-android-reworked](https://github.com/BookerRues9/mkxp-z-android-reworked)
(GPLv3), das auf [mkxp-z](https://github.com/mkxp-z/mkxp-z) basiert. Ziel: echte
RPG-Maker-XP-Spiele (RGSS1) auf Android-Tablets mit externer Tastatur spielen.
Referenzspiel: **Pokémon Feuergrün** (Shining Advances, Vollversion 3).

## Warum diese Basis?

| Kandidat | Ergebnis der Prüfung (Dez. 2026) |
|---|---|
| mkxp-z (Upstream) | Beste RGSS-Nachbildung, aber kein Android-Build |
| thehatkid/mkxp-z-android | Erster Android-Port, seit 2023 unverändert, kein CI |
| **BookerRues9/mkxp-z-android-reworked** | Aktiv gepflegt, CI baut APKs, auf Gerät mit RGSS1-Spiel durchgespielt, Linux-Build derselben Engine → **gewählt** |

Eine eigene RGSS-Engine wurde bewusst nicht geschrieben: mkxp-z ist eine
ausgereifte Nachimplementierung von RGSS1–3 (Grafik, Tilemap, Fenster, Audio,
Marshal-Datenformate, verschlüsselte Archive).

**Ruby-Version:** mkxp-z führt die Skripte mit Ruby 3.1 aus, nicht mit 1.8.
Ruby 1.8 ist nicht nachgebaut. Die für XP-Spiele relevanten Unterschiede gleicht
`assets/patches/ruby18.rb` aus (siehe unten).

## Änderungen gegenüber dem Reworked-Port

| Datei | Zweck |
|---|---|
| `assets/patches/win32api.rb` | `GetAsyncKeyState`/`GetKeyState`/`GetKeyboardState` liefern den echten Tastaturzustand (vorher immer 0). `SetWindowPos`/`MoveWindow` mit neuer Größe → `Graphics.resize_screen` |
| `mkxp-z/binding/input-binding.cpp` | Neu: `Input.live_key_states` (Tastenzustand auch ohne `Input.update`) und `Input.key_press_events` (Tastendrücke seit dem letzten Aufruf) |
| `mkxp-z/src/eventthread.*` | Protokoll der Tastendrücke (Ringpuffer), damit Bildschirmtastaturen nicht verloren gehen |
| `assets/patches/float_props.rb` | `Sprite#zoom_x/zoom_y/angle`, `Plane#zoom_*` geben exakt den zugewiesenen Wert zurück (RGSS: double, mkxp-z: float) |
| `assets/patches/ruby18.rb` | Ruby-1.8-Verhalten: `Array#to_s` = `join`, `Hash#index`, `Array#nitems/choice/indexes`, `Object#type`, `require "jcode"` |
| `mkxp-z/src/input/keybindings.cpp` | Tastenbelegung aus der Launcher-Konfiguration (`"keyBindings"`) |
| `mkxp-z/src/display/graphics.cpp` | Nach `resize_screen` wird die Bildskalierung sofort neu berechnet (Vollbild/Android) |
| `mkxp-z/src/audio/fluid-fun.cpp`, `jni/Makefile`, `jni/fluidsynth.mk`, `get_deps.sh`, `deps.json` | FluidSynth 2.5 (ohne glib, `osal=cpp11`) für MIDI-Musik in der APK |
| `assets/soundfonts/TimGM6mb.sf2` | General-MIDI-Soundfont (TimGM6mb, GPL-2) |
| `java/.../compat/RmxpCompat.java` | Hängt die Patches, Soundfont, Schriften und Tastenbelegung an die Startkonfiguration |
| `java/.../compat/KeyLayout*.java` | Tastenbelegung (Standard + Editor im Menü ☰ → „Tastatur-Belegung“) |
| `app/build.gradle`, `strings.xml` | App-ID `io.github.rmxpplayer`, Name „RMXP Player“ (kollidiert nicht mit mkxp-z) |
| `tools/compat-test/` | Testumgebung für Kompatibilitätstests auf Linux (Xvfb) |

Der Spielordner wird nie verändert. Schriften, die ein Spiel lose mitliefert
(unter Windows musste man sie installieren, z. B. `PokemonDE.ttf`), werden in
einen eigenen Laufzeitordner kopiert und als zusätzlicher Suchpfad eingebunden.

### Bildschirmtastatur (Handy ohne Tastatur)

Fragt ein Spiel Buchstaben direkt über Win32API ab (z. B. die Namenseingabe
in Feuergrün), öffnet sich automatisch die Android-Bildschirmtastatur und
schließt sich danach wieder. Ihre Tastendrücke kommen sonst zu schnell
(gedrückt und losgelassen im selben Moment) und würden verloren gehen. Sie
werden deshalb gepuffert und dem Spiel einzeln übergeben, Großbuchstaben
mit Shift. Getestet auf Linux mit simulierten Sofort-Tastendrücken (auch
mehrere pro Bild, Rücktaste, Enter). Auf einem echten Handy noch nicht getestet.

### Standard-Tastenbelegung

| Taste(n) | RGSS-Taste | Bedeutung in XP-Spielen |
|---|---|---|
| Pfeiltasten, Numpad 2/4/6/8 | Hoch/Runter/Links/Rechts | Bewegung |
| Z, Enter, Leertaste, C, Numpad-Enter | C | Bestätigen |
| X, Esc, Numpad 0 | B | Abbrechen / Menü |
| Shift (links/rechts) | A | in vielen Spielen: Laufen |
| A / S / D | X / Y / Z | Zusatztasten |
| Q / W | L / R | Seite zurück/vor |

Die Tasten gehen unverändert an die Engine. Spiele, die die Tastatur direkt
abfragen (Namenseingabe), sehen also die echten Tasten. Änderbar über
☰ → „Tastatur-Belegung“. Die Belegung gilt ab dem nächsten Spielstart.

## Kompatibilitätstest: Pokémon Feuergrün (Vollversion 3, 06.01.2011)

**Testaufbau:** Die APK lässt sich in der Entwicklungsumgebung nicht bauen
(kein Zugriff auf Android SDK/NDK). Getestet wurde deshalb die **Linux-Version
derselben Engine** (gleicher Quellcode `app/jni/mkxp-z`, gleiche Patches,
Ruby 3.1.7) unter Xvfb mit Software-OpenGL-ES. Eingaben kamen als echte
X11-Tastaturereignisse (wie eine USB-Tastatur). Die Tonausgabe lief in eine
WAV-Datei. Mit dieser Methode ist das Spiel **nicht** auf dem Galaxy Tab S6
Lite getestet.

Spielstruktur: `Game.exe`, `Game.ini`, `Game.rgssad` (verschlüsselt, 213
Dateien), `Graphics/`, `Audio/` (67 MIDI, 2 OGG BGM; MP3/WAV-Effekte),
`PokemonDE.ttf`. Kein RTP nötig. 120 Skripte, angepasste Standard-Skripte +
eigene Pokémon-Systeme (Kampf, Box, Pokédex, Fliegen, Namenseingabe).

**Statische Prüfung:** Alle 120 Skripte kompilieren unter Ruby 3.x ohne
Syntaxfehler. Kritische Stellen: Win32API (Fenstergröße, Benutzername,
Tastatur), `Array#to_s` bei der Namenseingabe, exakte Float-Vergleiche bei
den Kampfbalken.

| Bereich | Ergebnis | Hinweis |
|---|---|---|
| Spielstart, Intro-Logo, Titelbild | ✅ | 480×320 wie unter Windows |
| Schrift „Pokemon DE“ | ✅ | ohne Patch: Fehlermeldung beim Start, Ersatzschrift |
| Neues Spiel, Intro (Lauftext), Prof. Eich | ✅ | |
| Namenseingabe per Tastatur | ✅ | ohne Patch: **Spiel bleibt hängen**; ohne Ruby-1.8-Patch: Name `["m", "a", "x"]` |
| Bewegung, Kartenwechsel, Türen | ✅ | Haus → Ort → Labor |
| NPC-Gespräche, Dialoge mit Umlauten, `\v[4]`-Name | ✅ | |
| Ingame-Menü (Beutel, Trainerpass, Speichern, Optionen) | ✅ | Menü geöffnet, Speichern getestet |
| Speichern | ✅ | `Save1.rxdata` |
| Laden („Weiter“) nach Neustart | ✅ | Karte, Position, Name, Spielzeit korrekt |
| Kampf: Start, Grafiken, HP-Balken, Befehle, Attacken, Schaden, Gegnerzüge | ✅ | ohne Patch: **Kampf hängt nach der ersten Meldung** |
| Kampf gewonnen, EP-Vergabe, Levelaufstieg mit Statusfenster | ✅ | |
| Kampf verloren → zurück zur Karte | ✅ | |
| MIDI-Musik (z. B. `0_newbarktown.mid`), OGG, Soundeffekte | ✅ | Pegel gemessen; im Android-Build vorher **keine** MIDI-Wiedergabe |
| Tastenbelegung Z = Bestätigen, X = Menü, Esc = Abbrechen | ✅ | |

**Einschränkungen des Tests:**
- Kämpfe wurden über eine Test-Abkürzung gestartet (`tools/compat-test/probe.rb`,
  Truppe 34 „Taubsi Lv10“ und 4 „Taubsi Lv2“). Den Levelaufstieg hat der Test
  durch Setzen der EP herbeigeführt. Im normalen Spielverlauf ist der Test nur
  bis zum Labor gekommen. Den ersten Story-Kampf hat er nicht erreicht.
- Nicht getestet: Pokémon fangen, Box, Pokédex, Fliegen, Läden, Pokémon-Wechsel
  im Kampf, spätere Karten, Pfad mit Rätseln.
- Vollbild-Skalierung: Unter Xvfb ohne Fenstermanager nicht aussagekräftig.
  Der Fix in `graphics.cpp` ist logisch begründet, aber **auf dem Gerät zu
  prüfen**.
- Laufen funktioniert in Feuergrün mit **gedrückter Bestätigen-Taste** (Skript
  `PlayerRennen` fragt `Input::C` ab), nicht mit Shift. Das ist Absicht des
  Spiels.

## APK bauen

Der Build läuft über GitHub Actions (`.github/workflows/android.yml`):
Repository auf GitHub hochladen → Actions → „Android“ → Artefakte
`mkxp-z-*-universal-release.apk` bzw. `*-arm64-v8a-release.apk`. Für das
Galaxy Tab S6 Lite (SM-P610, Exynos 9611) reicht arm64-v8a.

Lokal (Ubuntu 22.04/24.04, NDK r25c, siehe README):
```bash
cd app/jni && ./get_deps.sh && (cd mkxp-z && ./make_xxd.sh) && make ABI=arm64-v8a
cd ../.. && ./gradlew assembleRelease -PmkxpAbis=arm64-v8a
```
Oder mit Docker: `./build.sh arm64-v8a`.

## Kompatibilitätstest wiederholen (Linux)

`tools/compat-test/`: `build-deps.sh` baut die Bibliotheken,
`platforms/linux/build.sh` die Engine, `start.sh` startet das Spiel unter Xvfb,
`k.sh <Taste>` drückt Tasten, `snap.sh <name>` speichert das interne Bild,
`probe.rb` protokolliert Szenen/Zustand nach `probe.log`.
