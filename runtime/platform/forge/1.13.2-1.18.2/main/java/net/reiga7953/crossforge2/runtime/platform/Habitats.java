package net.reiga7953.crossforge2.runtime.platform;

/** 湧く場所の名前と、バイオームの分類。1.19 からは、生成器がタグで書く。 */
final class Habitats {
    private Habitats() {
    }

    /** @param category {@code Biome} の分類の、列挙の名前。{@code MOUNTAIN} は 1.18 から */
    static boolean contains(String habitat, Enum<?> category) {
        switch (habitat) {
            case "plains":
                return category.name().equals("PLAINS");
            case "mountains":
                return category.name().equals("EXTREME_HILLS") || category.name().equals("MOUNTAIN");
            case "snowy":
                return category.name().equals("ICY");
            default:
                return false;
        }
    }
}
