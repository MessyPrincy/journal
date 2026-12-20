package dev.messyprincy.messyJournal.towns;

import java.util.UUID;

public record TownBoardPost(
        long id,
        UUID townId,
        UUID authorId,
        String title,
        String description,
        PostCategory category,
        PostStatus status,
        long createdAt,
        long updatedAt
) {
}