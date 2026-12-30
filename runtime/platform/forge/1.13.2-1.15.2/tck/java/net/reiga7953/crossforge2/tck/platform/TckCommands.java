package net.reiga7953.crossforge2.tck.platform;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** コマンドの書き方の違い。 */
final class TckCommands {
    private static final Pattern UUID_DATA = Pattern.compile("UUID:\\[I;(-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+)]");

    private TckCommands() {
    }

    /** UUID を 4 つの整数で書く形は、1.16 から。 */
    static String translate(String command) {
        Matcher uuid = UUID_DATA.matcher(command);
        return uuid.find() ? command.replace(uuid.group(), "UUIDMost:" + pair(uuid.group(1), uuid.group(2)) + "L,UUIDLeast:" + pair(uuid.group(3), uuid.group(4)) + "L") : command;
    }

    private static long pair(String high, String low) {
        return Long.parseLong(high) << 32 | Integer.parseInt(low) & 0xffffffffL;
    }
}
