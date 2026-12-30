package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.mob.CrossMobType;
import net.reiga7953.crossforge2.api.mob.MobBehavior;
import net.reiga7953.crossforge2.api.mob.MobDef;
import net.reiga7953.crossforge2.api.mob.MobRide;
import net.reiga7953.crossforge2.api.mob.MobStage;
import net.reiga7953.crossforge2.spi.MobCore;
import net.reiga7953.crossforge2.spi.MobFactory;
import net.reiga7953.crossforge2.spi.MobHost;
import net.reiga7953.crossforge2.spi.MobPose;
import net.reiga7953.crossforge2.spi.VertexSink;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 登録済みの生き物の種類。MOD から見た窓口と、backend に渡す定義を兼ねる。 */
final class MobType implements CrossMobType, MobFactory {
    /** 場所ごとの、湧ける地面。{@code plains} は、バニラの動物の決まりと同じ。 */
    private static final Map<String, List<String>> GROUNDS = Map.of(
            "plains", List.of("cf:grass_block"),
            "mountains", List.of("cf:grass_block", "cf:stone", "cf:snow_block"),
            "snowy", List.of("cf:grass_block", "cf:snow_block", "cf:ice", "cf:packed_ice"));

    final Id id;
    final MobDef def;
    final CrossForgeRuntime runtime;
    final RuntimeWarnings warnings;
    /** 送る値。定義に書いた順。 */
    final List<DataField<?>> synced = new ArrayList<>();
    private final MobShape shape;
    private final List<Spawn> spawns;
    /** 湧きを決めていない生き物は、コマンドやスポナーから、平原と同じ決まりで湧く。 */
    private final Set<Id> grounds;
    private final int rarity;
    private final Set<Id> food;
    private final Map<Sound, Id> sounds = new EnumMap<>(Sound.class);
    private final Map<String, Id> textures = new HashMap<>();

    /** @param def ほかから変えられない写し */
    MobType(Id id, MobDef def, MobShape shape, List<Spawn> spawns, CrossForgeRuntime runtime, RuntimeWarnings warnings) {
        this.id = id;
        this.def = def;
        this.shape = shape;
        this.spawns = List.copyOf(spawns);
        this.runtime = runtime;
        this.warnings = warnings;
        checkRange("幅", def.width(), 0.1, 8);
        checkRange("高さ", def.height(), 0.1, 8);
        checkRange("体力", def.maxHealth(), 1, 1_024);
        checkRange("速さ", def.blocksPerTick(), 0, 2);
        checkFields();
        checkStages();
        checkRide();
        BlockTable blocks = new BlockTable(runtime.backend().target());
        grounds = (spawns.isEmpty() ? Stream.of("plains") : spawns.stream().map(Spawn::habitat)).flatMap(habitat -> GROUNDS.get(habitat).stream())
                .map(name -> blocks.resolve(name).id()).collect(Collectors.toSet());
        rarity = spawns.stream().mapToInt(Spawn::rarity).max().orElse(1);
        Properties items = BlockTable.read("items", runtime.backend().target());
        Set<Id> found = new LinkedHashSet<>();
        def.foodIds().forEach(name -> found.add(vanilla(items, "餌", name, "items.toml")));
        food = Set.copyOf(found);
        Properties names = BlockTable.read("sounds", runtime.backend().target());
        if (def.ambientSound() != null) {
            sounds.put(Sound.AMBIENT, vanilla(names, "音", def.ambientSound(), "sounds.toml"));
            sounds.put(Sound.HURT, vanilla(names, "音", def.hurtSound(), "sounds.toml"));
            sounds.put(Sound.DEATH, vanilla(names, "音", def.deathSound(), "sounds.toml"));
        }
        shape.textures().forEach(name -> textures.put(name, Id.of(id.namespace(), "textures/entity/" + id.path() + "/" + name + ".png")));
    }

    private void checkRange(String name, double value, double min, double max) {
        if (!(value >= min && value <= max)) {
            throw problem(id, "の" + name + "は " + min + " から " + max + " です: " + value, "MobDef の値を直します");
        }
    }

    private void checkFields() {
        Set<String> names = new HashSet<>();
        for (DataField<?> field : def.dataFields()) {
            if (!names.add(field.name())) {
                throw problem(id, "に、同じ名前のデータが 2 つあります: " + field, "名前は保存に使うので、片方の名前を変えます");
            }
            if (field.isKeptOnItem()) {
                throw problem(id, "のデータ " + field + " に keptOnItem() が付いています", "生き物はアイテムにならないので、keptOnItem() を外します");
            }
            if (field.isSynced()) {
                synced.add(field);
                if (!MobInstance.fits(field, field.defaultValue())) {
                    throw problem(id, "のデータ " + field + " の既定値が長すぎます", "synced() を付けた文字列は " + MobInstance.MAX_SYNCED + " 文字までにします");
                }
            }
        }
        if (def.textureField() != null && !synced.contains(def.textureField())) {
            throw problem(id, "の texturedBy に渡した " + def.textureField() + " は、クライアントに届きません", "synced() を付けた項目を、data にも渡します");
        }
    }

    private void checkStages() {
        DataField<Integer> field = def.stageField();
        if (field == null) {
            return;
        }
        if (!def.dataFields().contains(field)) {
            throw new CrossForgeException("CF2204", "生き物 " + id + " の stages に渡した " + field + " が、data にありません", "同じ項目を MobDef.data にも渡します");
        }
        if (def.stageList().isEmpty()) {
            throw bodyProblem("に成長の段がありません", "stages に MobStage を 1 つ以上渡します");
        }
        if (!field.isSynced()) {
            throw bodyProblem("の段の番号 " + field + " は、クライアントに届きません", "項目に synced() を付けます");
        }
        for (int i = 0; i < def.stageList().size(); i++) {
            MobStage stage = def.stageList().get(i);
            for (double size : new double[] {def.width() * stage.scale(), def.height() * stage.scale()}) {
                if (!(size >= 0.1 && size <= 8)) {
                    throw bodyProblem("の段 " + i + " の大きさは 0.1 から 8 です: " + size, "MobStage の倍率か、MobDef.size を直します");
                }
            }
            if (!(stage.health() >= 1 && stage.health() <= 1_024)) {
                throw bodyProblem("の段 " + i + " の体力は 1 から 1024 です: " + stage.health(), "MobStage の体力を直します");
            }
        }
        if (!isStage(field.defaultValue())) {
            throw bodyProblem("に段 " + field.defaultValue() + " はありません。段の番号 " + field + " の既定値です", "既定値を 0 から " + (def.stageList().size() - 1) + " にします");
        }
    }

    private void checkRide() {
        MobRide ride = def.ride();
        if (ride == null) {
            return;
        }
        checkRide("座る高さ", ride.seat(), 8);
        checkRide("歩く速さ", ride.walkSpeed(), 1);
        checkRide("飛ぶ速さ", ride.flySpeed(), 1);
    }

    private void checkRide(String name, double value, double max) {
        if (!(value >= 0 && value <= max)) {
            throw bodyProblem("の" + name + "は 0 から " + max + " です: " + value, "MobRide の値を直します");
        }
    }

    private CrossForgeException bodyProblem(String message, String help) {
        return new CrossForgeException("CF2113", "生き物 " + id + " " + message, help);
    }

    boolean isStage(int number) {
        return number >= 0 && number < def.stageList().size();
    }

    /** 段の番号ではない項目なら、いつでも true。 */
    boolean allows(DataField<?> field, Object value) {
        return field != def.stageField() || isStage((Integer) value);
    }

    private Id vanilla(Properties table, String kind, String cfId, String file) {
        String found = table.getProperty(String.valueOf(cfId), "");
        if (found.isEmpty()) {
            throw problem(id, "の" + kind + " '" + cfId + "' は " + runtime.backend().target() + " で使えません", "対応表 " + file + " にあるものを、cf: から始めて書きます");
        }
        return Id.parse(found);
    }

    static CrossForgeException problem(Id id, String message, String help) {
        return new CrossForgeException("CF2109", "生き物 " + id + " " + message, help);
    }

    @Override
    public Id id() {
        return id;
    }

    @Override
    public MobCore create(MobHost host) {
        return new MobInstance(this, Objects.requireNonNull(host, "host"));
    }

    @Override
    public double width() {
        return def.width();
    }

    @Override
    public double height() {
        return def.height();
    }

    @Override
    public double health() {
        return def.stageField() == null ? def.maxHealth() : def.stageList().get(def.stageField().defaultValue()).health();
    }

    @Override
    public double speed() {
        return def.blocksPerTick();
    }

    /** 餌が無ければ、餌で寄ってくる動きは渡さない。1.16.2 から 1.20.4 では、空の餌が空の手に合い、いつでもプレイヤーについて行く。 */
    @Override
    public List<MobBehavior> behaviors() {
        return food.isEmpty() ? def.behaviorOrder().stream().filter(behavior -> behavior != MobBehavior.TEMPT).toList() : def.behaviorOrder();
    }

    @Override
    public Set<Id> food() {
        return food;
    }

    @Override
    public Optional<Id> sound(Sound kind) {
        return Optional.ofNullable(sounds.get(kind));
    }

    @Override
    public List<Spawn> spawns() {
        return spawns;
    }

    @Override
    public boolean maySpawn(Id ground, int light, IntUnaryOperator random) {
        return light >= 9 && grounds.contains(ground) && (rarity == 1 || random.applyAsInt(rarity) == 0);
    }

    @Override
    public Body body(String sent) {
        DataField<Integer> field = def.stageField();
        return field == null ? scaled(1) : body(MobInstance.read(sent, synced.indexOf(field)).filter(text -> text.matches("[0-9]{1,9}"))
                .map(Integer::valueOf).filter(this::isStage).orElse(field.defaultValue()));
    }

    Body body(int stage) {
        return scaled(def.stageList().get(stage).scale());
    }

    private Body scaled(double scale) {
        return new Body(def.width() * scale, def.height() * scale, scale, def.ride() == null ? 0 : def.ride().seat() * scale);
    }

    @Override
    public float shadow() {
        return shape.shadow();
    }

    @Override
    public Id texture(String sent) {
        String first = shape.textures().get(0);
        DataField<String> field = def.textureField();
        String name = field == null ? first : MobInstance.read(sent, synced.indexOf(field)).filter(field::isValid).orElse(field.defaultValue());
        return textures.getOrDefault(name, textures.get(first));
    }

    @Override
    public void draw(MobPose pose, VertexSink out) {
        shape.draw(pose, out);
    }
}
