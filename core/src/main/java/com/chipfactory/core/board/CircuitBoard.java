package com.chipfactory.core.board;

import com.chipfactory.core.atom.AtomId;
import com.chipfactory.core.atom.StandardAtoms;
import com.chipfactory.core.machine.FabricatorComponent;
import com.chipfactory.core.machine.MicroComponent;
import com.chipfactory.core.machine.SplitterComponent;
import com.chipfactory.core.power.ElectricalSolution;
import com.chipfactory.core.power.ElectricalSolver;
import com.chipfactory.core.power.PowerTile;
import com.chipfactory.core.sim.BakedProfile;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Complete state of a single contiguous multiblock circuit board (1x1, 2x2, L-shape, etc.).
 *
 * <p>Always retains its exact {@link BlockFootprint} in both {@link BoardState#UNBAKED}
 * and {@link BoardState#BAKED} states.
 */
public final class CircuitBoard {

    private final BlockFootprint footprint;
    private final Map<MicroPos, MicroComponent> components = new LinkedHashMap<>();
    private final Map<MicroPos, PowerTile> powerTiles = new LinkedHashMap<>();
    private final Map<String, EdgePort> ports = new LinkedHashMap<>();
    private BoardState state = BoardState.UNBAKED;
    private BakedProfile bakedProfile = null;

    // Flat-array cache for O(1) micro-tile lookups during simulation
    private MicroComponent[] flatGrid;
    private boolean gridDirty = true;
    private final int gridMinX;
    private final int gridMinZ;
    private final int gridWidth;
    private final int gridHeight;

    private ElectricalSolution cachedElectrical;
    private boolean electricalDirty = true;
    private long tickCounter = 0L;

    public CircuitBoard(BlockFootprint footprint) {
        this.footprint = Objects.requireNonNull(footprint, "footprint");
        this.gridMinX = footprint.minMicroX();
        this.gridMinZ = footprint.minMicroZ();
        this.gridWidth = footprint.maxMicroXExclusive() - gridMinX;
        this.gridHeight = footprint.maxMicroZExclusive() - gridMinZ;
    }

    public BlockFootprint footprint() {
        return footprint;
    }

    public BoardState state() {
        return state;
    }

    public Optional<BakedProfile> bakedProfile() {
        return Optional.ofNullable(bakedProfile);
    }

    public void setBaked(BakedProfile profile) {
        this.bakedProfile = Objects.requireNonNull(profile, "profile");
        this.state = BoardState.BAKED;
    }

    public void unbake() {
        this.bakedProfile = null;
        this.state = BoardState.UNBAKED;
    }

    public void placeComponent(MicroPos pos, MicroComponent component) {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(component, "component");
        if (!footprint.containsMicro(pos)) {
            throw new IllegalArgumentException("MicroPos " + pos + " is outside footprint " + footprint);
        }
        components.put(pos, component);
        gridDirty = true;
        electricalDirty = true;
    }

    public void removeComponent(MicroPos pos) {
        components.remove(pos);
        gridDirty = true;
        electricalDirty = true;
    }

    public MicroComponent componentAt(MicroPos pos) {
        return componentAt(pos.x(), pos.z());
    }

    /**
     * O(1) flat-array lookup by raw micro-coordinates.
     */
    public MicroComponent componentAt(int x, int z) {
        int lx = x - gridMinX;
        int lz = z - gridMinZ;
        if (lx < 0 || lx >= gridWidth || lz < 0 || lz >= gridHeight) {
            return null;
        }
        if (gridDirty) {
            rebuildFlatGrid();
        }
        return flatGrid[lz * gridWidth + lx];
    }

    private void rebuildFlatGrid() {
        if (flatGrid == null || flatGrid.length != gridWidth * gridHeight) {
            flatGrid = new MicroComponent[gridWidth * gridHeight];
        } else {
            java.util.Arrays.fill(flatGrid, null);
        }
        for (var entry : components.entrySet()) {
            MicroPos p = entry.getKey();
            int lx = p.x() - gridMinX;
            int lz = p.z() - gridMinZ;
            if (lx >= 0 && lx < gridWidth && lz >= 0 && lz < gridHeight) {
                flatGrid[lz * gridWidth + lx] = entry.getValue();
            }
        }
        gridDirty = false;
    }

    public Map<MicroPos, MicroComponent> components() {
        return Collections.unmodifiableMap(components);
    }

    public void placePowerTile(MicroPos pos, PowerTile tile) {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(tile, "tile");
        if (!footprint.containsMicro(pos)) {
            throw new IllegalArgumentException("MicroPos " + pos + " is outside footprint " + footprint);
        }
        powerTiles.put(pos, tile);
        electricalDirty = true;
    }

    public void removePowerTile(MicroPos pos) {
        powerTiles.remove(pos);
        electricalDirty = true;
    }

    public PowerTile powerTileAt(MicroPos pos) {
        return powerTiles.get(pos);
    }

    public Map<MicroPos, PowerTile> powerTiles() {
        return Collections.unmodifiableMap(powerTiles);
    }

    public void addPort(EdgePort port) {
        Objects.requireNonNull(port, "port");
        if (!footprint.isOuterEdge(port.microPos(), port.outerSide())) {
            throw new IllegalArgumentException(
                    "EdgePort " + port.id() + " at " + port.microPos() + " side " + port.outerSide()
                            + " is not on an outer edge of " + footprint);
        }
        ports.put(port.id(), port);
    }

    public void removePort(String id) {
        ports.remove(id);
    }

    public void removePortAt(MicroPos pos, Direction2D outerSide) {
        ports.values().removeIf(p -> p.microPos().equals(pos) && p.outerSide() == outerSide);
    }

    public void clearLayout() {
        components.clear();
        powerTiles.clear();
        ports.clear();
        gridDirty = true;
        electricalDirty = true;
        unbake();
    }

    public ElectricalSolution electricalSolution() {
        if (electricalDirty || cachedElectrical == null) {
            cachedElectrical = ElectricalSolver.solve(this);
            electricalDirty = false;
        }
        return cachedElectrical;
    }

    public long tickCounter() {
        return tickCounter;
    }

    public void incrementTickCounter() {
        tickCounter++;
    }

    public void cycleTileConfig(MicroPos pos) {
        Objects.requireNonNull(pos, "pos");
        PowerTile tile = powerTileAt(pos);
        if (tile != null) {
            if (tile.kind() == PowerTile.Kind.RESISTOR) {
                double v = tile.value();
                double next = v < 1.5 ? 2.0 : (v < 3.5 ? 5.0 : (v < 7.5 ? 10.0 : 1.0));
                placePowerTile(pos, PowerTile.resistor(next));
            } else if (tile.kind() == PowerTile.Kind.POWER_SOURCE) {
                double v = tile.value();
                double next = v < 8.0 ? 12.0 : (v < 18.0 ? 24.0 : 5.0);
                placePowerTile(pos, PowerTile.source(next));
            }
        }

        MicroComponent comp = componentAt(pos);
        if (comp instanceof FabricatorComponent fab) {
            String nextRecipe = switch (fab.recipeId()) {
                case "chipfactory:tier1_washer_part" -> "chipfactory:tier2_washer_part";
                case "chipfactory:tier2_washer_part" -> "chipfactory:raw_steel";
                case "chipfactory:raw_steel" -> "chipfactory:micro_circuit";
                default -> "chipfactory:tier1_washer_part";
            };
            placeComponent(pos, new FabricatorComponent(fab.facing(), nextRecipe));
        } else if (comp instanceof SplitterComponent splitter) {
            AtomId nextFilter = nextFilterAtom(splitter.filterAtom());
            placeComponent(pos, new SplitterComponent(splitter.facing(), nextFilter, splitter.facing().rotateCCW()));
        }

        EdgePort matchingPort = null;
        for (EdgePort p : ports.values()) {
            if (p.microPos().equals(pos)) {
                matchingPort = p;
                break;
            }
        }
        if (matchingPort != null) {
            AtomId nextFilter = nextFilterAtom(matchingPort.filter());
            EdgePort updated = new EdgePort(
                    matchingPort.id(),
                    matchingPort.microPos(),
                    matchingPort.outerSide(),
                    matchingPort.mode(),
                    nextFilter,
                    matchingPort.buffer().capacity()
            );
            for (var entry : matchingPort.buffer().snapshot().entrySet()) {
                updated.buffer().insert(entry.getKey(), entry.getValue());
            }
            ports.put(updated.id(), updated);
        }
    }

    private static AtomId nextFilterAtom(AtomId current) {
        AtomId[] cycle = {
                null,
                StandardAtoms.RAW_IRON,
                StandardAtoms.PURIFIED_IRON,
                StandardAtoms.SMELTED_IRON,
                StandardAtoms.IRON_TAILINGS,
                StandardAtoms.PURIFIED_GOLD
        };
        for (int i = 0; i < cycle.length; i++) {
            if (Objects.equals(cycle[i], current)) {
                return cycle[(i + 1) % cycle.length];
            }
        }
        return cycle[0];
    }

    public EdgePort port(String id) {
        return ports.get(id);
    }

    public Map<String, EdgePort> ports() {
        return Collections.unmodifiableMap(ports);
    }

    /**
     * Finds an output port attached to {@code pos} facing {@code side}, if present.
     */
    public EdgePort findOutputPort(MicroPos pos, Direction2D side) {
        for (EdgePort port : ports.values()) {
            if (port.mode() == EdgePort.Mode.OUTPUT
                    && port.microPos().equals(pos)
                    && port.outerSide() == side) {
                return port;
            }
        }
        return null;
    }

    /**
     * Finds the first port located on a given relative block face (for Macro <-> Micro capability routing).
     */
    public EdgePort findPortOnBlockFace(BlockPos2D relBlock, Direction2D side, EdgePort.Mode mode) {
        for (EdgePort port : ports.values()) {
            if (port.mode() == mode
                    && port.outerSide() == side
                    && port.microPos().toBlockPos().equals(relBlock)) {
                return port;
            }
        }
        return null;
    }

    /**
     * Creates a clean, unbaked deep copy of this board's topology and components (with empty buffers)
     * for headless burn-in baking.
     */
    public CircuitBoard copyCleanUnbaked() {
        CircuitBoard copy = new CircuitBoard(this.footprint);
        for (var entry : this.components.entrySet()) {
            copy.components.put(entry.getKey(), entry.getValue().copyClean());
        }
        copy.powerTiles.putAll(this.powerTiles);
        for (EdgePort port : this.ports.values()) {
            copy.ports.put(port.id(), port.copyEmpty());
        }
        return copy;
    }
}
