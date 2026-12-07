# Factory on a Chip (`chipfactory`) – Gamedesign-Konzept

## 1. Vision & Kern-Idee
In Modded Minecraft stehen Tech-Spieler im Endgame fast immer vor einem Dilemma:
- **Echte Logistik** (Belts, Pipes, viele Maschinen) macht Spaß, zerstört aber langfristig die Server-TPS.
- **Single-Block-Maschinen** sparen TPS, verwandeln die Basis aber in langweilige „Magic-Block“-Wände.

**Factory on a Chip** vereint beide Welten:
1. Du baust echte Factorio-artige Miniatur-Fabriken auf **Circuit Boards** (Belts, Splitter, Filter, Washer, Öfen, Fabricators).
2. Solange ein Board **unbaked** ist, siehst du live die Atome über die Belts fließen und kannst Engpässe, Ratios und Loops debuggen.
3. Sobald dein Layout läuft, **encased / bakest** du das Board mit der Chip Wrench. Der Mod zertifiziert den realen Durchsatz (inkl. Engpässen und Rückstau) und friert das Innenleben zu einer **O(1)-Rate-Maschine** ein – bei unveränderter äußerer Form.

---

## 2. Maßstab: Macro-Welt ↔ Micro-Atome
Statt riesige `1m³`-Minecraft-Blöcke auf winzige Chips zu quetschen, trennt der Mod sauber zwischen **Macro-Ebene** (Minecraft-Welt) und **Micro-Ebene** (Chip-Board):

- **Dissolver (Macro → Micro):**
  Nimmt tag-basierte Minecraft-Items/Blöcke an (z. B. `#c:raw_materials/iron`, `#c:storage_blocks/raw_iron`, `#c:ores/iron`) und zerlegt sie in einen dichten Strom aus **Atomen** (Standard: `256` Roh-Atome pro Basis-Einheit).
  *Vorteil:* Schon ein einziger Block füllt die Mikro-Belts auf dem Board sichtbar wie in Factorio, und das Spieler-Inventar wird nicht mit dutzenden Staub-Items zugemüllt.
- **Solidifier / Reassembler (Micro → Macro):**
  Nimmt fertig verarbeitete Atome vom Output-Port eines Boards entgegen und setzt sie wieder zu regulären Minecraft-Items (`#c:ingots/iron`, etc.) oder Mod-Komponenten zusammen.
- **Eigenständig & Tag-kompatibel:**
  Keine harte Abhängigkeit zu Create, Mekanism oder AE2. Durch Standard-NeoForge-Tags (`#c:...`) und NeoForge-Capabilities (`IItemHandler`, `IFluidHandler`, `IEnergyStorage`) dockt der Mod trotzdem nahtlos an jedes Modpack an.

---

## 3. Verarbeitungsketten & Prozentuale Ausbeute

### Das Grundprinzip (Beispiel Eisen)
```
[Raw Iron] ──► Dissolver ──► 256× raw_iron_atom
                                   │
                                   ▼
                      Level 0 Washer (1% Ausbeute)
                        ├── 1%  ──► purified_iron_atom (~2,56 / Batch) ──► Oven ──► 2–3 Iron Ingots
                        └── 99% ──► iron_tailings (Schlacke / Abfall)
```

### Deterministische Prozent-Logik (kein RNG-Exploit!)
Statt bei jedem Atom zufällig zu würfeln (`random() < 0.01`), arbeitet jede Prozent-Maschine mit einem **deterministischen Akkumulator** (vergleichbar mit Factorios Produktivitätsbalken):
- Jedes verarbeitete `raw_iron_atom` addiert `+0.01` auf den Ausbeute-Zähler des Level-0-Washers.
- Sobald der Zähler `>= 1.0` erreicht, wird garantiert `1` gereinigtes Atom ausgegeben und `1.0` abgezogen.
- Aus `256` Atomen entstehen also exakt `2` Einheiten + `0,56` Übertrag (beim nächsten Durchlauf `3`) → im Schnitt exakt `2,56` Ingots.
- **Ergebnis:** Kein „Re-Bake-Gambling“ für bessere Zufallswerte, reproduzierbare Ratios und 100 % stabile gebackene Durchsatzraten.

### Tier-Progression & „The Factory builds the Factory“
Jeder weitere Verarbeitungsschritt erhöht die Ausbeute und erschließt Spurenmetalle aus dem Abfall:

| Tier | Beispiel-Komponenten | Mechanik & Bonus |
| :--- | :--- | :--- |
| **Tier 0** | Dissolver, Basic Belt, Level-0-Washer (`1%`), Basic Oven | Erster Einstieg: `256` Atome → `~2–3` Ingots + `99%` Tailings. |
| **Tier 1** | Splitter, Filter-Belt, Level-1-Washer (`2.5%`), Tailings-Sifter | Höhere Ausbeute + erste Rückgewinnung von Spurenmetallen (z. B. `trace_gold`, `trace_copper`) aus Tailings. |
| **Tier 2** | **Component Fabricator**, Level-2-Washer (`5%`), Chemical Bath | Kombiniert Atome direkt auf dem Board (`purified_iron + purified_gold → Tier-2-Washer`). Die Fabrik baut jetzt ihre eigenen Upgrades! |
| **Tier 3+** | Centrifuge, Catalyst Loop, Thermal Recycler, High-Speed Belts | Feedback-Loops mit Katalysatoren, Multi-Output-Sortierung, hohe Ausbeute (`10–20%+`), anspruchsvolle Backpressure-Logistik. |

---

## 4. Nahtlose Multiblock-Boards (`8×8` pro Block)
- Jeder platzierte **Circuit-Board-Block** liefert ein `8×8`-Mikro-Grid (`64` Zellen).
- Direkt nebeneinander platzierte Board-Blöcke verbinden sich **nahtlos** zu einem zusammenhängenden Multiblock – in beliebiger Grundrissform (`1×1`, `2×2`, `3×1`, `L`-Form, `T`-Form, usw.).
- **Formtreue beim Encasen:**
  Ein `2×2`-Board bleibt auch im gebackenen Zustand ein `2×2`-Multiblock, ein `L`-Board bleibt ein `L`-Board.
  - Raumplanung in der Minecraft-Basis bleibt relevant (kein 1×1-Kompressions-Exploit).
  - Die Basis sieht aus wie eine echte Industriehalle voller maßgeschneiderter Halbleiter-Module.
- **Edge-Ports / Receiver:**
  An den Außenkanten jedes Board-Blocks können **Input- und Output-Receiver** angebracht werden.
  - Externe Blöcke (Dissolver, Solidifier, Pipes) liefern über die Außenkante Atome/Items ein oder nehmen sie ab.
  - Zwei benachbarte Boards (z. B. ein gebackenes `2×2`-Wasch-Board direkt neben einem unbaked `L`-Fabricator-Board) reichen Atome über anliegende Output-/Input-Receiver direkt weiter.

---

## 5. Unbaked vs. Baked (Encased)
| Eigenschaft | Unbaked Board | Baked / Encased Board |
| :--- | :--- | :--- |
| **Optik** | Offenes Board mit 3D-Miniatur-Belts, Maschinen & laufenden Partikeln | Geschlossenes Gehäuse (Metall/Silizium) mit Status-LEDs & Port-Markierungen |
| **Bearbeitung** | Live in der Welt & per Board-Editor-GUI umbaubar | Gesperrt (kann jederzeit per Chip Wrench wieder geöffnet/ent-baked werden) |
| **Simulation** | Leichtgewichtiges 2D-Array-Grid im Controller (1 Tick pro Board) | **O(1)-Rate-Runner**: rechnet nur I/O-Puffer & Akkumulatoren an den Ports |
| **Backpressure** | Physischer Rückstau auf Belts | Zertifiziertes Stall-Verhalten: staut ein nicht-voidbarer Output, pausiert der Chip fair mit |

---

## 6. Sable / Create: Aeronautics Integration
Da fliegende Luftschiffe und bewegliche Fabriken auf **Sable Sub-Levels** leben, ist das Design von Anfang an Sub-Level-tauglich:
- Boards speichern ihre interne Geometrie **rein lokal** (relativ zum Multiblock-Controller, niemals absolute Weltkoordinaten in der Simulation).
- Dadurch funktioniert ein Board auf einem fliegenden Luftschiff genauso reibungslos wie an Land – und im **Baked Mode** spart eine große Luftschiff-Fabrik massiv TPS auf beweglichen Physics-Bodies.
- Spieler-Interaktions- und Distanzchecks nutzen `sable-companion`, damit GUIs, Wrench-Klicks und Sound/Partikel auch bei rotierten/bewegten Sub-Levels exakt stimmen.
