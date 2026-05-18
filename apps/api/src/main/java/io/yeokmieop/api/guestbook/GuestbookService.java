package io.yeokmieop.api.guestbook;

import io.yeokmieop.api.guestbook.GuestbookDtos.EntryView;
import io.yeokmieop.api.guestbook.GuestbookDtos.FeedView;
import io.yeokmieop.api.guestbook.GuestbookDtos.PostRequest;
import io.yeokmieop.api.user.User;
import io.yeokmieop.api.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GuestbookService {

    private static final int MAX_PAGE_SIZE = 50;

    private final GuestbookRepository entries;
    private final UserRepository users;

    public GuestbookService(GuestbookRepository entries, UserRepository users) {
        this.entries = entries;
        this.users = users;
    }

    @Transactional
    public EntryView post(UUID userId, PostRequest req) {
        GuestbookEntry saved = entries.save(new GuestbookEntry(userId, req.body().trim()));
        String name = users.findById(userId).map(User::getNickname).orElse("(알 수 없음)");
        return new EntryView(saved.getId(), name, saved.getBody(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public FeedView feed(int page, int size) {
        int p = Math.max(0, page);
        int s = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        Page<GuestbookEntry> pageData =
                entries.findAllByOrderByCreatedAtDesc(PageRequest.of(p, s));

        List<UUID> authorIds = pageData.getContent().stream()
                .map(GuestbookEntry::getUserId).distinct().toList();
        Map<UUID, String> nameById = users.findAllById(authorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getNickname));

        List<EntryView> views = pageData.getContent().stream()
                .map(e -> new EntryView(
                        e.getId(),
                        nameById.getOrDefault(e.getUserId(), "(알 수 없음)"),
                        e.getBody(),
                        e.getCreatedAt()))
                .toList();

        return new FeedView(views, p, s, pageData.getTotalElements());
    }
}
