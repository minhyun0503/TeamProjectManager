-- =====================================================================
--  대학생 팀프로젝트 관리 프로그램 - DB 전체 생성 스크립트 (learning-version 기준)
--  표 8개: users, teams, team_members, tasks, materials, team_memo, board_posts, pages
--
--  ※ 주의: 맨 위 DROP DATABASE는 기존 DB를 통째로 지운다 (업무·메모·포스트잇·문서 등 모든 데이터 삭제).
--          처음부터 새로 만들 때만 실행하세요. 되돌릴 수 없습니다.
--  ※ 아래 계정은 공개 저장소용 가상 샘플입니다. 실제 DB에 넣을 때는
--     실제 팀원 정보로 바꿔서 실행하고, 바꾼 파일은 커밋하지 마세요.
-- =====================================================================

DROP DATABASE IF EXISTS team_project;
CREATE DATABASE team_project DEFAULT CHARACTER SET utf8mb4;
USE team_project;

-- ① 사용자 (로그인 아이디 = 학번)
CREATE TABLE users (
    user_id    INT AUTO_INCREMENT PRIMARY KEY,
    login_id   VARCHAR(30) NOT NULL UNIQUE,
    password   VARCHAR(100) NOT NULL,
    name       VARCHAR(30) NOT NULL,
    student_no VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ② 팀
CREATE TABLE teams (
    team_id     INT AUTO_INCREMENT PRIMARY KEY,
    team_name   VARCHAR(50) NOT NULL,
    description TEXT,
    leader_id   INT NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (leader_id) REFERENCES users(user_id)
);

-- ③ 팀 소속 (어느 팀에 누가, 어떤 역할로)
CREATE TABLE team_members (
    team_id   INT NOT NULL,
    user_id   INT NOT NULL,
    role      VARCHAR(20) NOT NULL DEFAULT '조원',
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (team_id, user_id),
    FOREIGN KEY (team_id) REFERENCES teams(team_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- ④ 업무 (업무 관리·칸반·진행률·일정 달력이 모두 이 표를 사용)
--    status: '할 일' / '진행 중' / '완료'
CREATE TABLE tasks (
    task_id     INT AUTO_INCREMENT PRIMARY KEY,
    team_id     INT NOT NULL,
    title       VARCHAR(100) NOT NULL,
    description TEXT,
    assignee_id INT NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT '할 일',
    due_date    DATE NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (team_id) REFERENCES teams(team_id),
    FOREIGN KEY (assignee_id) REFERENCES users(user_id)
);

-- ⑤ 자료 (자료 관리 코드 MaterialDAO에 맞춘 구조: 링크는 url 칸)
CREATE TABLE materials (
    material_id INT AUTO_INCREMENT PRIMARY KEY,
    team_id     INT NOT NULL,
    title       VARCHAR(100) NOT NULL,
    description TEXT,
    url         VARCHAR(500) NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (team_id) REFERENCES teams(team_id)
);

-- ⑥ 팀 공동 메모장 (팀마다 1개, version: 저장할 때마다 1씩 증가 → 저장 충돌 확인용)
CREATE TABLE team_memo (
    team_id    INT PRIMARY KEY,
    content    TEXT,
    version    INT NOT NULL DEFAULT 0,
    updated_by INT NULL,
    updated_at DATETIME NULL,
    FOREIGN KEY (team_id) REFERENCES teams(team_id),
    FOREIGN KEY (updated_by) REFERENCES users(user_id)
);

-- ⑦ 아이디어 보드 포스트잇
CREATE TABLE board_posts (
    post_id    INT AUTO_INCREMENT PRIMARY KEY,
    team_id    INT NOT NULL,
    user_id    INT NOT NULL,
    content    VARCHAR(500) NOT NULL,
    color      VARCHAR(20) NOT NULL DEFAULT '노랑',
    likes      INT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (team_id) REFERENCES teams(team_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- ⑧ 문서 페이지
CREATE TABLE pages (
    page_id    INT AUTO_INCREMENT PRIMARY KEY,
    team_id    INT NOT NULL,
    title      VARCHAR(100) NOT NULL,
    content    TEXT,
    updated_by INT NULL,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (team_id) REFERENCES teams(team_id),
    FOREIGN KEY (updated_by) REFERENCES users(user_id)
);

-- ===================== 샘플 데이터 =====================

-- 사용자 5명 (가상 샘플)
INSERT INTO users (login_id, password, name, student_no) VALUES
('20990001', 'demo1234', '샘플팀원1', '20990001'),
('20990002', 'demo1234', '샘플팀원2', '20990002'),
('20990003', 'demo1234', '샘플팀원3', '20990003'),
('20990004', 'demo1234', '샘플팀원4', '20990004'),
('20990005', 'demo1234', '샘플팀원5', '20990005');

-- 팀 1개 (팀장 = 1번)
INSERT INTO teams (team_name, description, leader_id)
VALUES ('자바프로그래밍 3조', '대학생 팀프로젝트 관리 프로그램', 1);

-- 팀 소속
INSERT INTO team_members (team_id, user_id, role) VALUES
(1, 1, '팀장'),
(1, 2, '부조장'),
(1, 3, '조원'),
(1, 4, '조원'),
(1, 5, '조원');

-- 업무 (칸반·진행률·일정 달력 시연용으로 상태와 마감일을 섞어 둠)
INSERT INTO tasks (team_id, title, description, assignee_id, status, due_date) VALUES
(1, 'Java와 MySQL 연결 구현', 'JDBC로 클라우드 DB 연결', 1, '완료', '2026-11-04'),
(1, '로그인 화면 구현', '아이디·비밀번호 확인', 2, '완료', '2026-11-20'),
(1, '업무 관리 화면 구현', '업무 등록·수정·삭제', 4, '진행 중', '2026-12-10'),
(1, '진행률 계산 기능', '팀 전체·개인 진행률', 3, '진행 중', '2026-12-12'),
(1, '자료 관리 화면 구현', '링크 등록과 열기', 5, '할 일', '2026-12-15'),
(1, '최종 발표 자료 정리', '발표 PPT와 시연 준비', 1, '할 일', '2026-12-18');

-- 자료 1건
INSERT INTO materials (team_id, title, description, url)
VALUES (1, '1차 발표자료', '중간발표 PPT', 'https://example.com');

-- ===================== 확인 =====================
SHOW TABLES;

SELECT t.task_id, t.title, u.name AS 담당자, t.due_date, t.status
FROM tasks t
JOIN users u ON t.assignee_id = u.user_id
ORDER BY t.due_date;
