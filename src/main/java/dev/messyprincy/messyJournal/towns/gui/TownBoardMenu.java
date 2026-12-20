package dev.messyprincy.messyJournal.towns.gui;

import dev.messyprincy.messyJournal.towns.PostStatus;
import dev.messyprincy.messyJournal.towns.TownBoardPost;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TownBoardMenu implements InventoryHolder {

    public enum Tab {
        ACTIVE,
        RESOLVED
    }

    private final Inventory inventory;
    private final Tab tab;
    private final Map<Integer, TownBoardPost> posts = new HashMap<>();

    public TownBoardMenu(Player player, List<TownBoardPost> townPosts) {
        this(player, townPosts, Tab.ACTIVE);
    }

    public TownBoardMenu(
            Player player,
            List<TownBoardPost> townPosts,
            Tab tab
    ) {
        this.tab = tab;

        inventory = Bukkit.createInventory(
                this,
                54,
                Component.text("Town Message Board", NamedTextColor.DARK_GREEN)
        );

        displayPosts(townPosts);
        displayNavigation();
    }

    private void displayPosts(List<TownBoardPost> townPosts) {
        int slot = 0;

        for (TownBoardPost post : townPosts) {
            boolean belongsInTab = tab == Tab.ACTIVE
                    ? post.status() == PostStatus.OPEN
                    || post.status() == PostStatus.IN_PROGRESS
                    : post.status() == PostStatus.COMPLETED;

            if (!belongsInTab) {
                continue;
            }

            if (slot >= 45) {
                break;
            }

            Material material = switch (post.category()) {
                case ANNOUNCEMENT -> Material.BELL;
                case PROJECT -> Material.BRICKS;
                case RESOURCE_REQUEST -> Material.CHEST;
                case GENERAL -> Material.PAPER;
            };

            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();

            meta.displayName(
                    Component.text(post.title(), NamedTextColor.YELLOW)
                            .decoration(TextDecoration.ITALIC, false)
            );

            meta.lore(List.of(
                    Component.text("Category: " + post.category(), NamedTextColor.GRAY),
                    Component.text("Status: " + post.status(), NamedTextColor.GRAY),
                    Component.text("Author: " + getAuthorName(post.authorId()), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("Click to view this post", NamedTextColor.GREEN)
            ));

            item.setItemMeta(meta);
            inventory.setItem(slot, item);
            posts.put(slot, post);
            slot++;
        }

        if (slot == 0) {
            ItemStack empty = new ItemStack(Material.GRAY_DYE);
            ItemMeta meta = empty.getItemMeta();

            meta.displayName(
                    Component.text(
                            tab == Tab.ACTIVE
                                    ? "No active posts"
                                    : "No resolved posts",
                            NamedTextColor.GRAY
                    ).decoration(TextDecoration.ITALIC, false)
            );

            empty.setItemMeta(meta);
            inventory.setItem(22, empty);
        }
    }

    private String getAuthorName(java.util.UUID uuid) {
        String name = Bukkit.getOfflinePlayer(uuid).getName();
        return name != null ? name : uuid.toString();
    }

    private void displayNavigation() {
        ItemStack active = new ItemStack(
                tab == Tab.ACTIVE ? Material.LIME_CONCRETE : Material.GREEN_CONCRETE
        );
        ItemMeta activeMeta = active.getItemMeta();

        activeMeta.displayName(
                Component.text("Active Posts", NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
        );

        active.setItemMeta(activeMeta);
        inventory.setItem(45, active);

        ItemStack resolved = new ItemStack(
                tab == Tab.RESOLVED ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE
        );
        ItemMeta resolvedMeta = resolved.getItemMeta();

        resolvedMeta.displayName(
                Component.text("Resolved Posts", NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
        );

        resolved.setItemMeta(resolvedMeta);
        inventory.setItem(46, resolved);

        ItemStack create = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta createMeta = create.getItemMeta();

        createMeta.displayName(
                Component.text("Create Post", NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
        );

        createMeta.lore(List.of(
                Component.text("Create a new town board post", NamedTextColor.GRAY)
        ));

        create.setItemMeta(createMeta);
        inventory.setItem(48, create);

        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();

        closeMeta.displayName(
                Component.text("Close", NamedTextColor.RED)
                        .decoration(TextDecoration.ITALIC, false)
        );

        close.setItemMeta(closeMeta);
        inventory.setItem(49, close);
    }

    public TownBoardPost getPost(int slot) {
        return posts.get(slot);
    }

    public Tab getTab() {
        return tab;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}