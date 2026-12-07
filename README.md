# ChipFactory — Factory on a Chip (`materia-mod`)

A **NeoForge 1.21.1** tech & automation mod where you design, route, power, bake, and cool **micro-factories directly inside circuit boards** — inspired by *Factorio* and *Create*.

![Research Laboratory Overview](./docs/screenshots/lab_01_hall_overview.png)

## Features
- **Micro-Factory Circuit Boards**: Build full production lines inside a single block (`6×6` to `32×32` grids) with visual moving items on belts.
- **Factorio/Create-Style Logistics**: Straight belts, **90° turn belts**, **underground belts**, splitters, crossings, and visual item flow.
- **Ohm's Law Power & Thermal Simulation**: Realistic `U = I * R` voltage/current/resistance power buses, **Power & Heatmaps**, and active cooling.
- **Baking & Encased Chips**: Bake finished boards into compact high-throughput chips (`Baked` / `Encased`), plus a **Chip Bag** to carry parts and chips.
- **Progression & Research Laboratory**: Full survival recipes, starter progression, and a `/chipfactory lab` showcase command.

## Screenshots
| Production Bays | Circuit Board UI | Power Heatmap |
|---|---|---|
| ![Iron & Silicon Bays](./docs/screenshots/lab_02_iron_and_silicon_bays.png) | ![Silicon Bay UI](./docs/screenshots/lab_05_ui_silicon_bay.png) | ![Power Heatmap](./docs/screenshots/lab_06_ui_power_heatmap.png) |

## Build & Visual Test
```bash
./gradlew :core:test build
./gradlew :neoforge-1.21.1:runVisualTest
```
