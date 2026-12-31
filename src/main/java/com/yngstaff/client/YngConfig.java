package com.yngstaff.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class YngConfig {
    private static final Properties VALUES = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yngstaff.properties");

    private YngConfig() {}

    static void load() {
        try {
            Files.createDirectories(FILE.getParent());
            if (Files.exists(FILE)) try (InputStream in = Files.newInputStream(FILE)) { VALUES.load(in); }
        } catch (IOException e) {
            System.err.println("[YNG] Settings could not be read: " + e.getMessage());
        }
    }

    static boolean getBoolean(String key, boolean fallback) {
        return Boolean.parseBoolean(VALUES.getProperty(key, Boolean.toString(fallback)));
    }

    static int getInt(String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(VALUES.getProperty(key, Integer.toString(fallback)))));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    static String getString(String key, String fallback) {
        return VALUES.getProperty(key, fallback);
    }

    static void setBoolean(String key, boolean value) {
        VALUES.setProperty(key, Boolean.toString(value));
        save();
    }

    static void setInt(String key, int value, int min, int max) {
        VALUES.setProperty(key, Integer.toString(Math.max(min, Math.min(max, value))));
        save();
    }

    static void setString(String key, String value, int maxLength) {
        String safe = value == null ? "" : value.replaceAll("[\\r\\n\\t]", " ").trim();
        if (safe.length() > maxLength) safe = safe.substring(0, maxLength);
        VALUES.setProperty(key, safe);
        save();
    }

    private static void save() {
        try (OutputStream out = Files.newOutputStream(FILE)) {
            VALUES.store(out, "YNG STAFF CLIENT settings");
        } catch (IOException e) {
            System.err.println("[YNG] Settings could not be saved: " + e.getMessage());
        }
    }
}
