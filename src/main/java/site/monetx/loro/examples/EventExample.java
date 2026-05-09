package site.monetx.loro.examples;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;


/**
 * 撤销/重做示例：展示 Loro 的事件订阅（subscribe/subscribeRoot/subscribeLocalUpdates）。
 *
 * <p>注意：本示例主要展示事件系统，UndoManager 是 Loro 提供的原生撤销管理器，
 * 但需要通过 UniFFI 绑定暴露。如果 UndoManager 尚未生成绑定，
 * 可以使用 checkout + revertTo 实现类似效果。
 *
 * <p>事件类型：
 * <ul>
 *   <li><b>subscribeRoot</b> — 订阅根级别文档变更</li>
 *   <li><b>subscribeLocalUpdates</b> — 订阅本地更新（用于同步）</li>
 *   <li><b>事件批量</b> — 一次 commit/import/checkout 触发一批事件</li>
 * </ul>
 */
public final class EventExample {

    private EventExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        LoroDocument doc = new LoroDocument();
        doc.setPeerId(1);

        // ═══════════════════════════════════════════════════════════
        // 1. 订阅根级别变更
        // ═══════════════════════════════════════════════════════════
        System.out.println("=== 订阅根级别变更 ===");

        Subscription rootSub = doc.subscribeRoot(event -> {
            System.out.println("\n--- Root Event ---");
            System.out.println("触发方式: " + event.getBy());
            System.out.println("原始来源: " + event.getOrigin());

            for (LoroEvent e : event.getEvents()) {
                System.out.println("  目标容器: " + e.getTarget());
                System.out.println("  路径:     " + e.getPath());
                System.out.println("  Diff:     " + e.getDiff());
            }
        });

        // 触发 local commit 事件
        LoroText text = doc.getText("text");
        text.insert(0, "Hello");
        doc.commit();

        // 触发 import 事件
        LoroDocument remote = new LoroDocument();
        remote.setPeerId(2);
        remote.getText("text").insert(0, "World");
        byte[] update = remote.exportSnapshot();
        doc.importUpdate(update);

        // ═══════════════════════════════════════════════════════════
        // 2. 带 origin 的 commit 用于事件过滤
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 带 origin 的 commit ===");

        LoroDocument filtered = new LoroDocument();
        filtered.setPeerId(10);

        filtered.subscribeRoot(event -> {
            System.out.println("收到事件, origin=" + event.getOrigin()
                + ", by=" + event.getBy());
        });

        filtered.getText("text").insert(0, "test");
        filtered.commit("user-input", "Added greeting");
        // origin="user-input" 可以在回调中用来过滤特定来源的事件

        // ═══════════════════════════════════════════════════════════
        // 3. 订阅本地更新（用于同步）
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 订阅本地更新 ===");

        LoroDocument localDoc = new LoroDocument();
        localDoc.setPeerId(100);

        localDoc.subscribeLocalUpdates(updateBytes -> {
            System.out.println("本地更新: " + updateBytes.length + " bytes");
            // 在真实应用中，这里会通过 WebSocket 等发送给其他对等端
        });

        localDoc.getText("text").insert(0, "Broadcast me");
        localDoc.commit();

        // ═══════════════════════════════════════════════════════════
        // 4. 取消订阅
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 取消订阅 ===");
        rootSub.unsubscribe(); // 不再接收根级别事件
        System.out.println("已取消 root subscription");

        text.insert(6, " again");
        doc.commit();
        System.out.println("（此操作不会触发回调）");

        // ═══════════════════════════════════════════════════════════
        // 5. 使用 checkpoint 模拟撤销/重做
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== Checkpoint 模拟撤销 ===");

        LoroDocument undoDoc = new LoroDocument();
        undoDoc.setPeerId(200);
        LoroText undoText = undoDoc.getText("undo");

        // 保存 checkpoint
        undoText.insert(0, "Version 1");
        undoDoc.commit();
        Frontiers checkpoint1 = undoDoc.stateFrontiers();

        undoText.insert(9, " - modified");
        undoDoc.commit();
        System.out.println("修改后: " + undoText.toString());

        // "撤销" — 回到上一个 checkpoint
        undoDoc.checkout(checkpoint1);
        System.out.println("撤销后: " + undoText.toString());

        // "重做" — 回到最新版本
        undoDoc.checkoutToLatest();
        System.out.println("重做后: " + undoText.toString());

        // ═══════════════════════════════════════════════════════════
        // 6. revertTo — 通过生成逆向操作回到指定版本
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== revertTo ===");

        LoroDocument revertDoc = new LoroDocument();
        revertDoc.setPeerId(300);
        LoroText revertText = revertDoc.getText("revert");

        revertText.insert(0, "Hello World");
        revertDoc.commit();
        Frontiers afterHello = revertDoc.stateFrontiers();
        System.out.println("初始: " + revertText.toString());

        revertText.delete(5, 1);    // 删除空格 → "HelloWorld"
        revertText.insert(5, ", "); // "Hello, World"
        revertDoc.commit();
        System.out.println("修改后: " + revertText.toString());

        // 回到 afterHello 版本（仅 "Hello World"）
        revertDoc.unwrap().revertTo(afterHello.toOpIds());
        System.out.println("revertTo后: " + revertText.toString());

        doc.close();
        remote.close();
        filtered.close();
        localDoc.close();
        undoDoc.close();
        revertDoc.close();
    }
}
