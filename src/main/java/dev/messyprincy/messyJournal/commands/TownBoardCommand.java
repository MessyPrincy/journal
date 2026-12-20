package dev.messyprincy.messyJournal.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.messyprincy.messyJournal.MessyJournal;
import dev.messyprincy.messyJournal.towns.TownBoardPost;
import dev.messyprincy.messyJournal.towns.gui.TownBoardMenu;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.List;

public class TownBoardCommand {

    private final MessyJournal plugin;

    public TownBoardCommand(MessyJournal plugin) {
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        return Commands.literal("board")
                .requires(source -> source.getSender() instanceof Player)
                .executes(context -> {
                    Entity executor = context.getSource().getExecutor();

                    if (!(executor instanceof Player player)) {
                        return Command.SINGLE_SUCCESS;
                    }

                    if (plugin.getTownMessageBoard()
                            .getTownId(player).isEmpty()) {
                        player.sendMessage(Component.text(
                                "You must belong to a town to use its message board.",
                                NamedTextColor.RED
                        ));
                        return Command.SINGLE_SUCCESS;
                    }

                    try {
                        List<TownBoardPost> posts =
                                plugin.getTownMessageBoard().getPosts(player);

                        TownBoardMenu menu =
                                new TownBoardMenu(player, posts);

                        player.openInventory(menu.getInventory());

                    } catch (SQLException e) {
                        plugin.getLogger().severe(
                                "Failed to load town board posts: " + e.getMessage()
                        );
                        player.sendMessage(Component.text(
                                "There was an error loading your town's board.",
                                NamedTextColor.RED
                        ));
                    }

                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }
}
