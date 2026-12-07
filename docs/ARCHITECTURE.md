# Factory on a Chip (`chipfactory`) – Technische Architektur

## 1. Multi-Version-Strategie (`:core` + Plattform-Adapter)
Um den Mod später sauber auf neue Minecraft-/NeoForge-Versionen (z. B. `26.3+`) oder weitere Loader portieren zu können, ist die Codebasis strikt zweigeteilt:

```
materia-mod/
├── core/                  # Reines Java 21 (0 Minecraft-Imports!)
│   ├── atom/              # AtomId, AtomStack
│   ├── board/             # BlockFootprint (8×8/Block), MicroPos, EdgePort, CircuitBoard
│   ├── machine/           # Belt, Splitter, Washer (%-Akkumulator), Oven, Fabricator
│   ├── recipe/            # Pure Recipe Definitions
│   └── sim/               # BoardSimulator, BoardBaker (Burn-in), BakedProfile, BakedBoardRunner
└── neoforge-1.21.1/       # Dünner NeoForge-1.21.1-Adapter (+ sable-companion 1.6.0)
    ├── block/             # CircuitBoardBlock, DissolverBlock, SolidifierBlock
    ├── blockentity/       # Multiblock-Leader/Member, NBT-Persistenz, Capabilities
    ├── item/              # ChipWrenchItem
    ├── compat/            # SableCompat (Sub-Level-aware Koordinaten & Distanzchecks)
    └── client/            # (Roadmap) 3D-Diorama-BER & 2D-Board-Editor-GUI
```

### Vorteile dieses Schnitts
1. **80 % der Logik sind versionsunabhängig:** Grid-Topologie, Belt-Bewegung, Splitter, deterministische Prozent-Maschinen und der Burn-in-Baker müssen bei einem MC-Update nicht angefasst werden.
2. **Blitzschnelle JUnit-Tests:** Komplexe Fabriken (`L`-Form, Schleifen, Backpressure-Tests, Baker-Genauigkeit) lassen sich in `< 1 Sekunde` ohne Minecraft-Start testen.
3. **Klare Datengrenze:** Der Plattform-Adapter übersetzt lediglich Minecraft-NBT/DataComponents ↔ `core`-Zustand sowie NeoForge-Capabilities ↔ `EdgePort`-Puffer.

---

## 2. Datenmodell eines Multiblock-Boards

### Koordinaten & Grundriss (`BlockFootprint`)
- Ein Multiblock besteht aus einer zusammenhängenden Menge relativer 2D-Block-Offsets `(bx, bz)` (z. B. `{(0,0), (1,0), (0,1), (1,1)}` für `2×2`, oder `{(0,0), (1,0), (0,1)}` für ein `L`-Board).
- Jeder Block belegt genau `8×8` Mikro-Tiles (`TILE_SIZE = 8`):
  `MicroPos(mx, mz)` gehört zu Block `(Math.floorDiv(mx, 8), Math.floorDiv(mz, 8))`.
- Alle Koordinaten sind **relativ zum Multiblock-Origin (Leader-Block)**. Es gibt keine absoluten Weltkoordinaten im `core` → **100 % kompatibel mit Sable Sub-Levels und Struktur-Templates**.

### Edge-Ports (`EdgePort`)
- Ein `EdgePort` liegt auf einer Außenkante einer gültigen Mikro-Zelle (`MicroPos` + `Direction2D` nach außen, wobei die Nachbar-Mikrozelle außerhalb des `BlockFootprint` liegt).
- Jeder Port hat eine eindeutige `portId`, eine Richtung (`INPUT` oder `OUTPUT`) und einen kleinen Puffer (`AtomBuffer`).
- Externe Blöcke (Dissolver, Solidifier, Nachbar-Boards) interagieren ausschließlich mit den Ports an der anliegenden Block-Außenfläche.

---

## 3. Simulation & Headless Burn-in Baker

### Unbaked Simulation (`BoardSimulator`)
- Ticks laufen deterministisch in fester Reihenfolge pro Tick:
  1. **Ports einspeisen:** `INPUT`-Ports legen Atome auf ihr Eingangs-Tile, wenn Platz frei ist.
  2. **Maschinen ticken:** Washer, Oven, Fabricator verarbeiten gepufferte Atome, updaten ihre deterministischen Prozent-Akkumulatoren und schieben fertige Outputs auf ihre Ziel-Ausgänge.
  3. **Belts & Splitter bewegen:** Von hinten nach vorne (bzw. mit Cooldown-Flag), damit Items sauber ohne Lücken und ohne Doppel-Sprünge fließen.
  4. **Outputs abführen:** Tiles vor einem `OUTPUT`-Port schieben Atome in den Port-Puffer.

### Baking / Zertifizierung (`BoardBaker`)
Wenn der Spieler ein Board mit der Chip Wrench **encased**:
1. Der Baker erstellt eine **tiefe Kopie** (`snapshot`) des aktuellen `CircuitBoard`.
2. **Warmup-Phase** (z. B. `400` Ticks): Alle `INPUT`-Ports werden konstant gespeist, alle `OUTPUT`-Ports frei geleert, bis sich Belts, Maschinenpuffer und Prozent-Akkumulatoren im eingeschwungenen Zustand befinden.
3. **Mess-Phase** (z. B. `2000` Ticks): Exakte Zählung aller verbrauchten Atome pro Input-Port und aller erzeugten Atome pro Output-Port.
   → Ergibt die realen Steady-State-Raten `inputRatePerTick` und `outputRatePerTick` (inkl. aller Belt-Bottlenecks, Splitter-Teilungen und Prozent-Washer!).
4. **Backpressure-Probe (Anti-Exploit):** Für jeden aktiven Output-Typ prüft der Baker kurz, ob ein Blockieren dieses Output-Ports den Gesamtdurchsatz stoppt (`blockingOutputs`).
   - Falls ja: Der gebackene Chip **muss** pausieren, sobald dieser Output voll läuft.
   - Falls der Spieler einen Overflow/Void eingebaut hat: Der Chip darf weiterlaufen.
5. Das Ergebnis ist ein unveränderliches **`BakedProfile`**.

### Baked Execution (`BakedBoardRunner`)
- Läuft in **O(1)** pro Tick – unabhängig davon, ob im Board 10 oder 500 Mikro-Maschinen stecken:
  - Prüft, ob alle `blockingOutputs` Platz im Output-Puffer haben (sonst Stall).
  - Bestimmt den maximalen Skalierungsfaktor `scale ∈ [0.0, 1.0]` anhand der aktuell verfügbaren Input-Puffer (Teilauslastung funktioniert stufenlos!).
  - Zieht `inputRate * scale` ab und akkumuliert `outputRate * scale` deterministisch in die Output-Puffer.

---

## 4. Sable / Create: Aeronautics Kompatibilität (`SableCompat`)
Über `dev.ryanhcode.sable-companion:sable-companion-common-1.21.1:1.6.0` (gebündelt per `jarJar`, sicher auch ohne installiertes Sable):
1. **Relative Multiblock-Topologie:** Kein globales World-Pos-Caching für interne Mikro-Logik; Multiblocks nutzen lokale Offsets.
2. **Sub-Level-sichere Distanz- & Interaktionschecks:** `SableCompat.distanceSqr(Level, BlockPos, Vec3)` nutzt `SableCompanion.INSTANCE.projectOutOfSubLevel(...)` (bzw. Fallback auf Standard-Distanz), damit Spieler auf/neben bewegten Luftschiffen Boards öffnen, inspecten und encasen können.
3. **Rendering-Sicherheit (Roadmap):** Der zukünftige 3D-Diorama-`BlockEntityRenderer` rendert ausschließlich im lokalen `PoseStack` des Leader-Blocks (keine Welt-Kamera-Subtraktion nötig), sodass sich das Miniatur-Diorama automatisch mit dem Sable-Sub-Level bewegt und rotiert.

---

## 5. Meilenstein-Roadmap
- **Phase 1 (Aktuelles Grundgerüst):** Multi-Version Gradle Setup, `:core`-Simulations- & Baker-Engine mit JUnit-Tests, NeoForge-1.21.1-Vertical-Slice (Board-Multiblock, Dissolver, Solidifier, Chip Wrench, Bake/Unbake, SableCompat).
- **Phase 2 (Interaktion & Editor):** 2D-Board-Editor-GUI (Belts, Splitter, Washer, Oven platzieren & drehen), Sync-Pakete Client ↔ Server, Datapack-Rezepte (JSON-Loader für Dissolver/Washer/Oven/Fabricator).
- **Phase 3 (3D-Diorama & Optik):** Instanced/Batched `BlockEntityRenderer` für unbaked Boards (animierte Mikro-Belts & Atome), Encased-Multiblock-Casing-Connected-Textures, Status-LEDs & Durchsatz-Tooltip.
- **Phase 4 (Content & Multi-Version):** Tier-1..3-Maschinen, Fluids (Wasser/Säuren), Abwärme/Kühlung, zweiter Plattform-Adapter (z. B. `neoforge-26.3`).
