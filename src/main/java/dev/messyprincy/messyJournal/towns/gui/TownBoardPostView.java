package dev.messyprincy.messyJournal.towns.gui;

import dev.messyprincy.messyJournal.towns.TownBoardPost;
import dev.messyprincy.messyJournal.towns.TownBoardReply;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import dev.messyprincy.messyJournal.towns.PostStatus;
import java.util.UUID;

import java.util.ArrayList;
import java.util.List;

public class TownBoardPostView implements InventoryHolder {

    private final Inventory inventory;
    private final TownBoardPost post;

    public TownBoardPostView(
            TownBoardPost post,
            List<TownBoardReply> replies,
            UUID viewerId
    ) {
        inventory = Bukkit.createInventory(
                this,
                54,
                Component.text("Town Board Post", NamedTextColor.DARK_GREEN)
        );

        this.post = post;

        displayPost(post);
        displayReplies(replies);
        displayReplyButton();
        displayBackButton();
        displayCompleteButton(viewerId);
    }

    private void displayPost(TownBoardPost post) {
        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                Component.text(post.title(), NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        );

        List<Component> lore = new ArrayList<>();

        lore.add(Component.text(
                "Category: " + post.category(),
                NamedTextColor.GRAY
        ));

        lore.add(Component.text(
                "Status: " + post.status(),
                NamedTextColor.GRAY
        ));

        lore.add(Component.text(
                "Author: " + getAuthorName(post.authorId()),
                NamedTextColor.GRAY
        ));

        lore.add(Component.empty());
        lore.add(Component.text("Description:", NamedTextColor.GREEN));

        // Split description into readable lines.
        String description = post.description();

        for (int i = 0; i < description.length(); i += 40) {
            lore.add(Component.text(
                    description.substring(i, Math.min(i + 40, description.length())),
                    NamedTextColor.WHITE
            ));
        }

        meta.lore(lore);
        item.setItemMeta(meta);

        inventory.setItem(4, item);
    }

    public TownBoardPost getPost() {
        return post;
    }

    private void displayReplies(List<TownBoardReply> replies) {
        int slot = 9;
        int replyNumber = 1;

        for (TownBoardReply reply : replies) {
            if (slot >= 45) {
                break;
            }

            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();

            meta.displayName(
                    Component.text(
                            getAuthorName(reply.authorId()),
                            NamedTextColor.YELLOW
                    ).decoration(TextDecoration.ITALIC, false)
            );

            meta.lore(List.of(
                    Component.text(reply.content(), NamedTextColor.WHITE),
                    Component.empty(),
                    Component.text(
                            "Reply #" + replyNumber,
                            NamedTextColor.GRAY
                    )
            ));

            item.setItemMeta(meta);
            inventory.setItem(slot, item);

            slot++;
            replyNumber++;
        }

        if (replies.isEmpty()) {
            ItemStack empty = new ItemStack(Material.GRAY_DYE);
            ItemMeta meta = empty.getItemMeta();

            meta.displayName(
                    Component.text("No replies yet", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false)
            );

            empty.setItemMeta(meta);
            inventory.setItem(22, empty);
        }
    }

    private void displayBackButton() {
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta meta = back.getItemMeta();

        meta.displayName(
                Component.text("Back to Board", NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
        );

        back.setItemMeta(meta);
        inventory.setItem(49, back);
    }

    private String getAuthorName(java.util.UUID uuid) {
        String name = Bukkit.getOfflinePlayer(uuid).getName();
        return name != null ? name : uuid.toString();
    }

    private void displayCompleteButton(UUID viewerId) {
        // Only show this button to the post creator.
        if (!post.authorId().equals(viewerId)) {
            return;
        }

        // Don't show it if the post is already completed.
        if (post.status() == PostStatus.COMPLETED) {
            return;
        }

        ItemStack item = new ItemStack(Material.LIME_CONCRETE);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                Component.text("Mark as Done", NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(List.of(
                Component.text(
                        "Mark this post as completed.",
                        NamedTextColor.GRAY
                )
        ));

        item.setItemMeta(meta);
        inventory.setItem(50, item);
    }

    private void displayReplyButton() {
        ItemStack reply = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = reply.getItemMeta();

        meta.displayName(
                Component.text("Add Reply", NamedTextColor.GREEN)
                        .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(List.of(
                Component.text("Write a reply to this post", NamedTextColor.GRAY)
        ));

        reply.setItemMeta(meta);
        inventory.setItem(48, reply);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}