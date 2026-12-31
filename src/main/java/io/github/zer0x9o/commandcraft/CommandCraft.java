package io.github.zer0x9o.commandcraft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Registers the physical tablet. Screen code lives entirely on the client. */
public final class CommandCraft implements ModInitializer {
    /** Stable save identifier shared with the item model and translation key. */
    private static final ResourceKey<Item> KEY =
            ResourceKey.create(
                    Registries.ITEM,
                    Identifier.fromNamespaceAndPath("commandcraft_rts", "rts_tablet"));

    /** Shared item type. Each player receives a separate stack containing one item. */
    public static final Item TABLET = new Item(new Item.Properties().setId(KEY).stacksTo(1));

    /** Fabric constructs this entry point during game startup. */
    public CommandCraft() {}

    /** Issue or recover a tablet on join without overwriting existing equipment. */
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.ITEM, KEY, TABLET);
        ServerPlayConnectionEvents.JOIN.register(
                (handler, sender, server) -> {
                    var inventory = handler.player.getInventory();
                    // Rejoining with a tablet must not create a second one.
                    if (inventory.contains(stack -> stack.getItem() == TABLET)) return;
                    var tablet = new ItemStack(TABLET);
                    // Respect the selected item when joining an existing survival world.
                    if (inventory.getSelectedItem().isEmpty()) inventory.setSelectedItem(tablet);
                    // With no space, leave inventory untouched and retry on the next join.
                    else if (inventory.getFreeSlot() >= 0) inventory.add(tablet);
                });
    }
}
