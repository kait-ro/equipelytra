# equipelytra

A client-side Fabric mod for Minecraft 26.3. Double-jump to swap an elytra out of your
inventory into your chest slot, land to swap your chestplate back. No hotbar shuffling,
no inventory GUI popup.

## Status: abandoned, unbuilt

This project was never compiled or run. It stalled at the very first build attempt,
blocked by a local toolchain mismatch (project targets Java 25, the dev machine had
Java 21), and the decision at that point was to drop it rather than install a Java 25
JDK. The code below is a single, never-tested first draft.

A CI build was also attempted (run on commit `0bec745`, Dec 1 2026) and failed for a
separate reason: `build.gradle` line 41 calls `modCompileOnly()` with the ModMenu
dependency still set to the placeholder version `REPLACE_ME`, which Gradle can't
resolve. This confirms the `modmenu_version` placeholder noted below was never filled
in. No further CI runs are planned since the project is abandoned.

## Intended features

- Double-jump (first jump while grounded, second jump within a short window while
  airborne) pulls an elytra from the main inventory (never the hotbar) and equips it
  to the chest slot.
- Landing swaps the chestplate (or nothing, if none was equipped) back into the chest
  slot, and returns the elytra to the exact inventory slot it came from.
- If that original slot got occupied by something else while flying, it falls back to
  the first empty slot in the main inventory. If there's no free slot anywhere, it
  does nothing and leaves the elytra equipped rather than risk dropping an item;
  it retries on the next tick.
- Repeated double-jumps while already gliding are ignored, so an accidental second
  trigger mid-flight can't unequip the elytra.
- Swaps use `ClientPlayerInteractionManager.clickSlot`, the same call the inventory
  screen itself makes when dragging items between slots. No GUI is opened, nothing
  passes through the hotbar, and the server stays in sync automatically.
- A single on/off toggle, persisted as `config/equipelytra.json`, with an optional
  ModMenu settings screen (soft dependency, hand-rolled screen, no Cloth Config).

## Where it stands, file by file

- `src/client/java/kaitro/equipelytra/client/EquipelytraClient.java` — registers the
  tick handler. Done.
- `src/client/java/kaitro/equipelytra/client/AutoElytraHandler.java` — all the actual
  logic (jump-gesture detection, the slot-swap dance, landing revert). Written, never
  compiled or tested.
- `src/client/java/kaitro/equipelytra/client/AutoElytraConfig.java` — JSON config
  load/save. Written, never tested.
- `src/client/java/kaitro/equipelytra/client/ModMenuIntegration.java` — ModMenu screen.
  Written, never tested. Requires `modmenu_version` in `gradle.properties` to actually
  be filled in (it's a placeholder, `REPLACE_ME`, right now) and the
  `maven.terraformersmc.com` repository to resolve. This is what broke the CI build
  (see Status above): the same placeholder is referenced directly in `build.gradle`
  line 41.
- Old Fabric-template leftovers (`Equipelytra.java`, the `mixin` package, the main
  mixins json) were meant to be deleted since this mod never needed mixins and is
  client-only, but deletion was never confirmed as actually done in the real repo.

## Known unverified risk points

None of this was checked against the real Minecraft 26.3 / Yarn mappings (no network
access to Fabric's Maven to confirm). If anyone resumes this, the first build attempt
will likely surface compile errors on one of:

- `player.playerScreenHandler` (field name on `PlayerEntity`)
- `SlotActionType.PICKUP` (enum location/name)
- `client.options.jumpKey` (field name on `GameOptions`)
- `ButtonWidget.builder(...)` (GUI widget API shape)

These are long-stable Yarn names historically, but "historically" stops at this
model's training cutoff, well before Minecraft 26.3 existed.

## To actually resume this

1. Install a Java 25 JDK, point `JAVA_HOME`/Gradle's toolchain at it.
2. Fill in `modmenu_version` in `gradle.properties` and the matching reference in
   `build.gradle` line 41 (check
   [modrinth.com/mod/modmenu/versions](https://modrinth.com/mod/modmenu/versions) for
   a build matching Minecraft 26.3).
3. Delete the dead files listed above if not already gone.
4. `./gradlew build`, fix whatever compile errors appear.
5. `./gradlew runClient`, actually test the double-jump gesture and tune
   `DOUBLE_JUMP_WINDOW_TICKS` in `AutoElytraHandler.java` by feel.

## License

CC0-1.0 (unchanged from the Fabric example-mod template this was scaffolded from).