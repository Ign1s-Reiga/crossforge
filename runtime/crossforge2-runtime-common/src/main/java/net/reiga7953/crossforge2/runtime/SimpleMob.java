package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.blockentity.DataField;
import net.reiga7953.crossforge2.api.entity.CrossLiving;
import net.reiga7953.crossforge2.api.item.CrossItemStack;
import net.reiga7953.crossforge2.api.mob.CrossMob;
import net.reiga7953.crossforge2.api.mob.CrossMobType;
import net.reiga7953.crossforge2.api.world.CrossPlayer;
import net.reiga7953.crossforge2.api.world.CrossWorld;
import net.reiga7953.crossforge2.api.world.Position;
import net.reiga7953.crossforge2.spi.EntityBackend.LivingHost;
import net.reiga7953.crossforge2.spi.MobCore.Order;
import net.reiga7953.crossforge2.spi.MobFactory.Body;
import net.reiga7953.crossforge2.spi.StackBackend;

import java.util.Optional;

/** 処理 1 回の範囲の、{@link MobInstance} への窓口。 */
final class SimpleMob implements CrossMob {
    private final MobInstance owner;
    private final EventScope scope;

    SimpleMob(MobInstance owner, EventScope scope) {
        this.owner = owner;
        this.scope = scope;
    }

    @Override
    public CrossMobType type() {
        return owner.type;
    }

    @Override
    public CrossLiving living() {
        return owner.type.runtime.living(scope, owner.host.living());
    }

    @Override
    public CrossWorld world() {
        return scope.bind(CrossWorld.class, owner.host.world());
    }

    @Override
    public <T> T get(DataField<T> field) {
        return owner.get(field);
    }

    @Override
    public <T> void set(DataField<T> field, T value) {
        owner.set(field, value);
    }

    @Override
    public int age() {
        return owner.host.age();
    }

    @Override
    public void setAge(int ticks) {
        owner.host.setAge(ticks);
    }

    @Override
    public boolean hasCustomName() {
        return owner.host.hasCustomName();
    }

    @Override
    public void drop(CrossItemStack stack) {
        CrossItemStack given = (CrossItemStack) EventScope.unwrap(stack);
        if (!given.isEmpty()) {
            StackBackend stacks = owner.type.runtime.backend().stacks();
            owner.host.drop(stacks.copy(given, given.count()));
        }
    }

    @Override
    public void remove() {
        owner.host.remove();
    }

    @Override
    public boolean canAttack(CrossLiving target) {
        LivingHost host = host(target);
        return host.health() > 0 && owner.host.canAttack(host);
    }

    @Override
    public float strike(CrossLiving target, float amount) {
        SimpleEntities.Living.checkAmount(amount);
        LivingHost host = host(target);
        float before = host.health();
        if (before <= 0) {
            return 0;
        }
        owner.host.strike(host, amount);
        return Math.max(0, before - host.health());
    }

    private static LivingHost host(CrossLiving living) {
        return ((SimpleEntities.Living) EventScope.unwrap(living)).host;
    }

    @Override
    public void walkTo(Position feet, double speed) {
        Arguments.position(feet);
        if (!(speed >= 0 && speed <= 4)) {
            throw new IllegalArgumentException("歩く速さの倍率は 0 から 4 です: " + speed);
        }
        owner.order = new Order(true, Optional.of(feet), speed);
    }

    @Override
    public void stay() {
        owner.order = new Order(true, Optional.empty(), 0);
    }

    @Override
    public void roam() {
        owner.order = MobInstance.ROAM;
    }

    @Override
    public boolean mount(CrossPlayer player) {
        return owner.mount((CrossPlayer) EventScope.unwrap(player));
    }

    @Override
    public Optional<CrossPlayer> rider() {
        return owner.host.rider().map(player -> scope.bind(CrossPlayer.class, player));
    }

    @Override
    public boolean hasRoom(int stage) {
        if (!owner.type.isStage(stage)) {
            throw new IllegalArgumentException(owner.type.id + " に段 " + stage + " はありません");
        }
        Body body = owner.type.body(stage);
        double half = owner.host.age() < 0 ? 0.5 : 1;
        return owner.host.hasRoom(0, 0, 0, body.width() * half, body.height() * half);
    }
}
