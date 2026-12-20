package dev.messyprincy.messyJournal.towns;

import java.util.UUID;

public record TownBoardReply(
        long id,
        long postId,
        UUID authorId,
        String content,
        long createdAt
) {
}