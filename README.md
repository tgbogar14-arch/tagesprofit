# Tagesprofit (Fabric, Minecraft 26.3, HugoSMP)

## Jar bauen
**Am PC:** JDK 25 installieren, im Ordner `gradlew.bat build` ausfuehren.
Die fertige Datei liegt in `build/libs/tagesprofit-26.3-1.0.0.jar`.

**Ohne Installation:** Inhalt dieses Ordners (auch `.github`) in ein neues GitHub-Repository laden,
Reiter "Actions" oeffnen und nach dem Lauf "tagesprofit-mod" herunterladen.

## Installieren
Im NoRisk Client ein Fabric-Profil fuer 26.3 waehlen, die Jar und Fabric API als Mods hinzufuegen.

## Benutzen
Taste J (aenderbar unter Optionen > Steuerung). Ziel eintragen und speichern.

## So wird gezaehlt
Die Mod liest nur den Kontostand aus der Seitenleiste. Plus = verdient, Minus = ausgegeben.
- Gekuerzte Werte (z. B. 1,2M) machen kleine Aenderungen erst spaeter sichtbar.
- Aenderungen waehrend du offline bist oder direkt beim Joinen werden nicht gezaehlt.
- Daten: config/tagesprofit.json
