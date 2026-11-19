package com.aniruddho_roy.delete.delete.additional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.stream.Collectors;

public final class Theme {
    public static final String STYLESHEET = stylesheet();

    private static String stylesheet() {
        try (var source = Theme.class.getResourceAsStream(Constants.LIGHT_STYLESHEET)) {
            if (source == null) throw new IOException("Missing light stylesheet");
            String palette = Constants.COLORS.entrySet().stream()
                    .map(color -> "-app-" + color.getKey() + ": " + color.getValue() + ";")
                    .collect(Collectors.joining("\n"));
            var file = Files.createTempFile("pr-workspace-light-", ".css");
            file.toFile().deleteOnExit();
            Files.writeString(file, ".root {\n" + palette + "\n}\n"
                    + new String(source.readAllBytes(), StandardCharsets.UTF_8), StandardCharsets.UTF_8);
            return file.toUri().toString();
        } catch (IOException error) {
            throw new UncheckedIOException("Could not load the light theme", error);
        }
    }

    private Theme() {}
}
