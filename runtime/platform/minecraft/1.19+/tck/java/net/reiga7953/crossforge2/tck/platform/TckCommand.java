package net.reiga7953.crossforge2.tck.platform;

import net.minecraft.server.MinecraftServer;

/** コマンドの実行。1.19 で、メソッドの名前が変わった。 */
final class TckCommand {
    private TckCommand() {
    }

    static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
    }
}
