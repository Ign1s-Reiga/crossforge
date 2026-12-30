package net.reiga7953.crossforge.content;

import net.reiga7953.crossforge.project.Targets;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * 素材の総称、バニラのブロックとアイテム、ポーション効果、生き物、音声の表を、ランタイムが依存なしで読める形（properties）で、ターゲットごとに書き出す。
 * {@code ItemDef.tags} と {@code Registrar.vanillaItem}、{@code Registrar.vanillaBlock}、{@code Entities.vanillaEffect}、{@code MobDef} の餌と音の名前は起動してから決まるので、ランタイムにも表が要る。使えないものの値は空。引数: 出力先のリソースフォルダ
 */
final class GroupExport {
    private GroupExport() {
    }

    public static void main(String[] args) throws IOException {
        ContentDb db = new ContentDb();
        for (String target : Targets.ids()) {
            write(args[0], "groups", target, db.tables().get(ContentDb.Kind.GROUP).keySet(), group -> db.template(group, target));
            write(args[0], "items", target, db.tables().get(ContentDb.Kind.ITEM).keySet(), item -> db.item(item, target).map(ContentDb.ItemRef::id));
            write(args[0], "blocks", target, db.tables().get(ContentDb.Kind.BLOCK).keySet(), block -> db.block(block, target).map(ContentDb.BlockRef::text));
            write(args[0], "effects", target, db.tables().get(ContentDb.Kind.EFFECT).keySet(), effect -> db.effect(effect, target));
            write(args[0], "entities", target, db.tables().get(ContentDb.Kind.ENTITY).keySet(), entity -> db.entity(entity, target));
            write(args[0], "items", target, db.tables().get(ContentDb.Kind.ITEM).keySet(), item -> db.item(item, target).map(ContentDb.ItemRef::id));
            write(args[0], "sounds", target, db.tables().get(ContentDb.Kind.SOUND).keySet(), sound -> db.sound(sound, target));
        }
    }

    private static void write(String root, String kind, String target, Set<String> ids, Function<String, Optional<String>> value) throws IOException {
        StringBuilder list = new StringBuilder();
        for (String id : new TreeSet<>(ids)) {
            // キーの区切りとみなされないように、: を逃がす
            list.append(id.replace(":", "\\:")).append('=').append(value.apply(id).orElse("")).append('\n');
        }
        Files.writeString(Files.createDirectories(Path.of(root, "crossforge2", kind)).resolve(target + ".properties"), list);
    }
}
