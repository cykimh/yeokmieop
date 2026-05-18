package io.yeokmieop.api.guestbook;

import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthService;
import io.yeokmieop.api.guestbook.GuestbookDtos.PostRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class GuestbookIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    @Autowired GuestbookService guestbook;
    @Autowired AuthService authService;

    private UUID signup(String nick) {
        int n = SEQ.incrementAndGet();
        return authService.signup(new SignupRequest(
                "gb%d@test.local".formatted(n), "password1234", nick + n
        )).user().id();
    }

    @Test
    void post_then_appears_in_shared_feed_newest_first() {
        UUID a = signup("작성자A");
        UUID b = signup("작성자B");

        var first = guestbook.post(a, new PostRequest("첫 번째 글"));
        var second = guestbook.post(b, new PostRequest("두 번째 글"));

        assertThat(first.authorName()).startsWith("작성자A");
        assertThat(second.authorName()).startsWith("작성자B");

        var feed = guestbook.feed(0, 20);
        assertThat(feed.total()).isGreaterThanOrEqualTo(2);
        // 최신순: 두 번째 글이 첫 번째보다 앞
        var bodies = feed.entries().stream().map(GuestbookDtos.EntryView::body).toList();
        int idxSecond = bodies.indexOf("두 번째 글");
        int idxFirst = bodies.indexOf("첫 번째 글");
        assertThat(idxSecond).isGreaterThanOrEqualTo(0);
        assertThat(idxFirst).isGreaterThan(idxSecond);
    }

    @Test
    void feed_is_globally_shared_across_users() {
        UUID a = signup("글로벌A");
        String marker = "공유확인-" + UUID.randomUUID();
        guestbook.post(a, new PostRequest(marker));

        // 다른 페이지 크기로 조회해도 동일 피드(전체 공유)
        var feed = guestbook.feed(0, 50);
        assertThat(feed.entries()).anyMatch(e -> marker.equals(e.body()));
    }
}
