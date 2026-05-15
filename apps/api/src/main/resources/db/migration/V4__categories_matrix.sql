-- V4__categories_matrix.sql : categories를 (era × country) 2D 매트릭스로 확장
-- 컨셉 피벗: 한국사 자격증 → 역사 RPG. 기존 KH_INTRO/KH_ADV 100문항을 KR×(시대 5종)으로 재맵핑.

-- 1) era / country 컬럼 추가 (먼저 nullable로)
ALTER TABLE categories
    ADD COLUMN era      VARCHAR(20),
    ADD COLUMN country  CHAR(2);

-- 2) 한국 5개 시대 카테고리 신규 INSERT
INSERT INTO categories (code, name, era, country) VALUES
    ('KR_ANCIENT',       '한국 고대',  'ANCIENT',       'KR'),
    ('KR_MEDIEVAL',      '한국 중세',  'MEDIEVAL',      'KR'),
    ('KR_EARLY_MODERN',  '한국 근세',  'EARLY_MODERN',  'KR'),
    ('KR_MODERN',        '한국 근대',  'MODERN',        'KR'),
    ('KR_CONTEMPORARY',  '한국 현대',  'CONTEMPORARY',  'KR');

-- 3) 기존 100문항 재태깅 (V2/V3 INSERT 순서에 따른 id 분류)
--    ANCIENT (선사~삼국): 16문항
UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_ANCIENT')
WHERE id IN (1,2,3,4,5,6,7,8,51,52,53,54,55,56,57,97);

--    MEDIEVAL (통일신라~고려, 발해 포함): 24문항
UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_MEDIEVAL')
WHERE id IN (9,10,11,12,13,14,15,16,32,34,49,58,59,60,61,62,63,64,65,81,82,83,86,87);

--    EARLY_MODERN (조선): 33문항
UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_EARLY_MODERN')
WHERE id IN (17,18,19,20,21,22,23,24,25,31,33,37,38,39,41,42,45,46,48,66,67,68,69,70,71,72,73,74,75,90,94,98,99);

--    MODERN (개항~일제): 22문항
UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_MODERN')
WHERE id IN (26,27,28,29,30,35,36,40,43,47,50,76,77,78,79,84,85,88,89,91,95,100);

--    CONTEMPORARY (광복 이후): 5문항
UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_CONTEMPORARY')
WHERE id IN (44,80,92,93,96);

-- 4) quiz_sessions가 옛 카테고리를 참조 중이면 KR_EARLY_MODERN으로 폴백
UPDATE quiz_sessions
SET category_id = (SELECT id FROM categories WHERE code = 'KR_EARLY_MODERN')
WHERE category_id IN (SELECT id FROM categories WHERE code IN ('KH_INTRO','KH_ADV'));

-- 5) 옛 카테고리 제거
DELETE FROM categories WHERE code IN ('KH_INTRO', 'KH_ADV');

-- 6) NOT NULL + 복합 UNIQUE 제약
ALTER TABLE categories
    ALTER COLUMN era SET NOT NULL,
    ALTER COLUMN country SET NOT NULL,
    ADD CONSTRAINT uq_categories_era_country UNIQUE (era, country);

-- 7) 무결성 검증
DO $$
DECLARE
    null_count INT;
    cat_count INT;
    q_count INT;
BEGIN
    SELECT COUNT(*) INTO null_count FROM questions WHERE category_id IS NULL;
    IF null_count > 0 THEN
        RAISE EXCEPTION 'V4 migration: % questions with NULL category_id', null_count;
    END IF;

    SELECT COUNT(*) INTO cat_count FROM categories;
    SELECT COUNT(*) INTO q_count FROM questions;
    RAISE NOTICE 'V4: % categories / % questions after retag', cat_count, q_count;
END $$;
