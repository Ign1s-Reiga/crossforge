package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.reiga7953.crossforge2.runtime.CrossForgeRuntime;
import net.reiga7953.crossforge2.tck.TckMod;
import net.reiga7953.crossforge2.tck.TckNetwork;
import net.reiga7953.crossforge2.tck.TckScenario;
import net.reiga7953.crossforge2.tck.TckSteps;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 適合性テストの NeoForge 側。サーバーが起動したら手順を始め、終わったら保存して止める。 */
@Mod(TckMod.MOD_ID)
public final class PlatformTck {
    private final List<String> sounds = new ArrayList<>();
    /** サーバーの tick をまたぐ手順。始まる前と終わったあとは null。 */
    private TckSteps steps;
    private final List<String> drops = new ArrayList<>();

    public PlatformTck(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, event -> event.register(Registries.ITEM, TckVersion.id(PlatformTckHost.FOREIGN),
                () -> new Item(TckVersion.itemProperties(PlatformTckHost.FOREIGN))));
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, event -> {
            if (event.getSound() != null) {
                sounds.add(TckVersion.name(event.getSound().value()));
            }
        });
        TckEvents.onDrop(stack -> drops.add(PlatformTckHost.describe(stack)));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, this::run);
        TckEvents.onServerTick(server -> {
            if (steps != null && steps.tick()) {
                steps = null;
                server.halt(false);
            }
        });
    }

    private void run(ServerStartedEvent event) {
        if (TckNetwork.ENABLED) {
            TckNetwork.serverStarted(new Host(event.getServer().overworld()));
            NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, logout -> {
                if (TckNetwork.ends()) {
                    event.getServer().halt(false);
                }
            });
            return;
        }
        try {
            steps = TckScenario.run(new Host(event.getServer().overworld()), Path.of("tck-results"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private final class Host extends PlatformTckHost {
        Host(ServerLevel level) {
            super(level, sounds, drops);
        }

        @Override
        ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
            return new FakePlayer(level, profile);
        }

        @Override
        CompoundTag attachments(CompoundTag player) {
            return TckAttachments.of(player);
        }
    }
}
