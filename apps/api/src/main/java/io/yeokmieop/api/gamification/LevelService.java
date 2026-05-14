package io.yeokmieop.api.gamification;

import io.yeokmieop.api.user.User;
import org.springframework.stereotype.Component;

/**
 * 레벨 임계치 계산 + 사용자 객체에 exp 적용.
 * 임계치: floor(100 * level^1.5).
 */
@Component
public class LevelService implements User.LevelTable {

    @Override
    public int threshold(int currentLevel) {
        return (int) Math.floor(100.0 * Math.pow(currentLevel, 1.5));
    }

    public LevelUpResult applyExp(User user, int gained) {
        int beforeLevel = user.getLevel();
        user.addExp(gained, this);
        int afterLevel = user.getLevel();
        return new LevelUpResult(beforeLevel, afterLevel, gained);
    }

    public record LevelUpResult(int previousLevel, int newLevel, int expGained) {
        public boolean leveledUp() { return newLevel > previousLevel; }
    }
}
