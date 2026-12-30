package net.reiga7953.crossforge2.runtime.platform;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.reiga7953.crossforge2.api.Id;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.runtime.CrossForgeException;
import net.reiga7953.crossforge2.spi.EntityBackend;
import net.reiga7953.crossforge2.spi.MobBackend;
import net.reiga7953.crossforge2.spi.MobCore;
import net.reiga7953.crossforge2.spi.MobFactory;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** 独自の生き物。種類ごとに {@link MobClasses} のクラスを 1 つ使う。 */
public final class PlatformMobs implements MobBackend {
    /** 親のコンストラクタが動きや餌を聞く時点では、自分のフィールドはまだ空なので、クラスから引く。登録のあとは変わらない。 */
    static final Map<Class<? extends CrossForgeMob>, MobFactory> FACTORIES = new LinkedHashMap<>();

    private static final Map<String, BiomeDictionary.Type> HABITATS = new HashMap<>();

    static {
        HABITATS.put("plains", BiomeDictionary.Type.PLAINS);
        HABITATS.put("mountains", BiomeDictionary.Type.MOUNTAIN);
        HABITATS.put("snowy", BiomeDictionary.Type.SNOWY);
    }

    private final Map<Id, EntityEntry> entries = new LinkedHashMap<>();
    /** MOD ごとの、次に使う通信の番号。 */
    private final Map<String, Integer> numbers = new HashMap<>();

    /** MOD の preInit の間に呼ばれる。通信の番号は MOD ごとなので、動いている MOD を Forge に読ませるために、ここで作る。 */
    @Override
    public void register(Id id, MobFactory factory) {
        if (entries.size() == MobClasses.ALL.size()) {
            throw new CrossForgeException("CF2109", "生き物 " + id + " を登録できません。1.12.2 で登録できる生き物は、すべての MOD を合わせて "
                    + MobClasses.ALL.size() + " 種類までです", "生き物の種類を減らすか、生き物を足すほかの MOD を外します");
        }
        Class<? extends CrossForgeMob> type = MobClasses.ALL.get(entries.size());
        FACTORIES.put(type, factory);
        entries.put(id, EntityEntryBuilder.create().entity(type).id(NativeValues.location(id), numbers.merge(id.namespace(), 1, Integer::sum) - 1)
                .name(NativeValues.translationKey(id)).tracker(160, 3, true).build());
    }

    @SubscribeEvent
    public void onRegister(RegistryEvent.Register<EntityEntry> event) {
        entries.values().forEach(event.getRegistry()::register);
    }

    /** ほかの MOD のバイオームも出そろってから呼ぶ。 */
    void addSpawns() {
        for (EntityEntry entry : entries.values()) {
            for (MobFactory.Spawn spawn : FACTORIES.get(entry.getEntityClass()).spawns()) {
                for (Biome biome : BiomeDictionary.getBiomes(HABITATS.get(spawn.habitat()))) {
                    biome.getSpawnableList(EnumCreatureType.CREATURE).add(new Biome.SpawnListEntry(
                            entry.getEntityClass().asSubclass(CrossForgeMob.class), spawn.weight(), spawn.min(), spawn.max()));
                }
            }
        }
    }

    /** この版は、チャンクができる時の湧きで {@code getCanSpawnHere} を呼ばない。このイベントは、時間で湧くときにも起きる。 */
    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntity() instanceof CrossForgeMob && !event.isSpawner()) {
            CrossForgeMob mob = (CrossForgeMob) event.getEntity();
            // チャンクができる時は、まだ実体をその場所へ動かしていない
            if (!mob.maySpawn(new BlockPos(event.getX(), event.getY(), event.getZ()), bound -> mob.getRNG().nextInt(bound))) {
                event.setResult(Event.Result.DENY);
            }
        }
    }

    @Override
    public Optional<MobCore> core(EntityBackend.LivingHost living) {
        Entity entity = PlatformEntities.entity(living);
        return entity instanceof CrossForgeMob && !entity.world.isRemote ? Optional.of(((CrossForgeMob) entity).core) : Optional.empty();
    }

    @Override
    public boolean spawn(CrossWorld world, Id type, Position feet, Consumer<MobCore> init) {
        World level = ((PlatformWorld) world).world();
        CrossForgeMob mob = (CrossForgeMob) entries.get(type).newInstance(level);
        mob.setPosition(feet.x(), feet.y(), feet.z());
        // 体の大きさは、段で変わる
        init.accept(mob.core);
        AxisAlignedBB body = mob.getEntityBoundingBox();
        if (!PlayerActions.fits(level, mob, body)) {
            return false;
        }
        return level.spawnEntity(mob);
    }
}
