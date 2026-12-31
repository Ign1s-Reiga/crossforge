import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/** 文字の絵から、16 × 16 の画像を作る。このフォルダで {@code java Textures.java} と打つ。画像もコミットするので、ふだんのビルドでは使わない。 */
class Textures {
    private static final Map<Character, Integer> COLORS = Map.of('.', 0, 'c', 0xFFB07854, 'd', 0xFF8A5A3C, 'l', 0xFFD09A72, 'w', 0xFFEFE6D8, 'g', 0xFF787882, 'k', 0xFF282832);

    private static final Map<String, List<String>> PICTURES = Map.of(
            "item/clay", List.of(
                    "................", "................", "................", ".....llllll.....", "...llllcccccd...", "..lllcccccccdd..", "..llcccccccccd..", ".llccccccccccdd.",
                    ".lccccccccccccd.", ".lccccccccccccd.", ".cccccccccccddd.", "..cccccccccddd..", "..dccccccddddd..", "....dddddddd....", "................", "................"),
            // 粘土の玉に重ねる、判の跡
            "item/clay_mark", List.of(
                    "................", "................", "................", "................", "................", "......wwww......", ".....w....w.....", "....w..ww..w....",
                    "....w.w..w.w....", "....w..ww..w....", ".....w....w.....", "......wwww......", "................", "................", "................", "................"),
            "block/tile", List.of(
                    "cccccccdcccccccd", "clllllcdclllllcd", "clccccddclccccdd", "clccccddclccccdd", "clccccddclccccdd", "clccccddclccccdd", "ccdddddcccdddddd", "dddddddddddddddd",
                    "cccccccdcccccccd", "clllllcdclllllcd", "clccccddclccccdd", "clccccddclccccdd", "clccccddclccccdd", "clccccddclccccdd", "ccdddddcccdddddd", "dddddddddddddddd"),
            "block/lid", List.of(
                    "kkkkkkkkkkkkkkkk", "kggggggggggggggk", "kgwwwwwwwwwwwwgk", "kgwggggggggggwgk", "kgwggggggggggwgk", "kgwggkkkkkkggwgk", "kgwggkddddkggwgk", "kgwggkddddkggwgk",
                    "kgwggkddddkggwgk", "kgwggkddddkggwgk", "kgwggkkkkkkggwgk", "kgwggggggggggwgk", "kgwggggggggggwgk", "kgwwwwwwwwwwwwgk", "kggggggggggggggk", "kkkkkkkkkkkkkkkk"),
            "block/catalogue_top", List.of(
                    "dddddddddddddddd", "dccccccccccccccd", "dcwwwwwddwwwwwcd", "dcwggwwddwwggwcd", "dcwwwwwddwwwwwcd", "dcwgggwddwgggwcd", "dcwwwwwddwwwwwcd", "dcwggwwddwwggwcd",
                    "dcwwwwwddwwwwwcd", "dcwgggwddwgggwcd", "dcwwwwwddwwwwwcd", "dcwggwwddwwggwcd", "dcwwwwwddwwwwwcd", "dcddddddddddddcd", "dccccccccccccccd", "dddddddddddddddd"),
            "block/catalogue_side", List.of(
                    "dddddddddddddddd", "dlllllllllllllld", "dccccccccccccccd", "dcwwwwwwwwwwwwcd", "dcwggggwwggggwcd", "dcwwwwwwwwwwwwcd", "dcwgggggggwwwwcd", "dcwwwwwwwwwwwwcd",
                    "dcwgggggwwwwwwcd", "dcwwwwwwwwwwwwcd", "dcwggggggggwwwcd", "dcwwwwwwwwwwwwcd", "dccccccccccccccd", "dccccccccccccccd", "dccccccccccccccd", "dddddddddddddddd"),
            "block/counter_top", List.of(
                    "kkkkkkkkkkkkkkkk", "kggggggggggggggk", "kgwwwwwwwwwwwwgk", "kgwwllllllllwwgk", "kgwllcccccccdwgk", "kgwlccccccccdwgk", "kgwlccccccccdwgk", "kgwlccccccccdwgk",
                    "kgwlccccccccdwgk", "kgwlccccccccdwgk", "kgwlcccccccddwgk", "kgwdddddddddwwgk", "kgwwwwwwwwwwwwgk", "kgwwwwwwwwwwwwgk", "kggggggggggggggk", "kkkkkkkkkkkkkkkk"),
            "block/counter_side", List.of(
                    "kkkkkkkkkkkkkkkk", "kggggggggggggggk", "kkkkkkkkkkkkkkkk", "dllllllllllllllc", "dcccccccccccccdc", "dcckkkkkkkkkkcdc", "dcckkkkkkkkkkcdc", "dcckkllllllkkcdc",
                    "dcckllccccddkcdc", "dcckccccccddkcdc", "dcckcccccdddkcdc", "dcckkkkkkkkkkcdc", "dcccccccccccccdc", "dcccccccccccccdc", "dddddddddddddddc", "dddddddddddddddd"));

    public static void main(String[] args) throws Exception {
        for (Map.Entry<String, List<String>> picture : PICTURES.entrySet()) {
            BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < 256; i++) {
                image.setRGB(i % 16, i / 16, COLORS.get(picture.getValue().get(i / 16).charAt(i % 16)));
            }
            ImageIO.write(image, "png", new File("src/common/resources/crossforge/textures/" + picture.getKey() + ".png"));
        }
    }
}
