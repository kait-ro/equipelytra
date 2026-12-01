package kaitro.equipelytra.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Only loaded by Fabric Loader if ModMenu is actually installed, so this
 * class (and its ModMenuApi reference) is never touched otherwise.
 *
 * Deliberately not using Cloth Config here: a single checkbox doesn't need
 * a config-screen library, this keeps the mod small and dependency-light.
 */
public class ModMenuIntegration implements ModMenuApi {

	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new Screen(Text.literal("Equipelytra Settings")) {

			private ButtonWidget toggleButton;

			@Override
			protected void init() {
				AutoElytraConfig config = AutoElytraConfig.get();

				toggleButton = ButtonWidget.builder(toggleText(config.enabled), button -> {
					config.enabled = !config.enabled;
					button.setMessage(toggleText(config.enabled));
				}).dimensions(this.width / 2 - 100, this.height / 2 - 12, 200, 20).build();
				this.addDrawableChild(toggleButton);

				this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> {
					AutoElytraConfig.get().save();
					this.client.setScreen(parent);
				}).dimensions(this.width / 2 - 100, this.height / 2 + 16, 200, 20).build());
			}

			private Text toggleText(boolean enabled) {
				return Text.literal("Auto-equip elytra: " + (enabled ? "ON" : "OFF"));
			}

			@Override
			public void render(DrawContext context, int mouseX, int mouseY, float delta) {
				this.renderBackground(context, mouseX, mouseY, delta);
				super.render(context, mouseX, mouseY, delta);
			}

			@Override
			public void close() {
				AutoElytraConfig.get().save();
				this.client.setScreen(parent);
			}
		};
	}
}