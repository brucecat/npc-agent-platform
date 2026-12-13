# 网易伏羲游戏智能 NPC Agent 平台（Demo 还原）

> 基于网易伏羲游戏智能 NPC Agent 平台的项目经历还原，**去掉公司中台技术栈**（伏羲 AOP、妙启、玉声、gRPC、Neo4j、Flink、vLLM、Kubernetes），核心用 **Java 21 + Spring Boot 3 + Spring AI + Maven 多模块** 重建，实现完整的前后端 Demo。

## 项目定位

面向 MMO、开放世界及动作竞技场景的智能 NPC Agent 平台，支持人设对话、关系演化、动态剧情、任务协作和 AI 队友，使 NPC 能够理解玩家意图，并在游戏规则允许范围内完成对话与行动。

## 核心能力（还原 10 项技术攻坚）

| # | 能力 | 实现 | 说明 |
|---|---|---|---|
| 1 | 世界状态压缩 | `npc-world/WorldStateCompressor` | ECS → SemanticWorldState，视野内实体 + 事件增量更新 |
| 2 | 人设与世界观约束 | `npc-persona` | Persona Schema + GraphRAG 世界观检索 |
| 3 | 关系驱动决策 | `npc-relation/RelationshipDecider` | 效用函数计算接受区间 |
| 4 | 可执行动作规划 | `npc-action/ActionExecutor` | Action Schema 前置条件校验 |
| 5 | AI 队友双层决策 | `npc-action/BehaviorTree` | LLM 高层目标 + 行为树底层执行 |
| 6 | NPC 长期记忆 | `npc-memory/MemoryManager` | 事实/事件/偏好/承诺 + 时间衰减 + 双重隔离 |
| 7 | 动态剧情边界 | `npc-quest/QuestBoundaryController` | QuestGraph 节点分级 |
| 8 | 流式语音低延迟 | `NpcController` SSE | 流式输出模拟 |
| 9 | 模型路由与成本治理 | `LlmClient` 可插拔 | Mock / DashScope 切换 |
| 10 | 安全与评测 | `npc-safety/SafetyAgent` | 越权/注入/敏感检测 |

## Agent 架构（8 个 Agent 闭环）

```
感知 → 意图 → 人设对话 → 关系决策 → 剧情规划 → 行动 → 记忆 → 安全
```

大模型负责意图理解、人设表达和高层规划；数值规则、任务状态机、行为树负责可执行决策，避免大模型直接控制战斗和资产操作。

## 模块结构

```
npc-agent-platform/
├── npc-common      # 领域模型（Entity/SemanticWorldState/Persona/Memory/ActionSchema...）
├── npc-world       # ECS 世界状态、语义压缩
├── npc-persona     # 人设 Schema、世界观 GraphRAG
├── npc-relation    # 关系状态、效用函数
├── npc-memory      # 长期记忆、时间衰减、双重隔离
├── npc-action      # Action Schema、行为树
├── npc-quest       # QuestGraph 剧情边界
├── npc-agent       # Agent 编排、LLM Client 可插拔
├── npc-safety      # 安全检测、越权/注入识别
├── npc-bootstrap   # Spring Boot 启动 + REST/SSE 控制器
└── npc-ui          # Vue3 + Element Plus 调试台
```

## 快速启动

### 后端（端口 8082）

```bash
mvn -pl npc-bootstrap -am package -DskipTests
java -jar npc-bootstrap/target/npc-bootstrap-1.0.0.jar
```

> 默认使用 Mock LLM（规则+模板），配置 `DASHSCOPE_API_KEY` 后可切换真实通义千问模型（参考 LightBot 的 Spring AI DashScope 接入）。

### 前端（端口 5174）

```bash
cd npc-ui
npm install
npm run dev
```

### 运行测试

```bash
mvn test
```

## REST API

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/npc/{npcId}/chat` | 对话（SSE 流式） |
| GET | `/api/v1/npc/{npcId}/persona` | 人设 |
| GET | `/api/v1/npc/{npcId}/relation/{playerId}` | 关系状态 |
| GET | `/api/v1/npc/{npcId}/memory/{playerId}` | 长期记忆 |
| GET | `/api/v1/npc/actions` | 可执行动作 |
| POST | `/api/v1/world/event` | 注入世界事件 |

## 演示 NPC

| NPC | 人设 | 特点 |
|---|---|---|
| 守卫队长·铁木 | 沉默寡言、重情重义 | 低初始关系，拒绝玩家请求 |
| 行商·贾三 | 圆滑热情、精于算计 | 高初始关系，友好回应 |

## 技术栈

- Java 21、Spring Boot 3.3.6、Maven 多模块
- Spring AI 1.1.8 + DashScope（可插拔 LLM）
- Lombok、JUnit 5、SpringDoc OpenAPI
- 可选中间件：PostgreSQL、Redis、Milvus、MinIO
- 前端：Vue3、Element Plus、Vite、Axios

## License

Apache-2.0
