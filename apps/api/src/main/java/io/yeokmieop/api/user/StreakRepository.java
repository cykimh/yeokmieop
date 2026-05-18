package io.yeokmieop.api.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface StreakRepository extends JpaRepository<Streak, UUID> {

    /** 결석 1일 이상(오늘 미활동) 사용자만 반환. 배치에서 사용. */
    List<Streak> findByLastActiveDateLessThan(LocalDate date);
}
