-- V5__fix_categories_country_type.sql
-- categories.country 를 CHAR(2)(bpchar) → VARCHAR(2)로 변경.
-- Hibernate 7의 String 기본 매핑(VARCHAR)과 일치시켜 schema validation 통과.
-- ISO 2자리 국가 코드는 고정폭 패딩이 불필요하므로 VARCHAR(2)가 적절.

ALTER TABLE categories ALTER COLUMN country TYPE VARCHAR(2);
