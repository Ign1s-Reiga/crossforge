package net.reiga7953.crossforge2.tck.platform;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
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

/** 適合性テストの Forge 側。サーバーが起動したら手順を始め、終わったら保存して止める。 */
@Mod(TckMod.MOD_ID)
public final class PlatformTck {
    private final List<String> sounds = new ArrayList<>();
    /** サーバーの tick をまたぐ手順。始まる前と終わったあとは null。 */
    private TckSteps steps;
    private final List<String> drops = new ArrayList<>();

    public PlatformTck(FMLJavaModLoadingContext context) {
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> event.register(Registries.ITEM, TckVersion.id(PlatformTckHost.FOREIGN),
                () -> new Item(TckVersion.itemProperties(PlatformTckHost.FOREIGN))));
        CrossForgeRuntime.get().initialize(TckMod.MOD_ID, "2.0", new TckMod());
        PlayLevelSoundEvent.AtPosition.BUS.addListener(event -> {
            if (event.getSound() != null) {
                sounds.add(TckVersion.name(event.getSound().value()));
            }
        });
        // ドロップのイベントが無いので、ワールドに出たアイテムを拾う。手順は、壊す直前に空にし、直後に読む
        EntityJoinLevelEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ItemEntity item) {
                drops.add(PlatformTckHost.describe(item.getItem()));
            }
        });
        ServerStartedEvent.BUS.addListener(this::run);
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> {
            if (steps != null && steps.tick()) {
                steps = null;
                ServerLifecycleHooks.getCurrentServer().halt(false);
            }
        });
    }

    private void run(ServerStartedEvent event) {
        if (TckNetwork.ENABLED) {
            TckNetwork.serverStarted(new Host(event.getServer().overworld()));
            PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(logout -> {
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

        /** 1.20.4 から Forge に FakePlayer が無いので、ふつうのプレイヤーを、どこにもつながっていない接続で作る。 */
        @Override
        ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            return TckLogin.create(level, profile, connection);
        }

        @Override
        CompoundTag attachments(CompoundTag player) {
            return player.getCompoundOrEmpty("ForgeData").getCompoundOrEmpty("crossforge2:attachments");
        }
    }
}
