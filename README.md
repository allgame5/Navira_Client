# Navira Client

Fabric-Mod mit HUD, PvP-Anzeigen, Optik und Werkzeugen im Stil des [Navira Launchers](https://navira.codeflash.eu/) und von [NaviraMENUS](https://github.com/allgame5/NaviraMENUS).
**Eine einzige Datei** für Minecraft **1.21 bis 26.4.1**. Nötig sind Fabric und die [Fabric API](https://modrinth.com/mod/fabric-api).

Der Client ist eine eigenständige Mod. Liegt [NaviraCORE](https://github.com/allgame5/NaviraCORE/releases/latest) daneben, klinkt er sich dort ein: Einstellungen und Design gleichen sich mit dem Launcher und anderen PCs ab, und das Navira-Logo erscheint auch bei anderen Spielern.

## Herunterladen

[**NaviraCLIENT.jar** unter Releases](https://github.com/allgame5/Navira_Client/releases/latest) holen und in den Ordner `mods` legen. Im Spiel öffnet die **rechte Umschalttaste** das Menü, im ESC-Menü der Knopf **Navira Client**.

## Funktionen

| Bereich | Enthalten |
| --- | --- |
| HUD | FPS, CPS, Tastenanzeige, Rüstung, Trankeffekte, Koordinaten, Ping, Geschwindigkeit, Uhrzeit, Himmelsrichtung, Arbeitsspeicher, Haltbarkeit, Tag und Zeit, Spielzeit, Biom, Server, Spieler online, Lichtlevel, Blickwinkel, Chunk, Hunger und Sättigung, Erfahrung, Totem-Zähler, Inventar, Server-TPS, FPS-Tief, Ressourcenpakete, Wetteranzeige, Todeszähler, Strecke, Notizzettel, Item in der Hand, Block-Info, Elytra-HUD, Pferdewerte |
| PvP | Trefferfarbe, Combo-Zähler, Schadensanzeige, Fadenkreuz, Reichweite, Angriffs-Abklingzeit, Trefferklang, Ziel-Anzeige, Kill-Zähler, Pfeilzähler, Item-Abklingzeit, Spannen und Essen, Kampfstatistik, Totem-Warnung, Pfeil-Warnung, Hitboxen, TNT-Timer |
| Optik | Fullbright, Namensschilder, Navira-Logo bei allen, die auch mit dem Client spielen, Tageszeit, Wetter, Partikel, Item-Physik, Schadensfarbe, Nebel, Block-Markierung, Flügel, Ruhige Kamera, Aufgeräumtes HUD, Weniger Feuer, Freie Sicht ohne Kürbisrand, Keine Totem-Animation, Ruhige Hinweise, Ping als Zahl, Freunde hervorheben |
| Nützliches | Auto GG, Neu verbinden, Wegpunkte, Chat anpassen, Auto Text, Screenshots, Rüstungswarnung, Zoom, Freelook, Item-Zähler, Dauersprint, Dauerschleichen, Lebenswarnung, Stoppuhr, Koordinaten kopieren, Sofort wiederbeleben, Freundschaftsanfrage, Countdown, Lag-Warnung, Inventar voll, Werkzeug-Warnung, Sparmodus im Hintergrund, Chat-Filter, Chat-Ton, Beim Beitreten, Aufgesammelt, Pausen-Erinnerung, Position teilen, Nacht-Hinweis |
| Aussehen | Zwanzig Stile für jede Anzeige einzeln: Navira, Glas, Streifen, Neon, Verlauf, Kontur, Pille, Minimal, Cyber, Hell, Vanilla, Inventar, Tooltip, Weich, Kopfleiste, Ecken, Glut, Gold, Eis, Mitternacht. Die drei Vanilla-Stile benutzen auch die Schrift von Minecraft. Dazu Akzentfarbe, Deckkraft und Größe von 50 bis 300 % |
| Client | Startseite mit Favoriten und vier fertigen Paketen (PvP, Survival, Bauen, Minimal), Spielerliste, Suche, HUD-Editor, Einstellungen je Funktion, Tasten, Profile, Weitergeben als Text, Designs, Hinweise, Befehle |

Design und Einstellungen gelten in jeder Instanz auf diesem PC, mit NaviraCORE auch auf anderen.

## Bedienung

- **Menü:** Schalter an der Karte oder Rechtsklick schaltet um, ein Klick auf die Karte öffnet die Einstellungen. Einfach lostippen sucht.
- **Favoriten:** Der Stern an jeder Funktion legt sie auf die Startseite.
- **Pakete:** legen ein eigenes Profil an, dein bisheriges bleibt unverändert.
- **Freunde:** Mit dem Mausrad auf einen Spieler klicken, fertig. `G` öffnet die Liste aller, die hier Navira Client oder NaviraSOCIALS benutzen, dort genügt ein Klick. Auch `.friend <name>` geht. Kommt eine Anfrage an, nimmst du sie mit `G` an. Dafür muss [NaviraSOCIALS](https://github.com/allgame5/NaviraSOCIALS/releases/latest) installiert sein. Wer nur NaviraSOCIALS hat, erscheint ab NaviraSOCIALS 1.9.0.
- **HUD-Editor:** ziehen verschiebt, die vier Ecken oder das Mausrad ändern die Größe. Ein Klick zeigt eine Leiste mit Stil, Größe, Einstellungen, Zurücksetzen und Ausschalten. Rechtsklick öffnet die Einstellungen, `Tab` wechselt den Stil, `Entf` schaltet aus, Pfeiltasten verschieben fein.
- **Stil für alle:** Seite „Design“ im Menü.
- **Tasten am Anfang:** `C` Zoom, `M` Wegpunkt speichern, `G` Freundschaftsanfrage, linke Alt-Taste Freelook, `H` Stoppuhr, `U` Koordinaten kopieren (die letzten drei nur wenn eingeschaltet).

Befehle im Chat gehen nie an den Server:

```
.help                       .toggle <modul>             .bind <modul> <taste|none>
.profile <name>             .theme <name>               .wp add|remove|list <name>
.config export|import|reset .friend <name>              .calc <rechnung>
.hud                        .menu
.perf                       (gemessener eigener Verbrauch)
```

## Verbrauch

- Ausgeschaltete Funktionen laufen nicht mit. Nur die eingeschalteten stehen in den Listen, die je Bild und je Tick durchlaufen werden.
- Texte und Größen werden höchstens zwanzigmal in der Sekunde berechnet, je Bild wird nur noch gezeichnet.
- Gespeichert wird gesammelt in einem eigenen Thread, der sich danach beendet. Mitten im Spiel wird nichts von der Festplatte gelesen.
- Jeder Build misst den Verbrauch in jeder Minecraft-Version, siehe `ergebnis.txt` je Version im Zweig [ergebnis](https://github.com/allgame5/Navira_Client/tree/ergebnis). Die Testrechner haben keine Grafikkarte, echte PCs sind deutlich schneller.

## Gut zu wissen

- **Navira-Logo:** Auf einem Server fragt die Mod alle 30 Sekunden den Server von [NaviraCORE](https://github.com/allgame5/NaviraCORE), wer gerade mit Navira spielt, und meldet sich selbst dort. Der bekommt Name und UUID deines Minecraft-Kontos, aber nicht, wo du spielst oder wen du siehst. Der Schalter „Anderen zeigen, dass ich Navira nutze“ blendet dein Logo bei allen aus. Ist die ganze Funktion aus, gibt es keine Verbindung, außer solange du die Seite „Spieler“ geöffnet hast. Auf Servern ohne echte Minecraft-Konten sind andere Spieler nicht zu erkennen.
- Manche Server verbieten einzelne Funktionen, zum Beispiel Freelook, Wegpunkte, Auto Text oder Dauersprint. Halte dich an ihre Regeln.
- Flügel, Tageszeit, Wetter und Namensschilder siehst nur du.
- Die Linienbreite der Block-Markierung wirkt ab Minecraft 1.21.11.

## Automatischer Build

Jeder Push auf `main` startet **Actions → Mod bauen**: alle Versionen bauen, in eine Jar packen, dann jedes Minecraft wirklich starten, eine Welt anlegen und die Funktionen benutzen. Erst danach entsteht ein Release, sobald `mod_version` in `mod/gradle.properties` neu ist.

- `mod/core` – alles, was ohne Minecraft auskommt: Funktionen, Menü, Einstellungen
- `mod/adapter` – die Verbindung zu Minecraft. Unterschiede stehen als `//#if MC >= 260000` im Code
- `mod/versions.json` – Liste der gebauten Versionen
- `tools/icons.py` – zeichnet Symbole, Flächen, die zwanzig Stile, die Logos und Flügel
- `tools/vorschau` – zeichnet Menü und HUD ohne Minecraft in Bilddateien
- **Actions → Namen nachsehen** listet auf, wie Klassen und Methoden in jeder Version heißen, für neue Minecraft-Versionen

## Lizenz

**All Rights Reserved** – Copyright © 2026 allgame5 (Navira). Es gilt der Text in [LICENSE](LICENSE).
Schrift: Rubik, SIL Open Font License (`font-license.txt`).
