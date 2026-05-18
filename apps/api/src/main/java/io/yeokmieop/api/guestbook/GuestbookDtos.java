package io.yeokmieop.api.guestbook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class GuestbookDtos {
    private GuestbookDtos() {}

    public record PostRequest(
            @NotBlank @Size(max = 500) String body
    ) {}

    public record EntryView(Long id, String authorName, String body, Instant createdAt) {}

    public record FeedView(List<EntryView> entries, int page, int pageSize, long total) {}
}
