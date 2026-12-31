package com.example.showyardannex;

import com.example.showyard.api.Guests;
import net.reiga7953.crossforge2.api.ModContext;
import net.reiga7953.crossforge2.api.ModInitializer;

/** 前提の MOD のクラスを、直接呼べることだけを確かめる。 */
public final class Annex implements ModInitializer {
    @Override
    public void onInitialize(ModContext ctx) {
        Guests.greet(ctx.modId());
    }
}
