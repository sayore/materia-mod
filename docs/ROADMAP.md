# Factory on a Chip (`chipfactory`) – Entwicklungs-Roadmap (in Reihenfolge)

Diese Liste baut Schritt für Schritt auf dem aktuellen Vertical Slice (`:core` + `:neoforge-1.21.1` + 3D-Diorama + Board-Console) auf. Jeder Meilenstein endet in einem direkt spiel- und testbaren Zustand.

---

## Meilenstein 1 – Board-zu-Board-Logistik & Filter
*Ziel: Mehrere spezialisierte Boards (z. B. ein gebackenes Wasch-Board + ein offenes Schmelz-Board) lassen sich sauber nebeneinander verketten.*

- [x] **Board-Grenzen trennen:** Encased/Baked Boards verschmelzen nicht mehr mit neu platzierten Nachbar-Boards; optionales „Border Lock“ per Chip Wrench, damit zwei Boards bewusst getrennt nebeneinander stehen können.
- [x] **Direkte Board-zu-Board-Übergabe:** Ein `OUTPUT`-Edge-Port schiebt Atome automatisch in einen direkt anliegenden `INPUT`-Edge-Port des Nachbar-Boards (ohne Zwischenblock).
- [ ] **Port- & Splitter-Filter in der UI:** Rechtsklick/Shift-Klick auf einen Splitter oder Edge-Port in der Board-Console öffnet eine kompakte Atom-Filter-Auswahl (z. B. `purified_iron` vs. `iron_tailings`).
- [ ] **Multi-Port-Routing in Dissolver & Solidifier:** Exakte Zuordnung nach Block-Seite & Port-Filter statt einfachem Fallback.

---

## Meilenstein 2 – Survival-Progression & „The Factory builds the Factory“
*Ziel: Vom ersten Raw Iron über prozentuale Waschketten bis zum selbstbauenden Tier-2-Chip im Survival spielbar.*

- [x] **Survival-Rezepte & Starter-Items:** Crafting-Rezepte (JSON) für `Circuit Board`, `Atomic Dissolver`, `Atomic Solidifier`, `Chip Wrench` und Tier-0-Basis-Bauteile.
- [ ] **Komponenten-Verbrauch im Survival:** Platzieren im Board-Editor verbraucht echte Micro-Component-Items aus dem Inventar (Creative bleibt kostenlos); Abreißen gibt sie 100 % zurück.
- [ ] **Fabricator-UI & Selbstbau-Loop:** Rezeptwahl am `FabricatorComponent` in der Console (`purified_iron + purified_gold → tier2_washer_part`); der Solidifier materialisiert daraus platzierbare Tier-2-Komponenten-Items.
- [x] **Tailings-Aufbereitung (`Sifter` / `Centrifuge`):** Neue Mikro-Maschine, die aus `iron_tailings` / `copper_tailings` Spurenmetalle (`trace_gold`, `trace_copper`) und Rest-Eisen rückgewinnt.
- [x] **Belt-Tiers:** Tier 1 (Gelb, Basis), Tier 2 (Rot/Kupfer, 2× Speed), Tier 3 (Blau/Messing, 4× Speed) inkl. passender Underground-Belts & Pixel-Art-Sprites.

---

## Meilenstein 3 – Energie, Fluids, Abwärme & Blueprints
*Ziel: Tiefere Factorio-Logistik und echte Verbindung zwischen 2D-Chip-Design und 3D-Minecraft-Fabrikhalle.*

- [x] **FE-Energie (`IEnergyStorage`):** Dissolver, Solidifier und Mikro-Maschinen verbrauchen Energie; `BoardBaker` zertifiziert den exakten durchschnittlichen `FE/t`-Verbrauch im `BakedProfile`.
- [ ] **Fluid-Edge-Ports (`IFluidHandler`):** Wasser-Einspeisung für Tier-1+-Washer und Chemikalien/Säuren für Tier-3-Leaching (10–20 %+ Ausbeute).
- [ ] **Abwärme & 3D-Kühlung:** Hochdurchsatz-Baked-Boards erzeugen Wärme → 3D-Kühlkörper / Wasserkühlung an den Außenflächen nötig (sonst thermisches Throttling).
- [x] **Chip-Blueprints:** Bestehende Layouts speichern und per Blueprint-Item auf ein leeres Board mit passender Form übertragen (bezahlt benötigte Komponenten fair aus dem Inventar).

---

## Meilenstein 4 – Datapack- & Modpack-Ökosystem
*Ziel: Vollständig datengetrieben, damit beliebige Modpacks eigene Erze und Verarbeitungsketten definieren können.*

- [x] **JSON-Datapack-Rezepte:** Lade-System für `dissolver`, `washer`, `oven`, `fabricator` und `solidifier` über `data/<ns>/recipe/...` statt hartcodierter Defaults.
- [ ] **Erweiterte Tag-Unterstützung:** Generische Unterstützung für `#c:ores/*`, `#c:raw_materials/*`, `#c:ingots/*`, `#c:dusts/*` (funktioniert direkt mit Create, Mekanism, AE2, Immersive Engineering etc.).
- [ ] **JEI / EMI-Plugin:** Zeigt komplette Atom-Ketten inkl. deterministischer `%`-Ausbeuten, Nebenprodukte und Tier-Anforderungen.

---

## Meilenstein 5 – Editor-QoL, Atmosphäre & Performance-Beweis
*Ziel: Geschmeidiges Factorio-Bau-Gefühl und messbarer TPS-Vorteil.*

- [x] **Drag-to-Paint im Board-Editor:** Maus gedrückt halten und über das Grid ziehen legt automatisch zusammenhängende Belts inkl. 90°-Kurven in Zugrichtung.
- [ ] **Undo/Redo (`Ctrl+Z` / `Ctrl+Y`) & Zoom/Pan** für große Multiblocks (z. B. `4×4` = `1024` Mikro-Tiles).
- [ ] **Sound & Partikel:** Dezentes Maschinen-Surren, Dampf/Funken über Öfen & Washern (verstummt/gedämpft beim Encasen), Jade/WTHIT-Hover-Info in der Welt.
- [x] **TPS-Benchmark-Suite:** Vergleichstest 100× Unbaked vs. 100× Baked Boards zur Verifikation des O(1)-Vorteils.

---

## Meilenstein 6 – Sable/Aeronautics-Volltest & Multi-Version-Release
*Ziel: Produktiv auf Luftschiffen und über mehrere Minecraft-Versionen hinweg.*

- [ ] **Sable / Create: Aeronautics Live-Test:** Verifikation auf bewegten/rotierten Sub-Levels (3D-Diorama-Transform, GUI-Interaktion im Flug, Board-zu-Board-Transfer auf Luftschiffen).
- [ ] **Zweiter Plattform-Adapter (`:neoforge-26.3`):** Bindet dieselbe unveränderte `:core`-Engine an die neueste Minecraft-/NeoForge-Version an.
- [ ] **CI & Release-Build:** GitHub Actions für `:core:test` + Multi-Version-Jars, CurseForge/Modrinth-Metadaten & Icon.
