-- ============================================================
-- RDS for Oracle에 쇼핑몰 계정(sqlid)을 만드는 스크립트
-- RDS를 만들 때 정한 마스터 사용자(admin)로 접속하여 한 번만 실행합니다.
-- CHANGE_ME를 GitHub Secrets의 DB_PASSWORD와 같은 값으로 바꿉니다.
-- ============================================================

CREATE USER oraman IDENTIFIED BY "oracle";

GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE, CREATE VIEW TO oraman;
ALTER USER oraman QUOTA UNLIMITED ON USERS;

SELECT username, account_status FROM dba_users WHERE username = 'ORAMAN';

EXIT;
