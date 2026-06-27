# SkipSubject1cramming (不刷科目一)

> 驾考科目一智能学习应用 - 间隔重复算法 + 错题强化 + 模拟考试

## 📋 项目概述

SkipSubject1cramming 是一个**驾考科目一学习应用**，采用科学的记忆算法帮助用户高效备考：
- 📚 **智能刷题** - 间隔重复算法，优先复习薄弱题目
- ❌ **错题强化** - 自动收集错题，针对性练习
- 🎯 **模拟考试** - 真实考试环境模拟
- 📊 **进度追踪** - 学习统计与掌握度分析

## ✨ 核心功能

### 智能学习
- SM-2 间隔重复算法
- 根据答题正确率动态调整复习间隔
- 优先推送即将遗忘的题目

### 错题管理
- 自动收集错题
- 错题分类与标签
- 错题重做与掌握度标记

### 模拟考试
- 100 题随机抽取
- 45 分钟倒计时
- 90 分及格线
- 成绩统计与分析

### 题库管理
- JSON 格式题库
- 支持多题型（判断题、单选题）
- 题目搜索与收藏

## 🏗️ 技术栈

| 技术 | 说明 |
|------|------|
| **Kotlin** | 主要开发语言 |
| **Jetpack Compose** | 声明式 UI |
| **Room** | 本地数据库 |
| **Hilt** | 依赖注入 |
| **Coroutines** | 异步编程 |
| **Material 3** | 设计系统 |

## 📁 项目结构

```
SkipSubject1cramming/
├── app/src/main/
│   ├── java/com/example/skipsubject1cramming/
│   │   ├── App.kt              # Application
│   │   ├── MainActivity.kt     # 主 Activity
│   │   ├── data/               # 数据层
│   │   │   ├── model/         # 数据模型
│   │   │   ├── local/         # 本地存储
│   │   │   └── repository/    # 仓库
│   │   ├── domain/             # 领域层
│   │   │   ├── usecase/       # 用例
│   │   │   └── algorithm/     # 间隔重复算法
│   │   └── ui/                 # 表现层
│   │       ├── screens/       # 页面
│   │       ├── components/    # 组件
│   │       └── viewmodel/     # 视图模型
│   └── assets/
│       └── questions.json     # 题库
└── build.gradle.kts
```

## 🚀 快速开始

### 环境要求

- **Android Studio** Hedgehog+
- **JDK** 17+
- **Android SDK** 34+

### 安装与运行

1. 克隆项目
   ```bash
   git clone https://github.com/Panda-Lorrain/SkipSubject1cramming.git
   ```

2. 使用 Android Studio 打开项目

3. 同步 Gradle 依赖

4. 运行到模拟器或真机

## 🎯 核心算法

### SM-2 间隔重复

```
下次复习间隔 = 上次间隔 × 难度因子
难度因子 = max(1.3, 难度因子 + (0.1 - (5-评分) × (0.08 + (5-评分) × 0.02)))
```

- 评分 5：完全掌握 → 间隔大幅增加
- 评分 3：勉强记住 → 间隔小幅增加
- 评分 1：完全忘记 → 重新学习

## 📊 功能规划

- [x] 基础刷题功能
- [x] 错题收集与重做
- [x] 模拟考试
- [ ] 学习统计图表
- [ ] 题库在线更新
- [ ] 多科目支持（科目四）

## 📄 License

本项目仅供学习研究使用。

---

<div align="center">
  <sub>🚗 驾考科目一智能学习</sub>
</div>
