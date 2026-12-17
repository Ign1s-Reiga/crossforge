package net.reiga7953.crossforge.xref;

import net.reiga7953.crossforge.project.Diagnostic;
import net.reiga7953.crossforge.project.DiagnosticException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.stream.Stream;

/**
 * 対応表の元になるデータ。再配布の条件がそれぞれ違うので同梱せず、利用者が指示したときに配布元から取得する（設計書 9 章）。
 * 内容は変わらないものだけを使い、SHA-256 を固定して、差し替えられたファイルを使わないようにする。
 */
enum MappingData {
    MCP_SRG("mcp-1.12.2-srg.zip", "1.12.2 の難読化名と SRG 名（MCP）", 1,
            "https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp/1.12.2/mcp-1.12.2-srg.zip",
            "bea27218818448851594889bf7d984df614ffc698bbe41599dd6237d627e3782"),
    MCP_NAMES("mcp_stable-39-1.12.zip", "SRG 名と MCP 名（MCP stable_39）", 1,
            "https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_stable/39-1.12/mcp_stable-39-1.12.zip",
            "13a31f28c11f8f395ffe7e8563ade459f5a0ee46493abbbde3ce6e9493ac4152"),
    LEGACY_INTERMEDIARY("legacy-1.12.2.tiny", "1.12.2 の intermediary（Legacy Intermediaries、CC0）", 1,
            "https://raw.githubusercontent.com/Legacy-Fabric/Legacy-Intermediaries/04d5556a2e/mappings/1.12.2.tiny",
            "4b69b2fdb4bc32281c6a93133d0b40d7307db904c052171e997207c8d9be45e3"),
    INTERMEDIARY("intermediary-1.21.11-v2.jar", "1.21.11 の intermediary（Fabric、CC0）", 1,
            "https://maven.fabricmc.net/net/fabricmc/intermediary/1.21.11/intermediary-1.21.11-v2.jar",
            "f45b9530d0becae596fd48743e3ee1733cc2cdc69128cdb7d8d3571de163ab87"),
    OFFICIAL_NAMES("client-1.21.11.txt", "1.21.11 の公式 mapping（Mojang。再配布はできない）", 12,
            "https://piston-data.mojang.com/v1/objects/031a68bebf55d824f66d6573d8c752f0e1bf232a/client.txt",
            "517799a8485e107e932dc1bd27c002b2d0b9207eb2396b685bcfe6c3321a9fbd"),
    CLIENT("client-26.2.jar", "26.2 のクライアント本体（Mojang。再配布はできない）", 39,
            "https://piston-data.mojang.com/v1/objects/2dc72797acbc1b63fc16a11c4ac393605f453754/client.jar",
            "40896ee9f1e2bec3c934daac7e93d41e9e3d9c2f8ae0ca366d52ffbfd1afa290");

    private final String file;
    private final String description;
    private final int megabytes;
    private final String url;
    private final String sha256;

    MappingData(String file, String description, int megabytes, String url, String sha256) {
        this.file = file;
        this.description = description;
        this.megabytes = megabytes;
        this.url = url;
        this.sha256 = sha256;
    }

    Path in(Path folder) {
        return folder.resolve(file);
    }

    /** 足りないものがあれば、取得するものの一覧を示して CF1602 で止める。 */
    static void require(Path folder) {
        if (!Stream.of(values()).allMatch(data -> Files.isRegularFile(data.in(folder)))) {
            throw new DiagnosticException(Diagnostic.error("CF1602", "対応表のデータがまだありません", folder.toString(),
                    "crossforge xref --download で、次のファイルを配布元から取得します（合計 約 " + Stream.of(values()).mapToInt(data -> data.megabytes).sum() + " MB）",
                    Stream.of(values()).map(data -> data.description + ": " + data.url).toArray(String[]::new)));
        }
    }

    static void download(Path folder) throws IOException, InterruptedException {
        Files.createDirectories(folder);
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build();
        for (MappingData data : values()) {
            if (Files.isRegularFile(data.in(folder))) {
                continue;
            }
            System.out.println("取得しています: " + data.description);
            Path partial = Files.createTempFile(folder, data.file, ".part");
            try {
                int status = client.send(HttpRequest.newBuilder(URI.create(data.url)).timeout(Duration.ofMinutes(5)).build(),
                        HttpResponse.BodyHandlers.ofFile(partial)).statusCode();
                if (status != 200) {
                    throw data.failure("配布元が " + status + " を返しました");
                }
                data.accept(partial, folder);
            } catch (IOException e) {
                throw data.failure("通信に失敗しました: " + e);
            } finally {
                Files.deleteIfExists(partial);
            }
        }
    }

    /** 内容を確かめてから、使う場所に移す。 */
    void accept(Path downloaded, Path folder) throws IOException {
        String actual = sha256(downloaded);
        if (!actual.equals(sha256)) {
            throw failure("内容が想定と違います（SHA-256 " + actual + "）");
        }
        Files.move(downloaded, in(folder), StandardCopyOption.REPLACE_EXISTING);
    }

    private DiagnosticException failure(String reason) {
        return new DiagnosticException(Diagnostic.error("CF1603", description + " を取得できません。" + reason, url,
                "時間をおいて、もう一度 crossforge xref --download を実行します"));
    }

    private static String sha256(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
