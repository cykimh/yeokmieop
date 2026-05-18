package io.yeokmieop.api.guestbook;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.auth.CurrentUserId;
import io.yeokmieop.api.guestbook.GuestbookDtos.EntryView;
import io.yeokmieop.api.guestbook.GuestbookDtos.FeedView;
import io.yeokmieop.api.guestbook.GuestbookDtos.PostRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/guestbook")
@Tag(name = "Guestbook")
public class GuestbookController {

    private final GuestbookService service;

    public GuestbookController(GuestbookService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "전체 공유 방명록 (최신순)")
    public FeedView feed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        CurrentUserId.require();
        return service.feed(page, size);
    }

    @PostMapping
    @Operation(summary = "방명록 작성")
    @ResponseStatus(HttpStatus.CREATED)
    public EntryView post(@Valid @RequestBody PostRequest req) {
        return service.post(CurrentUserId.require(), req);
    }
}
