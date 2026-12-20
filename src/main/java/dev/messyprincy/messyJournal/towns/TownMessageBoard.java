package dev.messyprincy.messyJournal.towns;

import com.alessiodp.parties.api.interfaces.PartiesAPI;
import com.alessiodp.parties.api.interfaces.PartyPlayer;
import dev.messyprincy.messyJournal.MessyJournal;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class TownMessageBoard {

    private final MessyJournal plugin;
    private final PartiesAPI partiesAPI;
    private final TownBoardStorage storage;

    public TownMessageBoard(
            MessyJournal plugin,
            PartiesAPI partiesAPI,
            TownBoardStorage storage
    ) {
        this.plugin = plugin;
        this.partiesAPI = partiesAPI;
        this.storage = storage;
    }

    public Optional<UUID> getTownId(Player player) {
        PartyPlayer partyPlayer =
                partiesAPI.getPartyPlayer(player.getUniqueId());

        if (partyPlayer == null || !partyPlayer.isInParty()) {
            return Optional.empty();
        }

        return Optional.ofNullable(partyPlayer.getPartyId());
    }

    public long createPost(
            Player player,
            String title,
            String description,
            PostCategory category
    ) throws SQLException {

        UUID townId = getTownId(player)
                .orElseThrow(() ->
                        new IllegalStateException("You are not in a town."));

        return storage.createPost(
                townId,
                player.getUniqueId(),
                title,
                description,
                category
        );
    }

    public List<TownBoardPost> getPosts(Player player)
            throws SQLException {

        Optional<UUID> townId = getTownId(player);

        if (townId.isEmpty()) {
            return List.of();
        }

        return storage.getPosts(townId.get());
    }

    public Optional<TownBoardPost> getPost(Player player, long postId)
            throws SQLException {

        Optional<UUID> townId = getTownId(player);

        if (townId.isEmpty()) {
            return Optional.empty();
        }

        return storage.getPost(postId)
                .filter(post -> post.townId().equals(townId.get()));
    }

    public long createReply(
            Player player,
            long postId,
            String content
    ) throws SQLException {

        TownBoardPost post = getPost(player, postId)
                .orElseThrow(() ->
                        new IllegalStateException("Post not found in your town."));

        return storage.createReply(
                post.id(),
                player.getUniqueId(),
                content
        );
    }

    public List<TownBoardReply> getReplies(Player player, long postId)
            throws SQLException {

        if (getPost(player, postId).isEmpty()) {
            return List.of();
        }

        return storage.getReplies(postId);
    }

    public boolean updateStatus(
            Player player,
            long postId,
            PostStatus status
    ) throws SQLException {

        Optional<TownBoardPost> post = getPost(player, postId);

        if (post.isEmpty()
                || !post.get().authorId().equals(player.getUniqueId())) {
            return false;
        }

        return storage.updateStatus(postId, status);
    }

    public boolean deletePost(Player player, long postId)
            throws SQLException {

        Optional<TownBoardPost> post = getPost(player, postId);

        if (post.isEmpty()
                || !post.get().authorId().equals(player.getUniqueId())) {
            return false;
        }

        return storage.deletePost(postId);
    }
}