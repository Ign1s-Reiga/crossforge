package net.reiga7953.crossforge2.tck;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.BlockPosition;
import net.reiga7953.crossforge2.api.world.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 状態を持つブロックの手順。検査用の TckWand.MOD（machines/）を、API の側は wand に書いた命令で、ゲームの側は {@link TckWorld} で動かして見比べる。
 */
final class TckMachines {
    private static final BlockPosition AREA = BlockPosition.of(16, 100, 0);
    /** 読み込まれない場所。 */
    private static final BlockPosition FAR = BlockPosition.of(100_000, 100, 0);
    private static final String[] HORIZONTAL = {"north", "south", "west", "east"};
    private static final String[] DIRECTIONS = {"north", "south", "west", "east", "down", "up"};

    private final TckHost host;
    private final TckWorld world;
    private final TckWand wand;
    private final Map<String, Object> seen;

    TckMachines(TckHost host, Map<String, Object> seen) {
        this.host = host;
        this.world = host.world();
        this.wand = new TckWand(host);
        this.seen = seen;
    }

    void firstRun(TckSteps steps) {
        steps.then(() -> world.force(AREA, true));
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        steps.then(this::placement);
        steps.then(this::turn);
        steps.then(this::states);
        steps.then(this::foreignStates);
    }

    void afterRestart(TckSteps steps) {
        steps.until("試験場の読み込み", () -> world.isLoaded(AREA));
        steps.then(() -> seen.put("states.changed", changedStates()));
    }

    // ---- 状態

    private void placement() {
        BlockPosition base = at(2, 2, 2);
        List<String> placed = new ArrayList<>();
        for (int yaw = 0; yaw < 360; yaw += 90) {
            placed.add("yaw " + yaw + " " + place("pointer", base, Direction.UP, yaw, 45, "facing"));
        }
        seen.put("place.pointer", placed);
        placed = new ArrayList<>();
        for (int pitch = -90; pitch <= 90; pitch += 90) {
            placed.add("pitch " + pitch + " " + place("watcher", base, Direction.UP, 90, pitch, "direction"));
        }
        seen.put("place.watcher", placed);
        for (String block : new String[] {"arrow", "hook", "crate_heavy"}) {
            placed = new ArrayList<>();
            for (Direction face : Direction.values()) {
                placed.add(face + " " + place(block, base, face, 90, 0, block.equals("hook") ? "facing" : "direction"));
            }
            seen.put("place." + block, placed);
        }
    }

    /** 右クリックで、横向きなら時計回りに、上下なら逆さに変わる。 */
    private void turn() {
        BlockPosition pos = at(2, 2, 2);
        world.command("setblock " + TckWand.words(pos) + " " + TckWand.MOD + ":crate_heavy");
        List<String> turned = new ArrayList<>();
        for (String direction : DIRECTIONS) {
            wand.ask("set", pos, "direction", direction);
            host.holdNew(Id.of("minecraft", "stone"));
            world.rightClick(pos, Direction.UP, 0, 0);
            turned.add(direction + " -> " + world.stateAt(pos) + " " + world.stateAt(at(2, 3, 2)));
        }
        seen.put("turn", turned);
        world.command("setblock " + TckWand.words(pos) + " minecraft:air");
    }

    /** @return 置いたブロックの、API で読んだ向きとゲームの状態 */
    private String place(String block, BlockPosition against, Direction face, float yaw, float pitch, String property) {
        world.command("setblock " + TckWand.words(against) + " minecraft:stone");
        BlockPosition pos = beside(against, face);
        host.holdNew(Id.of(TckWand.MOD, block));
        world.rightClick(against, face, yaw, pitch);
        String result = wand.ask("read", pos, property) + " " + world.stateAt(pos);
        world.command("setblock " + TckWand.words(pos) + " minecraft:air");
        return result;
    }

    /** とりうる状態の一覧。API から {@code read} したときの形で、ゲームの状態の文字列とも同じになる。 */
    private static List<String> allStates() {
        List<String> states = new ArrayList<>();
        for (String facing : HORIZONTAL) {
            states.add("hook[facing=" + facing + "]");
            for (int level = 1; level <= 2; level++) {
                states.add("pointer[facing=" + facing + ",level=" + level + ",lit=false]");
                states.add("pointer[facing=" + facing + ",level=" + level + ",lit=true]");
            }
        }
        for (String direction : DIRECTIONS) {
            states.add("arrow[direction=" + direction + "]");
        }
        return states;
    }

    private static BlockPosition statePosition(int index) {
        return at(index % 14 + 1, 0, 10 + index / 14 * 2);
    }

    /** 既定の状態で置いてから、API で 1 項目ずつ変える。 */
    private void states() {
        List<String> states = allStates();
        for (int i = 0; i < states.size(); i++) {
            BlockPosition pos = statePosition(i);
            world.command("setblock " + TckWand.words(pos) + " " + TckWand.MOD + ":" + states.get(i).split("\\[")[0]);
            for (String value : values(states.get(i))) {
                wand.ask("set", pos, value.split("="));
            }
        }
        seen.put("states.count", states.size());
        seen.put("states.changed", changedStates());
        BlockPosition first = statePosition(0);
        String initial = states.get(0).split("[=\\]]")[1];
        seen.put("states.setSame", wand.ask("set", first, "facing", initial));
        seen.put("states.setOther", wand.ask("set", first, "facing", "east") + " " + wand.ask("set", first, "facing", initial));
    }

    /** API かゲームの側の状態が、置いたものと違う場所。 */
    private List<String> changedStates() {
        List<String> changed = new ArrayList<>();
        List<String> states = allStates();
        for (int i = 0; i < states.size(); i++) {
            BlockPosition pos = statePosition(i);
            String expected = TckWand.MOD + ":" + states.get(i);
            List<String> names = new ArrayList<>();
            values(states.get(i)).forEach(value -> names.add(value.split("=")[0]));
            String read = wand.ask("read", pos, names.toArray(new String[0]));
            if (!read.equals(expected) || !world.stateAt(pos).equals(expected)) {
                changed.add(expected + " -> " + read + " " + world.stateAt(pos));
            }
        }
        return changed;
    }

    private static List<String> values(String state) {
        return List.of(state.substring(state.indexOf('[') + 1, state.length() - 1).split(","));
    }

    /** バニラのブロックと、読み込まれていない場所。 */
    private void foreignStates() {
        BlockPosition from = at(2, 0, 6);
        BlockPosition to = at(4, 0, 6);
        world.command("setblock " + TckWand.words(from) + " minecraft:oak_stairs[facing=east,half=top]");
        seen.put("foreign.read", wand.ask("read", from, "facing", "half", "shape", "missing"));
        seen.put("foreign.copy", wand.ask("copy", from, TckWand.words(to)) + " " + world.stateAt(to).equals(world.stateAt(from)));
        seen.put("foreign.copySame", wand.ask("copy", from, TckWand.words(to)));
        wand.ask("copy", at(2, 5, 6), TckWand.words(from));
        seen.put("foreign.air", world.stateAt(from));
        seen.put("unloaded.read", wand.ask("read", FAR));
        seen.put("unloaded.copy", wand.ask("copy", to, TckWand.words(FAR)));
        seen.put("unloaded.stays", !world.isLoaded(FAR));
        seen.put("tooHigh.read", wand.ask("read", at(0, 9000, 0)));
        seen.put("tooHigh.copy", wand.ask("copy", to, TckWand.words(at(0, 9000, 0))));
    }

    // ---- 道具

    private static BlockPosition at(int x, int y, int z) {
        return BlockPosition.of(AREA.x() + x, AREA.y() + y, AREA.z() + z);
    }

    private static BlockPosition beside(BlockPosition pos, Direction side) {
        int x = side == Direction.WEST ? -1 : side == Direction.EAST ? 1 : 0;
        int y = side == Direction.DOWN ? -1 : side == Direction.UP ? 1 : 0;
        int z = side == Direction.NORTH ? -1 : side == Direction.SOUTH ? 1 : 0;
        return BlockPosition.of(pos.x() + x, pos.y() + y, pos.z() + z);
    }
}
