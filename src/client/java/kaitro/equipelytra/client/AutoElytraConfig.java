package kaitro.equipelytra.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tiny, dependency-free config: just a single on/off switch.
 * Stored as plain JSON in the standard Fabric config folder.
 */
public class AutoElytraConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("equipelytra.json");

	public boolean enabled = true;

	private static AutoElytraConfig instance;

	public static AutoElytraConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static AutoElytraConfig load() {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
				AutoElytraConfig loaded = GSON.fromJson(reader, AutoElytraConfig.class);
				if (loaded != null) {
					return loaded;
				}
			} catch (IOException ignored) {
				// fall through to defaults
			}
		}
		return new AutoElytraConfig();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException ignored) {
			// not critical enough to crash over
		}
	}
}