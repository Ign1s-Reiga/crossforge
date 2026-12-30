package com.example.carryover;

import net.reiga7953.crossforge2.api.Handle;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;
import net.reiga7953.crossforge2.api.event.UseResult;
import net.reiga7953.crossforge2.api.item.DataKey;
import net.reiga7953.crossforge2.api.item.DataType;
import net.reiga7953.crossforge2.api.modern.AttachmentDef;
import net.reiga7953.crossforge2.api.modern.Attachments;
import net.reiga7953.crossforge2.api.modern.PlayerAttachment;
import net.reiga7953.crossforge2.api.registry.ItemDef;
import net.reiga7953.crossforge2.api.registry.Registrar;
import net.reiga7953.crossforge2.api.world.CrossSound;
import net.reiga7953.crossforge2.api.world.SoundCategory;

/**
 * API 1 で保存したデータを API 2 で読めるかを確かめる MOD（tckCompat）。carryover-v1 とは、API の版と import 以外は同じにする。
 * 右クリックで、アイテムの uses を 1、プレイヤーの mana を 7 増やし、音を鳴らす。
 */
public final class Carryover implements ModInitializer {
    @Override
    public void onInitialize(ModContext ctx) {
        Registrar r = ctx.module(Registrar.class);
        DataKey<Integer> uses = r.dataKey("uses", DataType.INT, 0);
        // API 1 の forge-1.12.2 には Data Attachment が無い
        PlayerAttachment<Integer> mana = ctx.capabilities().isUsable("modern.data-attachment")
                ? ctx.module(Attachments.class).player("mana", AttachmentDef.create(DataType.INT, 0)) : null;
        Handle<CrossSound> ping = r.sound("ping");
        r.item("token", ItemDef.create().maxStackSize(1).onUse(use -> {
            if (use.isClientWorld()) {
                return UseResult.SUCCESS;
            }
            use.stack().set(uses, use.stack().get(uses) + 1);
            if (mana != null) {
                mana.set(use.player(), mana.get(use.player()) + 7);
            }
            use.world().playSound(use.player().position(), ping, SoundCategory.PLAYERS, 1.0f, 1.0f);
            return UseResult.SUCCESS;
        }));
    }
}
