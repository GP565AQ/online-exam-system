-- ============================================================
-- 在线考试系统 数据库初始化脚本
-- MySQL 8.0 / UTF-8mb4
-- ============================================================
CREATE DATABASE IF NOT EXISTS exam_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE exam_system;

-- 1. 系统用户表
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
    real_name VARCHAR(50) COMMENT '姓名',
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT' COMMENT '角色: ADMIN/TEACHER/STUDENT',
    class_name VARCHAR(50) COMMENT '班级',
    status TINYINT DEFAULT 1 COMMENT '1启用 0禁用',
    attempt_limit INT NOT NULL DEFAULT 3 COMMENT '答题次数上限（默认3）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- 2. 题目分类表
DROP TABLE IF EXISTS question_category;
CREATE TABLE question_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL COMMENT '分类名称',
    description VARCHAR(255),
    parent_id BIGINT DEFAULT 0,
    sort INT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目分类';

-- 3. 题目表
DROP TABLE IF EXISTS question;
CREATE TABLE question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type VARCHAR(20) NOT NULL COMMENT '题型: SINGLE/MULTI/JUDGE/SHORT',
    content TEXT NOT NULL COMMENT '题目内容',
    options JSON COMMENT '选项 JSON',
    answer TEXT COMMENT '答案',
    key_points JSON COMMENT '主观题判分要点 JSON',
    score INT DEFAULT 5 COMMENT '分值',
    category_id BIGINT COMMENT '分类ID',
    difficulty VARCHAR(20) DEFAULT 'MEDIUM',
    analysis TEXT COMMENT '解析',
    status TINYINT DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_category (category_id),
    INDEX idx_type (type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目';

-- 4. 试卷表
DROP TABLE IF EXISTS exam_paper;
CREATE TABLE exam_paper (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    total_score INT NOT NULL COMMENT '总分',
    duration INT NOT NULL COMMENT '时长(分钟)',
    create_type VARCHAR(20) DEFAULT 'MANUAL' COMMENT 'MANUAL/RANDOM',
    status TINYINT DEFAULT 1 COMMENT '1发布 0下架',
    creator_id BIGINT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷';

-- 5. 试卷-题目关联表
DROP TABLE IF EXISTS paper_question;
CREATE TABLE paper_question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    paper_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    score INT NOT NULL,
    sort INT DEFAULT 0,
    INDEX idx_paper (paper_id),
    UNIQUE KEY uk_paper_question (paper_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷题目关联';

-- 6. 考试记录表（每人每卷最多 3 次，exam_key 唯一索引）
DROP TABLE IF EXISTS exam_record;
CREATE TABLE exam_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    paper_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    exam_key VARCHAR(100) NOT NULL COMMENT 'userId:paperId:attemptNo 唯一键',
    attempt_no INT NOT NULL DEFAULT 1 COMMENT '第几次作答（1-3）',
    start_time DATETIME NOT NULL,
    submit_time DATETIME,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS' COMMENT 'IN_PROGRESS/SUBMITTED/GRADED/OVERDUE',
    objective_score INT DEFAULT 0,
    subjective_score INT DEFAULT 0,
    total_score INT DEFAULT 0,
    wrong_count INT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_exam_key (exam_key),
    INDEX idx_user_paper (user_id, paper_id),
    INDEX idx_paper (paper_id),
    INDEX idx_user (user_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试记录';

-- 7. 作答明细表
DROP TABLE IF EXISTS answer_detail;
CREATE TABLE answer_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    record_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    user_answer TEXT,
    correct_answer TEXT,
    score INT DEFAULT 0,
    got_score INT DEFAULT 0,
    correct TINYINT DEFAULT 0,
    grade_comment TEXT COMMENT 'AI判分说明',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_record (record_id),
    UNIQUE KEY uk_record_question (record_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作答明细';

-- ============================================================
-- 初始化数据
-- ============================================================
INSERT INTO sys_user (username, password, real_name, role, class_name, status) VALUES
('admin', '$2b$10$kbKgj.2/hgXihBkBVMasDumf7szqYRRH0tXmXthuEyM7GGwE1fm22', '系统管理员', 'ADMIN', NULL, 1),
('teacher', '$2b$10$kbKgj.2/hgXihBkBVMasDumf7szqYRRH0tXmXthuEyM7GGwE1fm22', '张老师', 'TEACHER', NULL, 1),
('student', '$2b$10$kbKgj.2/hgXihBkBVMasDumf7szqYRRH0tXmXthuEyM7GGwE1fm22', '李同学', 'STUDENT', '计算机2301', 1);
-- 以上 BCrypt 明文均为 123456

INSERT INTO question_category (name, description, parent_id, sort) VALUES
('Java基础', 'Java 语言与面向对象', 0, 1),
('数据库', 'MySQL 与 SQL', 0, 2),
('计算机网络', '网络协议与架构', 0, 3),
('数据结构与算法', '算法基础', 0, 4),
('系统设计', '架构与设计', 0, 5);

-- 示例题目
INSERT INTO question (type, content, options, answer, score, category_id, difficulty, analysis, status) VALUES
('SINGLE', 'Java 中下列哪个关键字用于定义常量？',
 JSON_ARRAY(JSON_OBJECT('key','A','text','static'), JSON_OBJECT('key','B','text','final'), JSON_OBJECT('key','C','text','const'), JSON_OBJECT('key','D','text','volatile')),
 'B', 5, 1, 'EASY', 'final 修饰的变量不可重新赋值', 1),
('MULTI', '以下哪些是关系型数据库？',
 JSON_ARRAY(JSON_OBJECT('key','A','text','MySQL'), JSON_OBJECT('key','B','text','Redis'), JSON_OBJECT('key','C','text','PostgreSQL'), JSON_OBJECT('key','D','text','MongoDB')),
 'AC', 5, 2, 'MEDIUM', 'Redis 是缓存，MongoDB 是文档数据库', 1),
('JUDGE', 'TCP 是面向连接的可靠传输协议。',
 JSON_ARRAY(JSON_OBJECT('key','A','text','正确'), JSON_OBJECT('key','B','text','错误')),
 'A', 5, 3, 'EASY', 'TCP 通过三次握手建立连接并提供可靠传输', 1),
('SHORT', '简述 Redis 在项目中的作用及使用场景。', NULL,
 '缓存热点数据', 10, 5, 'MEDIUM', '参考答案见判分要点', 1),
('SINGLE', 'MySQL 中用于查询前 10 条记录的语句关键字是？',
 JSON_ARRAY(JSON_OBJECT('key','A','text','TOP'), JSON_OBJECT('key','B','text','LIMIT'), JSON_OBJECT('key','C','text','ROWNUM'), JSON_OBJECT('key','D','text','FETCH')),
 'B', 5, 2, 'EASY', 'LIMIT 用于限制返回行数', 1);

-- 主观题判分要点
UPDATE question SET key_points = JSON_ARRAY(
    JSON_OBJECT('point','缓存', 'score',4),
    JSON_OBJECT('point','会话', 'score',3),
    JSON_OBJECT('point','热点数据', 'score',3)
) WHERE type = 'SHORT';

-- 示例试卷
INSERT INTO exam_paper (name, total_score, duration, create_type, status, creator_id) VALUES
('Java 基础综合测试', 30, 60, 'MANUAL', 1, 2);
INSERT INTO paper_question (paper_id, question_id, score, sort) VALUES
(1, 1, 5, 1), (1, 2, 5, 2), (1, 3, 5, 3), (1, 4, 10, 4), (1, 5, 5, 5);
