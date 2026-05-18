-- V6__nine_era_categories.sql
-- 시대 분류를 한국사 표준 9단계로 세분화. V4의 5 era(ANCIENT/MEDIEVAL/
-- EARLY_MODERN/MODERN/CONTEMPORARY)를 폐기하고 9 era로 재태깅.
-- id→era 매핑은 V2/V3 시드의 주제 주석 블록 + 문항 content를 근거로 도출.

-- 0) 구 카테고리의 code/era를 임시 변경 (UNIQUE(code), UNIQUE(era,country)
--    제약이 신규 INSERT와 충돌하지 않도록; 특히 era 'CONTEMPORARY' 재사용 위해)
UPDATE categories
SET code = code || '_OLD', era = era || '_OLD'
WHERE code IN ('KR_ANCIENT','KR_MEDIEVAL','KR_EARLY_MODERN','KR_MODERN','KR_CONTEMPORARY');

-- 1) 9개 신규 카테고리 (모두 country='KR')
INSERT INTO categories (code, name, era, country) VALUES
  ('KR_PREHISTORIC_GOJOSEON', '선사·고조선',          'PREHISTORIC_GOJOSEON', 'KR'),
  ('KR_THREE_KINGDOMS',       '삼국',                 'THREE_KINGDOMS',       'KR'),
  ('KR_NORTH_SOUTH',          '남북국(통일신라·발해)', 'NORTH_SOUTH',          'KR'),
  ('KR_GORYEO',               '고려',                 'GORYEO',               'KR'),
  ('KR_JOSEON_EARLY',         '조선 전기',            'JOSEON_EARLY',         'KR'),
  ('KR_JOSEON_LATE',          '조선 후기',            'JOSEON_LATE',          'KR'),
  ('KR_ENLIGHTENMENT',        '개항기',               'ENLIGHTENMENT',        'KR'),
  ('KR_JAPANESE_OCCUPATION',  '일제강점기',           'JAPANESE_OCCUPATION',  'KR'),
  ('KR_CONTEMPORARY',         '현대',                 'CONTEMPORARY',         'KR');

-- 2) 100문항 재태깅 (V2 id 1-50, V3 id 51-100; 합계 100)
UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_PREHISTORIC_GOJOSEON')
WHERE id IN (1,2,3,51,52);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_THREE_KINGDOMS')
WHERE id IN (4,5,6,7,8,53,54,55,56,57);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_NORTH_SOUTH')
WHERE id IN (9,10,11,32,58,59,60,81,97);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_GORYEO')
WHERE id IN (12,13,14,15,16,34,49,61,62,63,64,65,82,83,86,87);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_JOSEON_EARLY')
WHERE id IN (17,18,19,38,39,41,66,67,68,69);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_JOSEON_LATE')
WHERE id IN (20,21,22,23,24,25,31,33,37,42,45,46,48,70,71,72,73,74,75,90,94,98,99);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_ENLIGHTENMENT')
WHERE id IN (26,27,28,40,43,47,76,77,78,84,88,91,95,100);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_JAPANESE_OCCUPATION')
WHERE id IN (29,30,35,36,50,79,85,89);

UPDATE questions SET category_id = (SELECT id FROM categories WHERE code = 'KR_CONTEMPORARY')
WHERE id IN (44,80,92,93,96);

-- 3) 구 카테고리를 참조하는 세션을 대표 카테고리로 폴백
UPDATE quiz_sessions
SET category_id = (SELECT id FROM categories WHERE code = 'KR_JOSEON_EARLY')
WHERE category_id IN (
  SELECT id FROM categories WHERE code LIKE 'KR_%_OLD'
);

-- 4) 구 5개 카테고리 제거 (재태깅 완료 후 — questions/sessions 모두 이동됨)
DELETE FROM categories WHERE code LIKE 'KR_%_OLD';

-- 5) 무결성 검증
DO $$
DECLARE
    null_count INT;
    cat_count INT;
    q_count INT;
BEGIN
    SELECT COUNT(*) INTO null_count FROM questions WHERE category_id IS NULL;
    IF null_count > 0 THEN
        RAISE EXCEPTION 'V6: % questions with NULL category_id', null_count;
    END IF;

    SELECT COUNT(*) INTO cat_count FROM categories;
    SELECT COUNT(*) INTO q_count FROM questions;
    IF cat_count <> 9 THEN
        RAISE EXCEPTION 'V6: expected 9 categories, got %', cat_count;
    END IF;
    RAISE NOTICE 'V6: % categories / % questions after 9-era retag', cat_count, q_count;
END $$;
