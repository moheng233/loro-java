# Loro Java 示例

本目录包含使用 Java 编写的 Loro CRDT 库示例代码。

## 运行前提

1. 编译 Rust native library:
   ```
   ./gradlew cargoBuildRelease
   ```

2. 将生成的 `.dll` / `.so` / `.dylib` 复制到 `src/main/resources/natives/`

3. 通过 IDE 或命令行运行示例:
   ```
   ./gradlew run -PmainClass=site.monetx.loro.examples.BasicExample
   ```

## 示例列表

| 文件 | 说明 | 涉及 API |
|------|------|----------|
| `BasicExample.java` | 基础 CRUD：Map、List、Text、MovableList、Counter、容器嵌套、快照导出/恢复 | `LoroDocument`, `LoroMap`, `LoroList`, `LoroText`, `LoroMovableList`, `LoroCounter` |
| `TextExample.java` | 文本协作：插入/删除、富文本 (mark/unmark)、Delta 格式、并发文本合并 | `LoroText`, `configTextStyle`, `toDelta`, `applyDelta`, `update` |
| `SyncExample.java` | 文档同步：快照同步、增量同步、实时同步、批量导入、ImportStatus | `exportSnapshot`, `exportUpdates`, `importUpdate`, `importBatch`, `subscribeLocalUpdates` |
| `VersionControlExample.java` | 版本控制：时间旅行、checkout、detached 模式、版本向量与 Frontiers 互转、统计 | `checkout`, `checkoutToLatest`, `stateVersion`, `stateFrontiers`, `oplogVersion` |
| `CounterExample.java` | 分布式计数器：increment、decrement、并发累加 | `LoroCounter` |
| `TreeExample.java` | 树形结构：创建/移动/删除节点、元数据、Fractional Index、递归遍历 | `LoroTree`, `LoroTreeNode`, `createNode`, `move`, `delete` |
| `EventExample.java` | 事件订阅：subscribeRoot、subscribeLocalUpdates、带 origin 的 commit、checkpoint 模拟撤销、revertTo | `subscribeRoot`, `subscribeLocalUpdates`, `revertTo` |

## 项目架构

```
src/main/java/site/monetx/loro/
    ├── LoroDocument.java      # Java 封装（委托给 loro.LoroDoc）
    ├── LoroNativeLoader.java  # Native library 加载器
    ├── RootContainerId.java   # ContainerIdLike 适配器
    └── examples/              # 本目录 — 示例代码
```

## 参考文档

- [Loro 官方文档](https://loro.dev)
- [Loro LLM 参考](https://loro.dev/llms-full.txt)
