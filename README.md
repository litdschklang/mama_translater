# 中德随身翻译 (MamaTranslate)

本项目是一个专门为母亲设计的简易中德语音翻译应用。旨在帮助她在德国和中国之间进行轻松的沟通。

## 项目目标

1.  **极简 UI**：大按钮、大字体，适合老年人使用。
2.  **双向翻译**：支持 中文 -> 德语 和 德语 -> 中文。
3.  **离线支持**：未来将支持离线语音识别、翻译和合成，确保在无网络环境下也能使用。
4.  **隐私保护**：无登录、无广告、无账户系统。

## 当前架构 (Scaffold)

本项目采用现代 Android 开发架构：

*   **语言**：Kotlin
*   **UI 框架**：Jetpack Compose (Material 3)
*   **架构模式**：MVVM (Model-View-ViewModel)
*   **依赖注入**：手动注入 (AppContainer)
*   **持久化**：DataStore Preferences (用于应用设置)
*   **异步处理**：Kotlin Coroutines & StateFlow
*   **导航**：Compose Navigation

## 分层结构

*   `core/`：核心模型和通用错误处理。
*   `domain/`：业务逻辑接口和 UseCases。
*   `data/`：具体实现（目前为占位符实现）和 Repository。
*   `feature/`：按功能划分的 UI 层（Home, Conversation, Settings）。
*   `ui/`：通用的主题、组件和导航配置。

## 当前状态

目前已完成基础架构搭建和 UI 原型：
*   [x] 基础架构搭建
*   [x] 首页 UI (中德方向选择)
*   [x] 对话页 UI (原型)
*   [x] 设置页 UI (原型)
*   [x] 设置持久化 (DataStore)
*   [ ] 实时在线翻译 (待开发)
*   [ ] 离线翻译模型集成 (待开发)
*   [ ] 语音识别与合成集成 (待开发)

## 如何构建

1. 使用 Android Studio 打开项目。
2. 同步 Gradle 文件。
3. 运行 `app` 模块。

注意：目前的翻译和语音功能均返回“未实现”错误，仅用于展示 UI 交互。
