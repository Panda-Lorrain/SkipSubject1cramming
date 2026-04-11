# Skip Subject 1 Cramming — 项目架构文档 (trae.md)

> **项目名称**: 不刷科目一 / Skip Subject 1 Cramming\
> **技术栈**: Kotlin + Jetpack Compose + Android (minSdk 31, targetSdk 34)\
> **设计理念**: 基于"不背单词"App 的间隔重复学习理念，打造科目一科学复习工具\
> **包名**: `com.example.skipsubject1cramming`

***

## 一、项目概览

### 1.1 核心定位

一款**驾考科目一智能学习 App**，通过科学记忆算法（简化 SM-2 间隔重复）帮助用户高效掌握 2545 道题库。

### 1.2 四大核心功能模块

| 模块               | 路由         | 说明                                   |
| ---------------- | ---------- | ------------------------------------ |
| **Learn（学习模式）**  | `learn`    | 新题学习，基于 LearnQueue 小窗口渐进算法，连续答对3次即掌握 |
| **Review（复习模式）** | `review`   | 间隔重复复习，按 nextReviewAt 排序，优先复习最紧急的题目  |
| **Browse（浏览模式）** | BROWSE tab | 沉浸式滑动浏览全部题目，纯浏览不做答题                  |
| **Exam（模拟考试）**   | `exam`     | 100道随机题，45分钟倒计时，90分及格                |

### 1.3 当前 UI 导航结构

```
MainActivity → AppNavigation (NavHost)
├── home          → MainScreen (底部导航)
│   ├── Tab 0: HomePage    (首页：学习/复习/考试三大入口卡片)
│   └── Tab 1: FavoritesPage (收藏列表)
├── learn         → LearnScreen (学习模式，含 LEARN/REVIEW/BROWSE 子Tab切换)
├── review        → LearnScreen (复习模式，初始Tab=REVIEW)
└── exam          → ExamScreen / ExamResultContent (考试+成绩单)
```

***

## 二、技术架构

### 2.1 整体架构图

```
┌─────────────────────────────────────────────┐
│                  UI Layer                    │
│  ┌─────────┐ ┌──────────┐ ┌──────────────┐ │
│  │ Screens │ │ ViewModels│   │ Theme       │ │
│  └────┬────┘ └─────┬────┘ └──────────────┘ │
│       │            │                        │
├───────┼────────────┼────────────────────────┤
│       ▼            ▼                   Data Layer        │
│  ┌──────────────────────────────────────┐ │
│  │         QuestionRepository           │ │
│  │  (数据聚合层: 题目+进度+统计)          │ │
│  └──────┬─────────────┬────────────────┘ │
│         │             │                   │
│  ┌──────▼──┐  ┌──────▼──────────┐        │
│  │Question  │  │  ProgressStore  │        │
│  │ Loader   │  │ (DataStore)     │        │
│  └─────┬────┘  └─────────────────┘        │
│        │                                  │
│  ┌─────▼──────────┐                       │
│  │ questions.json  │  (assets 静态题库)     │
│  └────────────────┘                       │
└─────────────────────────────────────────────┘
```

### 2.2 分层说明

#### Layer 1 — UI 层 (`ui/`)

| 目录           | 文件                                                                                                           | 职责                                                                                                                                               |
| ------------ | ------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| `screen/`    | [HomeScreen.kt](app/src/main/java/com/example/skipsubject1cramming/ui/screen/HomeScreen.kt)                  | 首页(HomePage)、收藏页(FavoritesPage)、全局导航(AppNavigation/MainScreen)、HomeCard组件                                                                        |
| `screen/`    | [LearnScreen.kt](app/src/main/java/com/example/skipsubject1cramming/ui/screen/LearnScreen.kt)                | 学习主页面，包含 LearnQueueContent(队列模式)、LegacyContent(Review/Browse模式)、QuestionContent(复用组件)、SessionCompleteDialog、StreakProgressBar、SwipeUpExplanation |
| `screen/`    | [ExamScreen.kt](app/src/main/java/com/example/skipsubject1cramming/ui/screen/ExamScreen.kt)                  | 考试页面：题目展示、选项选择(无反馈)、题号点指示器(QuestionDots)、退出/交卷确认弹窗                                                                                               |
| `screen/`    | [ExamResultScreen.kt](app/src/main/java/com/example/skipsubject1cramming/ui/screen/ExamResultScreen.kt)      | 成绩单：分数圆环、统计行、错题回顾列表                                                                                                                              |
| `screen/`    | [FavoritesScreen.kt](app/src/main/java/com/example/skipsubject1cramming/ui/screen/FavoritesScreen.kt)        | 收藏详情页(HorizontalPager)，含 FavoritesViewModel                                                                                                      |
| `screen/`    | [PracticeScreen.kt](app/src/main/java/com/example/skipsubject1cramming/ui/screen/PracticeScreen.kt)          | 旧版练习页(保留但已不在主导航中)                                                                                                                                |
| `viewmodel/` | [LearnViewModel.kt](app/src/main/java/com/example/skipsubject1cramming/ui/viewmodel/LearnViewModel.kt)       | 学习/复习/浏览共用 ViewModel，管理 LearnState、LearnQueue 交互、session 快照持久化                                                                                   |
| `viewmodel/` | [ExamViewModel.kt](app/src/main/java/com/example/skipsubject1cramming/ui/viewmodel/ExamViewModel.kt)         | 考试 ViewModel，管理 ExamState、计时器、评分逻辑                                                                                                               |
| `viewmodel/` | [PracticeViewModel.kt](app/src/main/java/com/example/skipsubject1cramming/ui/viewmodel/PracticeViewModel.kt) | 旧版练习 ViewModel                                                                                                                                   |
| `theme/`     | [Color.kt](app/src/main/java/com/example/skipsubject1cramming/ui/theme/Color.kt)                             | 品牌色(Primary蓝/Accent橙)、深浅主题色、功能色(正确绿/错误红)                                                                                                         |
| `theme/`     | [Theme.kt](app/src/main/java/com/example/skipsubject1cramming/ui/theme/Theme.kt)                             | Material3 Dark/Light ColorScheme 定义                                                                                                              |
| `theme/`     | [Type.kt](app/src/main/java/com/example/skipsubject1cramming/ui/theme/Type.kt)                               | Typography 配置                                                                                                                                    |

#### Layer 2 — 数据层 (`data/`)

| 文件                                                                                                      | 职责                                                                                                                                          |
| ------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- |
| [QuestionLoader.kt](app/src/main/java/com/example/skipsubject1cramming/data/QuestionLoader.kt)          | 单例对象，从 assets/questions.json 加载题库(带缓存)，支持随机抽取和按章节筛选                                                                                         |
| [QuestionRepository.kt](app/src/main/java/com/example/skipsubject1cramming/data/QuestionRepository.kt)  | 仓库层，聚合 QuestionLoader + ProgressStore，提供所有业务数据接口                                                                                            |
| [ProgressStore.kt](app/src/main/java/com/example/skipsubject1cramming/data/local/ProgressStore.kt)      | DataStore<Preferences> 封装，存储：question\_progress\_json、daily\_records\_json、exam\_results\_json、learn/review session snapshot；使用 Mutex 防并发写入 |
| [ReviewScheduler.kt](app/src/main/java/com/example/skipsubject1cramming/data/spaced/ReviewScheduler.kt) | 简化 SM-2 间隔重复算法：答错→mastery归0+5分钟后复习；答对→mastery+1+按等级间隔(5min/30min/1day/7day)                                                                 |
| [LearnQueue.kt](app/src/main/java/com/example/skipsubject1cramming/data/learn/LearnQueue.kt)            | 学习队列——小窗口渐进模式：窗口大小5题，连续答对3次(STREAK\_TO\_MASTER)即掌握，答错放回队尾，答对未掌握则间隔3题(REPEAT\_INTERVAL)后复现                                                   |

#### Layer 3 — 数据模型 (`data/model/`)

| 模型                                                                                                               | 说明                   | 关键字段                                                                                                                                           |
| ---------------------------------------------------------------------------------------------------------------- | -------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| [Question.kt](app/src/main/java/com/example/skipsubject1cramming/data/model/Question.kt)                         | 题目实体 (@Serializable) | id, question, itemsTitleArray, itemsDescArray, answer, answerSkill, answerSkillExplain, type(1单选/2多选/3判断), chapterId, difficulty(1-5), url(图片) |
| [QuestionProgress.kt](app/src/main/java/com/example/skipsubject1cramming/data/model/QuestionProgress.kt)         | 学习进度 (@Serializable) | mastery(0-3), lastReviewAt, nextReviewAt, correctCount, wrongCount, isFavorite, currentStreak                                                  |
| [DailyRecord.kt](app/src/main/java/com/example/skipsubject1cramming/data/model/DailyRecord.kt)                   | 每日记录 (@Serializable) | date, newLearned, reviewed, correctCount, totalAnswered, streakDays                                                                            |
| [ExamResult.kt](app/src/main/java/com/example/skipsubject1cramming/data/model/ExamResult.kt)                     | 考试结果 (@Serializable) | date, score, totalQuestions, timeUsed, passed                                                                                                  |
| [QuestionWithProgress.kt](app/src/main/java/com/example/skipsubject1cramming/data/model/QuestionWithProgress.kt) | 组合展示模型               | question + progress                                                                                                                            |

#### Layer 4 — 应用入口

| 文件                                                                                    | 职责                                                       |
| ------------------------------------------------------------------------------------- | -------------------------------------------------------- |
| [App.kt](app/src/main/java/com/example/skipsubject1cramming/App.kt)                   | Application 子类，懒加载初始化 ProgressStore 和 QuestionRepository |
| [MainActivity.kt](app/src/main/java/com/example/skipsubject1cramming/MainActivity.kt) | 单 Activity 架构，setContent 设置 Compose 主题 + AppNavigation   |

***

## 三、核心算法

### 3.1 LearnQueue 小窗口渐进算法

```
初始状态:
  pool = [所有新题ID]
  queue = [] (窗口，最多5题)
  waiting = {} (等待复现: questionId → consumed阈值)
  streakMap = {} (每题连续答对次数)

工作流程:
  1. fillQueue() → 从pool取题填满queue到5题
  2. 用户答题:
     - 答对 → streak++, 若 streak>=3 → mastered; 否则放入waiting[consumed+3]
     - 答错 → streak归0, 放回queue末尾
  3. consumeCurrent() → 消费当前题, consumed++
     - 检查waiting中有无到期题目(consumed >= threshold) → 放回queue
  4. 掌握后 fillQueue() 从pool补新题
  5. 全部掌握 → isEmpty=true → 弹出完成弹窗
```

**关键常量**: `STREAK_TO_MASTER=3`, `REPEAT_INTERVAL=3`, `WINDOW_SIZE=5`

### 3.2 ReviewScheduler 间隔重复算法 //TODO 时间跨度太长了

```
答对路径:
  mastery 0→1: 5分钟后复习
  mastery 1→2: 30分钟后复习  
  mastery 2→3: 1天后复习
  mastery 3→3: 7天后复习(已熟练)

答错路径:
  任意mastery → 0 (回退到未学)
  5分钟后再次复习
```

### 3.3 Session 快照机制

Learn/Review 模式支持**断点续学**：

- 用户每次操作后自动保存 `LearnSessionSnapshot`(questionIds, currentIndex, answeredMap, remembered/notRemembered)
- 下次进入时先尝试恢复快照
- 通过 DataStore 的 `learn_session_json` / `review_session_key` 存储

***

## 四、状态管理

### 4.1 LearnState (LearnViewModel)

```kotlin
data class LearnState(
    val currentTab: LearnTab,              // LEARN / REVIEW / BROWSE
    val questions: List<QuestionWithProgress>,
    val currentIndex: Int,
    val answeredMap: Map<Int, AnswerRecord>, // 题号→答题记录
    val remembered: Int,                    // 本轮记住了数
    val notRemembered: Int,                 // 本轮没记住数
    val isLoading: Boolean,
    val isSessionComplete: Boolean,
    val favoriteIds: Set<String>,
    // Learn队列模式专用字段:
    val appearanceCount: Int,               // 当前题第几次出现
    val streakForCurrent: Int,              // 当前题连续答对次数
    val masteredInSession: Int,             // 本轮已掌握数
    val totalInSession: Int,                // 本轮总题数
    val currentStreakMap: Map<String, Int>, // 所有题streak快照
    val isLearnMode: Boolean,               // 是否为队列驱动模式
)
```

### 4.2 ExamState (ExamViewModel)

```kotlin
data class ExamState(
    val questions: List<Question>,
    val currentIndex: Int,
    val answers: Map<String, String>,       // questionId → 选中的答案标题
    val timeRemaining: Int,                 // 剩余秒数(初始2700)
    val isFinished: Boolean,
    val score: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val wrongQuestions: List<Question>,
    val timeUsed: Int,
)
```

***

## 五、依赖清单

| 库                           | 版本         | 用途                      |
| --------------------------- | ---------- | ----------------------- |
| AGP                         | 8.3.0      | Android Gradle Plugin   |
| Kotlin                      | 1.9.0      | 语言核心 + serialization 插件 |
| Compose BOM                 | 2023.08.00 | Material3, UI, Graphics |
| Navigation Compose          | 2.7.5      | 页面路由                    |
| kotlinx-serialization-json  | 1.6.0      | JSON 序列化(DataStore存储)   |
| lifecycle-viewmodel-compose | 2.6.1      | Compose + ViewModel 集成  |
| datastore-preferences       | 1.0.0      | 本地持久化                   |
| coil-compose                | 2.5.0      | 异步图片加载(题目配图)            |
| material-icons-extended     | -          | 图标库                     |

***

## 六、主题与配色

### 6.1 品牌色系

| 色值        | 名称             | 用途          |
| --------- | -------------- | ----------- |
| `#1A73E8` | Primary (品牌蓝)  | 主按钮、链接、选中态  |
| `#FF6D00` | Accent (强调橙)   | 复习入口、交卷按钮   |
| `#0F172A` | DarkBackground | 学习/考试页背景    |
| `#1E293B` | DarkSurface    | 卡片背景、选项默认底色 |
| `#22C55E` | CorrectGreen   | 正确答案、通过状态   |
| `#EF4444` | WrongRed       | 错误答案、未通过状态  |
| `#FBBF24` | StarYellow     | 难度星级、已掌握标记  |
| `#60A5FA` | 浅蓝色            | 解析文字、次要信息   |

### 6.2 双主题支持

- **DarkColorScheme**: 学习/考试/收藏详情页使用（暗色沉浸）
- **LightColorScheme**: 首页/收藏列表页使用（浅色清爽）

***

## 七、数据流图

```
用户操作 → Screen Composable → ViewModel 方法
                                   ↓
                          Repository 业务方法
                           ↓              ↓
                     ProgressStore    ReviewScheduler
                         ↓                   ↓
                   DataStore <Preferences>  计算新进度
                         ↓
              JSON String (kotlinx.serialization)
```

**典型数据流示例（学习一道新题）**:

```
用户点击选项 A → LearnViewModel.selectOption(0)
  → 判断对错 → 更新 answeredMap → saveSnapshot()
  → repository.recordAnswer(questionId, correct)
    → ReviewScheduler.scheduleReview(progress, remembered) → 新的 QuestionProgress
    → progressStore.updateProgress() → Mutex锁 → DataStore edit → JSON序列化写入
  → repository.recordNewLearned() → progressStore.updateTodayRecord()
  → LearnQueue.handleAnswer() → 更新 streakMap / masteredSet / waiting
  → _state 更新 → Compose 重组 UI
```

***

## 八、项目进度

### Phase 1: 持久化 + 学习模式 ✅ 已完成

- [x] DataStore 依赖集成
- [x] App.kt Application 子类 + AndroidManifest 注册
- [x] 数据模型: QuestionProgress, DailyRecord, ExamResult, QuestionWithProgress
- [x] ProgressStore (DataStore 封装 + Mutex 并发安全)
- [x] QuestionRepository (仓库层)
- [x] LearnViewModel + LearnScreen (含 Learn/Review/Browse 三子Tab)
- [x] ReviewScheduler (SM-2 间隔重复算法)
- [x] HomeScreen 极简首页重构 (学习/复习/考试三卡片入口)
- [x] 进度持久化验证通过

### Phase 2: 模拟考试模式 ✅ 已完成

- [x] ExamResult 模型 (Phase 1 已创建)
- [x] ProgressStore 考试结果存储
- [x] ExamViewModel (100道随机题 + 45分钟倒计时协程 + 评分)
- [x] ExamScreen (题目+选项无反馈 + 题号点指示器 + 计时器)
- [x] ExamResultScreen (分数圆环 + 统计 + 错题回顾)
- [x] 退出确认弹窗 + 交卷确认弹窗
- [x] HomeScreen "考"按钮路由跳转
- [x] BUILD SUCCESSFUL 验证通过

### Phase 3: 极简首页 + 统计 + 收藏 + 个人中心 🔄 进行中

- [x] HomeScreen 重构为极简首页 (三卡片布局 + 底部2Tab导航: 学习/收藏)
- [x] FavoritesPage (HomeScreen 内嵌收藏列表页)
- [x] FavoritesScreen (收藏详情页 + HorizontalPager + FavoritesViewModel)
- [ ] StatsScreen (统计仪表盘: 打卡日历/正确率曲线/掌握度分布/考试历史)
- [ ] ProfileScreen (个人中心)
- [ ] 完整用户流程验证

### Code Review 状态 (2026-03-31)

| 严重级别     | 数量 | 是否阻塞                                            |
| -------- | -- | ----------------------------------------------- |
| CRITICAL | 0  | -                                               |
| HIGH     | 2  | ⚠️ handleAnswer() 返回值误导; updateQueueState() 死代码 |
| MEDIUM   | 2  | 注释丢失; isLearnMode 死分支                           |
| LOW      | 1  | 掌握时不必要的 rebuildDisplayQueue()                   |

***

## 九、文件结构总览

```
app/src/main/java/com/example/skipsubject1cramming/
├── App.kt                              # Application 子类，DI 入口
├── MainActivity.kt                     # 单 Activity，Compose 入口
│
├── data/
│   ├── model/
│   │   ├── Question.kt                 # 题目实体 (@Serializable)
│   │   ├── QuestionProgress.kt         # 学习进度 (@Serializable)
│   │   ├── DailyRecord.kt              # 每日记录 (@Serializable)
│   │   ├── ExamResult.kt               # 考试结果 (@Serializable)
│   │   └── QuestionWithProgress.kt     # 组合展示模型
│   ├── local/
│   │   └── ProgressStore.kt            # DataStore<Preferences> 封装
│   ├── spaced/
│   │   └── ReviewScheduler.kt          # SM-2 间隔重复算法
│   ├── learn/
│   │   └── LearnQueue.kt               # 小窗口渐进学习队列
│   ├── QuestionLoader.kt               # 题库加载器 (assets JSON)
│   └── QuestionRepository.kt           # 数据仓库层
│
├── ui/
│   ├── screen/
│   │   ├── HomeScreen.kt               # 首页 + 收藏列表 + 全局导航
│   │   ├── LearnScreen.kt              # 学习主页 (LearnQueue/Legacy/Dialog等)
│   │   ├── ExamScreen.kt               # 模拟考试页
│   │   ├── ExamResultScreen.kt         # 成绩单页
│   │   ├── FavoritesScreen.kt          # 收藏详情页 (+FavoritesViewModel)
│   │   └── PracticeScreen.kt           # 旧版练习页 (待清理)
│   ├── viewmodel/
│   │   ├── LearnViewModel.kt           # 学习/复习/浏览 ViewModel
│   │   ├── ExamViewModel.kt            # 考试 ViewModel
│   │   └── PracticeViewModel.kt        # 旧版练习 ViewModel (待清理)
│   └── theme/
│       ├── Color.kt                    # 完整色板定义
│       ├── Theme.kt                    # M3 Dark/Light ColorScheme
│       └── Type.kt                     # Typography
│
└── assets/
    └── questions.json                  # 2545 道科目一题库
```

***

## 十、开发规范与约定

### 10.1 代码风格

- **语言**: Kotlin 1.9.0, JVM Target 1.8
- **UI框架**: Jetpack Compose + Material3
- **架构模式**: MVVM (AndroidViewModel + StateFlow + Compose collectAsState)
- **序列化**: kotlinx.serialization (@Serializable, 非 Gson/Moshi)
- **异步**: 协程 (viewModelScope.launch, Flow)

### 10.2 关键约定

- 所有数据模型使用 `@Serializable` 注解
- ViewModel 通过 `(app as App).repository` 获取仓库实例
- ProgressStore 使用 `Mutex` 保证并发写安全
- 颜色值直接硬编码在 Composable 中 (如 `Color(0xFF0F172A)`)，未统一引用 theme Color.kt 中的常量
- Screen 中的 private 函数以 `@Composable private fun` 组织内部组件

### 10.3 构建命令

```bash
./gradlew assembleDebug      # Debug 包
./gradlew assembleRelease    # Release 包
```

***

## 十一、已知问题与技术债务

1. **handleAnswer() 返回值误导**: 返回 Boolean 但始终返回 false，应改为 Unit ([CODE\_REVIEW.md #1](CODE_REVIEW.md))
2. **死代码 updateQueueState()**: LearnViewModel 中存在不可达的死代码 ([CODE\_REVIEW.md #2](CODE_REVIEW.md))
3. **PracticeScreen/PracticeViewModel**: 旧版练习功能已不在主导航中，标记为"保留→最终删除"
4. **颜色硬编码**: 大量 `Color(0xFF...)` 直接写在 Composable 中，应迁移至 theme Color.kt 常量引用
5. **StatsScreen / ProfileScreen 尚未实现**: Phase 3 剩余功能
6. **FavoritesScreen 与 FavoritesPage 功能重叠**: HomeScreen 内嵌了轻量版收藏列表(FavoritesPage)，另有独立收藏详情页(FavoritesScreen)

