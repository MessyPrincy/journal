package dev.messyprincy.messyJournal.towns;

import dev.messyprincy.messyJournal.MessyJournal;
import dev.messyprincy.messyJournal.towns.gui.TownBoardCreateMenu;
import dev.messyprincy.messyJournal.towns.gui.TownBoardMenu;
import dev.messyprincy.messyJournal.towns.gui.TownBoardPostView;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import dev.messyprincy.messyJournal.towns.PostStatus;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TownBoardListener implements Listener {

    private final MessyJournal plugin = MessyJournal.instance;

    private final Map<UUID, PendingPost> pendingPosts =
            new ConcurrentHashMap<>();

    private final Map<UUID, PendingReply> pendingReplies =
            new ConcurrentHashMap<>();

    private record PendingReply(
            UUID townId,
            long postId
    ) {}

    private enum InputStage {
        TITLE,
        DESCRIPTION
    }

    private record PendingPost(
            UUID townId,
            PostCategory category,
            InputStage stage,
            String title
    ) {}

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getInventory().getHolder(false)
                instanceof TownBoardPostView postView) {

            event.setCancelled(true);

            if (event.getClickedInventory() != event.getInventory()) {
                return;
            }

            // Back to board
            if (event.getSlot() == 49) {
                try {
                    var posts = plugin.getTownMessageBoard()
                            .getPosts(player);

                    player.openInventory(
                            new TownBoardMenu(player, posts).getInventory()
                    );

                } catch (SQLException e) {
                    player.closeInventory();
                    player.sendMessage(Component.text(
                            "Failed to reload the town board.",
                            NamedTextColor.RED
                    ));
                }

                return;
            }

            // Mark post as done
            if (event.getSlot() == 50) {
                TownBoardPost post = postView.getPost();

                if (!post.authorId().equals(player.getUniqueId())) {
                    return;
                }

                UUID townId = plugin.getTownMessageBoard()
                        .getTownId(player).orElse(null);

                if (townId == null || !townId.equals(post.townId())) {
                    player.closeInventory();
                    player.sendMessage(Component.text(
                            "You are no longer a member of this town.",
                            NamedTextColor.RED
                    ));
                    return;
                }

                try {
                    plugin.getTownMessageBoard().updateStatus(
                            player,
                            post.id(),
                            PostStatus.COMPLETED
                    );

                    TownBoardPost updatedPost = plugin.getTownMessageBoard()
                            .getPost(player, post.id())
                            .orElse(null);

                    if (updatedPost != null) {
                        var replies = plugin.getTownMessageBoard()
                                .getReplies(player, updatedPost.id());

                        player.openInventory(
                                new TownBoardPostView(
                                        updatedPost,
                                        replies,
                                        player.getUniqueId()
                                ).getInventory()
                        );
                    }

                    player.sendMessage(Component.text(
                            "Post marked as completed!",
                            NamedTextColor.GREEN
                    ));

                } catch (SQLException | IllegalStateException e) {
                    plugin.getLogger().severe(
                            "Failed to update town board post: " + e.getMessage()
                    );

                    player.sendMessage(Component.text(
                            "Failed to update post status.",
                            NamedTextColor.RED
                    ));
                }

                return;
            }

            // Add reply
            if (event.getSlot() == 48) {
                TownBoardPost post = postView.getPost();

                UUID townId = plugin.getTownMessageBoard()
                        .getTownId(player).orElse(null);

                if (townId == null || !townId.equals(post.townId())) {
                    player.closeInventory();
                    player.sendMessage(Component.text(
                            "You are no longer a member of this town.",
                            NamedTextColor.RED
                    ));
                    return;
                }

                pendingReplies.put(
                        player.getUniqueId(),
                        new PendingReply(townId, post.id())
                );

                player.closeInventory();

                player.sendMessage(Component.text(
                        "Enter your reply in chat. Type 'cancel' to abort.",
                        NamedTextColor.YELLOW
                ));

                return;
            }

            return;
        }

        if (event.getInventory().getHolder(false)
                instanceof TownBoardMenu menu) {

            event.setCancelled(true);

            if (event.getClickedInventory() != menu.getInventory()) {
                return;
            }

            // Active posts
            if (event.getSlot() == 45) {
                try {
                    var posts = plugin.getTownMessageBoard().getPosts(player);

                    player.openInventory(
                            new TownBoardMenu(
                                    player,
                                    posts,
                                    TownBoardMenu.Tab.ACTIVE
                            ).getInventory()
                    );
                } catch (SQLException e) {
                    player.sendMessage(Component.text(
                            "Failed to load active posts.",
                            NamedTextColor.RED
                    ));
                }
                return;
            }

// Resolved posts
            if (event.getSlot() == 46) {
                try {
                    var posts = plugin.getTownMessageBoard().getPosts(player);

                    player.openInventory(
                            new TownBoardMenu(
                                    player,
                                    posts,
                                    TownBoardMenu.Tab.RESOLVED
                            ).getInventory()
                    );
                } catch (SQLException e) {
                    player.sendMessage(Component.text(
                            "Failed to load resolved posts.",
                            NamedTextColor.RED
                    ));
                }
                return;
            }

            if (event.getSlot() == 49) {
                player.closeInventory();
                return;
            }

            if (event.getSlot() == 48) {
                player.openInventory(
                        new TownBoardCreateMenu().getInventory()
                );
                return;
            }

            TownBoardPost selectedPost = menu.getPost(event.getSlot());

            if (selectedPost == null) {
                return;
            }

            try {
                TownBoardPost post = plugin.getTownMessageBoard()
                        .getPost(player, selectedPost.id())
                        .orElse(null);

                if (post == null) {
                    player.sendMessage(Component.text(
                            "That post is no longer available.",
                            NamedTextColor.RED
                    ));
                    return;
                }

                var replies = plugin.getTownMessageBoard()
                        .getReplies(player, post.id());

                TownBoardPostView postView =
                        new TownBoardPostView(
                                post,
                                replies,
                                player.getUniqueId()
                        );

                player.openInventory(postView.getInventory());

            } catch (SQLException e) {
                plugin.getLogger().severe(
                        "Failed to load town board post: " + e.getMessage()
                );

                player.sendMessage(Component.text(
                        "Failed to load that post.",
                        NamedTextColor.RED
                ));
            }

            return;
        }

        if (event.getInventory().getHolder(false)
                instanceof TownBoardCreateMenu menu) {

            event.setCancelled(true);

            if (event.getClickedInventory() != menu.getInventory()) {
                return;
            }

            if (event.getSlot() == 22) {
                player.closeInventory();
                return;
            }

            PostCategory category = menu.getCategory(event.getSlot());

            if (category == null) {
                return;
            }

            UUID townId = plugin.getTownMessageBoard()
                    .getTownId(player).orElse(null);

            if (townId == null) {
                player.closeInventory();
                player.sendMessage(Component.text(
                        "You must belong to a town to create a post.",
                        NamedTextColor.RED
                ));
                return;
            }

            pendingPosts.put(player.getUniqueId(),
                    new PendingPost(
                            townId,
                            category,
                            InputStage.TITLE,
                            null
                    ));

            player.closeInventory();
            player.sendMessage(Component.text(
                    "Enter your post title in chat. Type 'cancel' to abort.",
                    NamedTextColor.YELLOW
            ));
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof TownBoardMenu
            || event.getInventory().getHolder(false) instanceof TownBoardCreateMenu
            || event.getInventory().getHolder(false) instanceof TownBoardPostView) {
        event.setCancelled(true);
    }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onLegacyChat(org.bukkit.event.player.AsyncPlayerChatEvent event) {
        UUID id = event.getPlayer().getUniqueId();

        if (pendingPosts.containsKey(id) || pendingReplies.containsKey(id)) {
            event.setCancelled(true);
            event.getRecipients().clear();
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();

        if (!pendingPosts.containsKey(id) && !pendingReplies.containsKey(id)) {
            return;
        }

        event.setCancelled(true);
        // Also clear recipients as a belt-and-braces measure
        event.viewers().clear();

        String message = PlainTextComponentSerializer.plainText()
                .serialize(event.message()).trim();

        Bukkit.getScheduler().runTask(plugin, () -> {
            PendingPost post = pendingPosts.get(id);
            PendingReply reply = pendingReplies.get(id);
            if (post != null) {
                processInput(player, message, post);
            } else if (reply != null) {
                processReply(player, message, reply);
            }
        });
    }

    private void processReply(
            Player player,
            String message,
            PendingReply pending
    ) {
        UUID playerId = player.getUniqueId();

        if (!pending.equals(pendingReplies.get(playerId))) {
            return;
        }

        if (message.equalsIgnoreCase("cancel")) {
            pendingReplies.remove(playerId);

            player.sendMessage(Component.text(
                    "Reply cancelled.",
                    NamedTextColor.RED
            ));
            return;
        }

        if (message.isBlank()) {
            player.sendMessage(Component.text(
                    "Your reply cannot be empty.",
                    NamedTextColor.RED
            ));
            return;
        }

        if (message.length() > 1000) {
            player.sendMessage(Component.text(
                    "Replies cannot exceed 1000 characters.",
                    NamedTextColor.RED
            ));
            return;
        }

        UUID currentTown = plugin.getTownMessageBoard()
                .getTownId(player).orElse(null);

        if (!pending.townId().equals(currentTown)) {
            pendingReplies.remove(playerId);

            player.sendMessage(Component.text(
                    "Your town changed. Reply cancelled.",
                    NamedTextColor.RED
            ));
            return;
        }

        try {
            plugin.getTownMessageBoard().createReply(
                    player,
                    pending.postId(),
                    message
            );

            pendingReplies.remove(playerId);

            player.sendMessage(Component.text(
                    "Your reply was posted!",
                    NamedTextColor.GREEN
            ));

            TownBoardPost post = plugin.getTownMessageBoard()
                    .getPost(player, pending.postId())
                    .orElse(null);

            if (post != null) {
                var replies = plugin.getTownMessageBoard()
                        .getReplies(player, post.id());

                player.openInventory(
                        new TownBoardPostView(
                                post,
                                replies,
                                player.getUniqueId()
                        ).getInventory()
                );
            }

        } catch (SQLException | IllegalStateException e) {
            pendingReplies.remove(playerId);

            plugin.getLogger().severe(
                    "Failed to create town board reply: " + e.getMessage()
            );

            player.sendMessage(Component.text(
                    "Failed to save your reply.",
                    NamedTextColor.RED
            ));
        }
    }

    private void processInput(
            Player player,
            String message,
            PendingPost pending
    ) {
        UUID playerId = player.getUniqueId();

        if (!pending.equals(pendingPosts.get(playerId))) {
            return;
        }

        if (message.equalsIgnoreCase("cancel")) {
            pendingPosts.remove(playerId);
            player.sendMessage(Component.text(
                    "Post creation cancelled.",
                    NamedTextColor.RED
            ));
            return;
        }

        if (message.isBlank()) {
            player.sendMessage(Component.text(
                    "Your input cannot be empty. Try again.",
                    NamedTextColor.RED
            ));
            return;
        }

        if (pending.stage() == InputStage.TITLE) {
            if (message.length() > 100) {
                player.sendMessage(Component.text(
                        "Titles cannot exceed 100 characters.",
                        NamedTextColor.RED
                ));
                return;
            }

            pendingPosts.put(playerId, new PendingPost(
                    pending.townId(),
                    pending.category(),
                    InputStage.DESCRIPTION,
                    message
            ));

            player.sendMessage(Component.text(
                    "Now enter your post description in chat.",
                    NamedTextColor.YELLOW
            ));
            return;
        }

        if (message.length() > 2000) {
            player.sendMessage(Component.text(
                    "Descriptions cannot exceed 2000 characters.",
                    NamedTextColor.RED
            ));
            return;
        }

        UUID currentTown = plugin.getTownMessageBoard()
                .getTownId(player).orElse(null);

        if (!pending.townId().equals(currentTown)) {
            pendingPosts.remove(playerId);
            player.sendMessage(Component.text(
                    "Your town changed. Post creation cancelled.",
                    NamedTextColor.RED
            ));
            return;
        }

        try {
            plugin.getTownMessageBoard().createPost(
                    player,
                    pending.title(),
                    message,
                    pending.category()
            );

            pendingPosts.remove(playerId);

            player.sendMessage(Component.text(
                    "Your post was successfully created!",
                    NamedTextColor.GREEN
            ));

            player.performCommand("board");

        } catch (SQLException | IllegalStateException e) {
            pendingPosts.remove(playerId);
            plugin.getLogger().severe(
                    "Failed to create town board post: " + e.getMessage()
            );

            player.sendMessage(Component.text(
                    "Something went wrong while creating your post.",
                    NamedTextColor.RED
            ));
        }
    }
}