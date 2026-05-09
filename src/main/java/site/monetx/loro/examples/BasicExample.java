package site.monetx.loro.examples;

import static site.monetx.loro.examples.LoroValues.of;
import static site.monetx.loro.examples.LoroValues.toJava;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;

/**
 * 基础示例：创建文档、Map/List/Text 容器的基本 CRUD 操作。
 *
 * <p>运行前确保已编译 native library（{@code ./gradlew cargoBuildRelease}）。
 *
 * <p>注意：UniFFI 生成的 API 使用 {@code LoroValueLike} trait 传递值，
 * 请用 {@link LoroValues#of(String)} 等工具方法包装 Java 原生类型。
 */
public final class BasicExample {

    private BasicExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        // ═══════════════════════════════════════════════════════════
        // 1. 创建文档 & 设置 PeerID
        // ═══════════════════════════════════════════════════════════
        LoroDocument doc = new LoroDocument();
        doc.setPeerId(1);

        // ═══════════════════════════════════════════════════════════
        // 2. Map 容器 — 键值对 (LWW 语义)
        //    方法名是 insert（不是 set），值需要 LoroValueLike 包装
        // ═══════════════════════════════════════════════════════════
        LoroMap meta = doc.getMap("meta");
        meta.insert("title", of("My Document"));
        meta.insert("version", of(1));
        // get 返回 ValueOrContainer，可直接打印
        System.out.println("meta.title = " + meta.get("title"));

        // ═══════════════════════════════════════════════════════════
        // 3. List 容器 — 有序列表
        // ═══════════════════════════════════════════════════════════
        LoroList items = doc.getList("items");
        items.insert(0, of("apple"));
        items.insert(1, of("banana"));
        items.insert(2, of("cherry"));
        items.delete(0, 1); // 删除 "apple"
        System.out.println("items = " + toJava(items.getDeepValue()));

        // ═══════════════════════════════════════════════════════════
        // 4. Text 容器 — 协同文本编辑
        // ═══════════════════════════════════════════════════════════
        LoroText content = doc.getText("content");
        content.insert(0, "Hello");
        content.insert(5, " World!");
        System.out.println("content = " + toJava(content.getDeepValue()));

        // ═══════════════════════════════════════════════════════════
        // 5. MovableList 容器 — 可移动列表（支持拖拽排序）
        //    方法名是 mov（不是 move）
        // ═══════════════════════════════════════════════════════════
        LoroMovableList tasks = doc.getMovableList("tasks");
        tasks.insert(0, of("Task A"));
        tasks.insert(1, of("Task B"));
        tasks.insert(2, of("Task C"));
        tasks.mov(0, 2); // 将 Task A 移到末尾
        System.out.println("tasks = " + toJava(tasks.getDeepValue()));

        // ═══════════════════════════════════════════════════════════
        // 6. Counter 容器 — 分布式计数器
        //    注意：increment/decrement 接受 double 类型
        // ═══════════════════════════════════════════════════════════
        LoroCounter counter = doc.getCounter("likeCount");
        counter.increment(1.0);
        counter.increment(5.0);
        counter.decrement(2.0);
        System.out.println("counter = " + counter.getValue());

        // ═══════════════════════════════════════════════════════════
        // 7. 容器嵌套 — 构造复杂 JSON 结构
        //    使用具体的 insertXxxContainer 方法创建子容器
        // ═══════════════════════════════════════════════════════════
        LoroMap user = doc.getMap("user");
        user.insert("name", of("Alice"));
        user.insert("age", of(30));

        // 嵌套 Map：使用 insertMapContainer
        LoroMap profile = new LoroMap();
        profile.insert("email", of("alice@example.com"));
        user.insertMapContainer("profile", profile);

        // List 中嵌套 Text 容器：使用 insertTextContainer
        LoroList comments = doc.getList("comments");
        LoroText comment1 = comments.insertTextContainer(0, new LoroText());
        comment1.insert(0, "Great post!");

        // ═══════════════════════════════════════════════════════════
        // 8. 提交 & 导出
        // ═══════════════════════════════════════════════════════════
        doc.commit();
        System.out.println("\n=== Document JSON ===");
        System.out.println(toJava(doc.unwrap().getDeepValue()));

        // 导出完整快照（可持久化到磁盘/数据库）
        byte[] snapshot = doc.exportSnapshot();
        System.out.println("\nSnapshot size: " + snapshot.length + " bytes");

        // ═══════════════════════════════════════════════════════════
        // 9. 从快照恢复
        // ═══════════════════════════════════════════════════════════
        LoroDocument restored = new LoroDocument();
        restored.setPeerId(2);
        restored.importUpdate(snapshot);
        System.out.println("\n=== Restored JSON ===");
        System.out.println(toJava(restored.unwrap().getDeepValue()));

        doc.close();
        restored.close();
    }
}
