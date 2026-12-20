package dev.messyprincy.messyJournal.towns.gui;

import dev.messyprincy.messyJournal.towns.PostCategory;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TownBoardCreateMenu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, PostCategory> categories = new HashMap<>();

    public TownBoardCreateMenu() {
        inventory = Bukkit.createInventory(
                this,
                27,
                Component.text("Select Post Category", NamedTextColor.GREEN)
        );

        addCategory(10, PostCategory.ANNOUNCEMENT,
                Material.BELL, "Announcement");

        addCategory(12, PostCategory.PROJECT,
                Material.BRICKS, "Project");

        addCategory(14, PostCategory.RESOURCE_REQUEST,
                Material.CHEST, "Resource Request");

        addCategory(16, PostCategory.GENERAL,
                Material.PAPER, "General Discussion");

        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta meta = close.getItemMeta();

        meta.displayName(
                Component.text("Cancel", NamedTextColor.RED)
                        .decoration(TextDecoration.ITALIC, false)
        );

        close.setItemMeta(meta);
        inventory.setItem(22, close);
    }

    private void addCategory(
            int slot,
            PostCategory category,
            Material material,
            String name
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                Component.text(name, NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(List.of(
                Component.text("Click to select this category",
                        NamedTextColor.GRAY)
        ));

        item.setItemMeta(meta);
        inventory.setItem(slot, item);
        categories.put(slot, category);
    }

    public PostCategory getCategory(int slot) {
        return categories.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}