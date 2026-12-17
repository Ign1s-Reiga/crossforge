package net.reiga7953.crossforge.verifier;

import net.reiga7953.crossforge.capability.CapabilityDb;
import net.reiga7953.crossforge.project.Diagnostic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 必要な Capability を各ターゲットの表と照合する（設計書 13 章）。 */
public final class CapabilityCheck {
    private CapabilityCheck() {
    }

    /**
     * @param required 必要な Capability と、それを使っている場所
     * @param guarded  共通コードが問い合わせている Capability。使えないターゲットや既知の差があっても通す
     */
    public static List<Diagnostic> check(CapabilityDb db, Collection<String> targets, Map<String, String> required, Set<String> guarded) {
        List<Diagnostic> diagnostics = new ArrayList<>();
        required.forEach((capability, location) -> {
            String summary = "対応状況: " + targets.stream()
                    .map(target -> target + " " + name(db, capability, target)).collect(Collectors.joining(" / "));
            if (guarded.contains(capability)) {
                return;
            }
            for (String target : targets) {
                CapabilityDb.Entry entry = db.find(capability, target);
                switch (entry.status()) {
                    case NATIVE, ADAPTED, EMULATED -> {
                    }
                    case LIMITED -> diagnostics.add(Diagnostic.warning("CF1202",
                            "'" + capability + "' は " + target + " で既知の差があります: " + String.join("、", entry.notes()), location, summary,
                            "差が問題になる場合は、ctx.capabilities().status(\"" + capability + "\") で調べて処理を分けます。調べていれば、この警告は出ません"));
                    case UNSUPPORTED, TARGET_SPECIFIC -> diagnostics.add(Diagnostic.error("CF1201",
                            "'" + capability + "' は " + target + " で " + name(db, capability, target) + " です", location, summary,
                            "手段 1: ctx.capabilities().ifUsable(\"" + capability + "\", ...) で囲み、使えない場合の処理を書く",
                            "手段 2: crossforge.toml から " + target + " を外す"));
                }
            }
        });
        return diagnostics;
    }

    /** 表に書いてある形の状態名。 */
    public static String name(CapabilityDb db, String capability, String target) {
        return db.find(capability, target).status().name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
    }
}
