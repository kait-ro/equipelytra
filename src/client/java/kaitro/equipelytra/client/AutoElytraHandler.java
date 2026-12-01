package kaitro.equipelytra.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Core logic: detects the "jump, then jump again while airborne" gesture,
 * swaps an elytra from the main inventory into the chest armor slot, and
 * reverses that swap on landing.
 *
 * All inventory moves go through ClientPlayerInteractionManager.clickSlot,
 * the same call the inventory screen itself makes when you drag an item
 * between slots. That means no GUI needs to be open, there's no visible
 * popup, and the server is kept in sync automatically.
 */
public class AutoElytraHandler {

	// Standard PlayerScreenHandler slot layout (stable across vanilla versions):
	// 0 = craft output, 1-4 = craft grid, 5-8 = armor (helmet,chest,legs,boots),
	// 9-35 = main inventory (27 slots, NOT the hotbar), 36-44 = hotbar, 45 = offhand.
	private static final int CHEST_SLOT = 6;
	private static final int MAIN_INV_START = 9;
	private static final int MAIN_INV_END = 35; // inclusive

	// How many ticks apart the two jumps are allowed to be (20 ticks = 1 second).
	private static final int DOUBLE_JUMP_WINDOW_TICKS = 8;

	private boolean prevJumpPressed = false;
	private boolean prevOnGround = true;

	private boolean waitingForSecondJump = false;
	private int ticksSinceFirstJump = 0;

	// State for an active auto-equip: which inventory slot the elytra came from.
	private boolean active = false;
	private int sourceSlot = -1;

	public void onClientTick(MinecraftClient client) {
		if (!AutoElytraConfig.get().enabled) {
			return;
		}

		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}

		boolean jumpPressed = client.options.jumpKey.isPressed();
		boolean jumpRisingEdge = jumpPressed && !prevJumpPressed;
		boolean onGround = player.isOnGround();

		if (!active) {
			handleJumpDetection(player, jumpRisingEdge, onGround);
		} else if (!prevOnGround && onGround) {
			// Just landed while our auto-equip is active: swap back.
			revertElytra(client.interactionManager, player);
		}

		prevJumpPressed = jumpPressed;
		prevOnGround = onGround;
	}

	private void handleJumpDetection(ClientPlayerEntity player, boolean jumpRisingEdge, boolean onGround) {
		if (waitingForSecondJump) {
			ticksSinceFirstJump++;

			if (jumpRisingEdge && !onGround && ticksSinceFirstJump <= DOUBLE_JUMP_WINDOW_TICKS) {
				waitingForSecondJump = false;
				tryEquipElytra(player);
				return;
			}

			if (onGround || ticksSinceFirstJump > DOUBLE_JUMP_WINDOW_TICKS) {
				waitingForSecondJump = false;
			}
		}

		if (!waitingForSecondJump && jumpRisingEdge && onGround) {
			waitingForSecondJump = true;
			ticksSinceFirstJump = 0;
		}
	}

	private void tryEquipElytra(ClientPlayerEntity player) {
		int elytraSlot = findElytraSlot(player);
		if (elytraSlot == -1) {
			return; // no elytra in inventory, nothing to do
		}

		ClientPlayerInteractionManager interactionManager = MinecraftClient.getInstance().interactionManager;
		if (interactionManager == null) {
			return;
		}

		moveStack(interactionManager, player, elytraSlot, CHEST_SLOT);

		active = true;
		sourceSlot = elytraSlot;
	}

	private void revertElytra(ClientPlayerInteractionManager interactionManager, ClientPlayerEntity player) {
		ItemStack chestStack = player.playerScreenHandler.getSlot(CHEST_SLOT).getStack();
		if (!chestStack.isOf(Items.ELYTRA)) {
			// Something else is in the chest slot now (player manually changed gear
			// mid-flight); don't touch it, just stop tracking.
			active = false;
			sourceSlot = -1;
			return;
		}

		int targetSlot = sourceSlot;
		if (targetSlot < MAIN_INV_START || targetSlot > MAIN_INV_END
				|| !player.playerScreenHandler.getSlot(targetSlot).getStack().isEmpty()) {
			targetSlot = findEmptySlot(player);
		}

		if (targetSlot == -1) {
			// No room anywhere: leave the elytra equipped rather than risk
			// dropping an item. We'll try again next tick (e.g. once the
			// player frees up a slot or picks something up elsewhere).
			return;
		}

		moveStack(interactionManager, player, CHEST_SLOT, targetSlot);

		active = false;
		sourceSlot = -1;
	}

	/**
	 * Moves whatever is in fromSlot into toSlot, swapping back whatever
	 * was in toSlot (if anything) into fromSlot. Mirrors exactly what
	 * dragging an item between two slots in the inventory screen does.
	 */
	private void moveStack(ClientPlayerInteractionManager interactionManager, ClientPlayerEntity player, int fromSlot, int toSlot) {
		int syncId = player.playerScreenHandler.syncId;

		interactionManager.clickSlot(syncId, fromSlot, 0, SlotActionType.PICKUP, player);
		interactionManager.clickSlot(syncId, toSlot, 0, SlotActionType.PICKUP, player);

		if (!player.playerScreenHandler.getCursorStack().isEmpty()) {
			interactionManager.clickSlot(syncId, fromSlot, 0, SlotActionType.PICKUP, player);
		}
	}

	private int findElytraSlot(ClientPlayerEntity player) {
		for (int i = MAIN_INV_START; i <= MAIN_INV_END; i++) {
			if (player.playerScreenHandler.getSlot(i).getStack().isOf(Items.ELYTRA)) {
				return i;
			}
		}
		return -1;
	}

	private int findEmptySlot(ClientPlayerEntity player) {
		for (int i = MAIN_INV_START; i <= MAIN_INV_END; i++) {
			if (player.playerScreenHandler.getSlot(i).getStack().isEmpty()) {
				return i;
			}
		}
		return -1;
	}
}