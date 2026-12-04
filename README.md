# 在线考试系统（智能刷题 · 在线考试 · AI 自动判卷）

《计算机系统综合开发实训》课程项目。采用前后端分离架构，实现从需求分析、方案设计、编码实现、测试验收到部署交付的完整工程流程。

## 技术栈

| 层次 | 技术 |
|------|------|
| 后端 | Java 17 + Spring Boot 3.2.5 + MyBatis-Plus 3.5.5 |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis 7 |
| 文件存储 | MinIO |
| 接口文档 | Knife4j (OpenAPI 3) |
| 前端 | Vue 3 + Element Plus + Vite 5 |
| 安全 | JWT + BCrypt + 角色鉴权拦截器 |
| 部署 | Docker Compose |

## 功能模块

| 模块 | 功能 | 关键指标 |
|------|------|----------|
| 题目管理 | 分类维护、增删改查、Excel 批量导入 | 导入 1000 条 ≤ 30 秒 |
| 试卷管理 | 手工组卷、按比例随机组卷 | 抽题不重复、总分自动校验 |
| 考试与作答 | 开始考试、限时作答、答案暂存、交卷 | 同一考生不可重复开考 |
| 自动判卷 | 客观题自动判分、主观题规则引擎判分 | 边界分数判定正确 |
| 记录统计 | 按考试聚合、分数段分布、分页查询 | 1000 条查询 ≤ 1 秒 |
| 用户与权限 | 登录注册、角色区分、接口鉴权 | 越权访问返回 403 |

## 项目结构

```
online-exam-system/
├── backend/                      # Spring Boot 后端
│   ├── src/main/java/com/exam/
│   │   ├── common/              # 统一响应、异常、分页
│   │   ├── config/              # 配置类（MyBatis-Plus/Redis/MinIO/Knife4j/定时任务）
│   │   ├── security/            # JWT 认证、角色鉴权
│   │   ├── entity/              # 实体类
│   │   ├── dto/ vo/             # 数据传输对象
│   │   ├── mapper/              # 数据访问层
│   │   ├── service/             # 业务逻辑层（impl 为实现）
│   │   ├── controller/          # 接口层
│   │   └── util/                # AI 判卷引擎、文件存储
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/init.sql          # 建表 + 初始数据
│   └── src/test/java/           # 单元测试 + 性能测试
├── frontend/                     # Vue 3 前端
│   └── src/views/               # 10 个功能页面
├── deploy/
│   ├── docker-compose.yml       # 一键编排 MySQL/Redis/MinIO/后端/前端
│   ├── start.sh                 # 一键启动脚本
│   ├── generate_test_data.py    # 生成 1000 条测试题目
│   └── questions_1000.xlsx      # 测试数据
├── docs/                         # 过程记录册、实训报告
└── README.md
```

## 快速开始

### 方式一：Docker Compose（推荐）

```bash
cd deploy
docker-compose up -d
```

访问：

- 前端页面：http://localhost
- 后端 API：http://localhost:8080
- API 文档（Knife4j）：http://localhost:8080/doc.html
- MinIO 控制台：http://localhost:9001 （minioadmin/minioadmin）

### 方式二：本地开发

1. 启动 MySQL 8、Redis 7、MinIO（可用 `docker-compose up -d mysql redis minio`）
2. 导入数据库：`mysql -uroot -p < backend/src/main/resources/db/init.sql`
3. 启动后端：
   ```bash
   cd backend
   mvn spring-boot:run
   ```
4. 启动前端：
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

### 演示账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | 123456 | 管理员 |
| teacher | 123456 | 教师 |
| student | 123456 | 学生 |

## 测试

```bash
cd backend
mvn test
```

已覆盖：AI 判卷边界分数（12 项）、批量导入与查询性能、确定性验证，共 15 个测试用例全部通过。

## 性能指标验证方法

1. **1000 条导入 ≤30 秒**：在题目管理页导入 `deploy/questions_1000.xlsx`，后端日志打印耗时
2. **1000 条查询 ≤1 秒**：考试记录表建立 paper_id/user_id/status 索引，分页查询
3. **防重复开考**：Redis SETNX 分布式锁 + 数据库 `uk_exam_key` 唯一索引双重保障
4. **越权 403**：`@RequireRole` 注解 + PermissionInterceptor 拦截器

## 设计说明

- **分层架构**：controller 只处理请求响应，service 承载全部业务逻辑，mapper 只做数据访问
- **AI 判卷引擎**：基于关键词覆盖度（70%）+ 字符包含度（30%）的规则引擎，离线可运行、结果可复现、边界可控，得分严格 clamp 到 [0, maxScore]
- **防重复开考**：Redis + 数据库唯一索引双重保障，超时由定时任务自动处理
- **答案暂存**：作答过程写 Redis，交卷时合并入库，降低数据库压力
- **密钥管理**：JWT secret 和数据库密码仅存于配置文件，不写入代码逻辑
