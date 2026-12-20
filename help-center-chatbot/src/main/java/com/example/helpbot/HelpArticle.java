package com.example.helpbot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** ヘルプセンターの記事 1 件。title はファイル先頭の "# 見出し"、なければファイル名。 */
public record HelpArticle(String title, String path, String body) {

    /**
     * docsDir 以下の .md / .txt をすべて読み込む。
     * プロンプトキャッシュを効かせるため、毎回同じ順序（パス順）で返す。
     */
    public static List<HelpArticle> loadAll(Path docsDir) {
        if (!Files.isDirectory(docsDir)) {
            throw new IllegalArgumentException("ドキュメントのディレクトリが見つかりません: " + docsDir.toAbsolutePath());
        }
        try (Stream<Path> files = Files.walk(docsDir)) {
            return files
                .filter(Files::isRegularFile)
                .filter(p -> {
                    String name = p.getFileName().toString().toLowerCase();
                    return name.endsWith(".md") || name.endsWith(".txt");
                })
                .sorted(Comparator.comparing(p -> docsDir.relativize(p).toString()))
                .map(p -> read(docsDir, p))
                .filter(a -> !a.body().isBlank())
                .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static HelpArticle read(Path docsDir, Path file) {
        try {
            String body = Files.readString(file, StandardCharsets.UTF_8);
            String relPath = docsDir.relativize(file).toString().replace('\\', '/');
            String title = body.lines()
                .map(String::strip)
                .filter(line -> line.startsWith("# "))
                .map(line -> line.substring(2).strip())
                .findFirst()
                .orElse(relPath);
            return new HelpArticle(title, relPath, body);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
