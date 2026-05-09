package site.monetx.loro.examples;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;


/**
 * 文档同步示例：展示如何使用 Loro 在多端之间同步 CRDT 文档。
 *
 * <p>核心概念：
 * <ul>
 *   <li><b>VersionVector</b> — 版本向量，描述每个 Peer 已包含的 op 数量</li>
 *   <li><b>exportSnapshot()</b> — 导出完整快照（含全部历史 + 当前状态）</li>
 *   <li><b>exportUpdates(from)</b> — 导出增量更新（仅含从 from 版本以来的变更）</li>
 *   <li><b>importUpdate(data)</b> — 导入快照或增量更新</li>
 *   <li><b>importBatch(updates)</b> — 批量导入（比逐个导入更高效）</li>
 * </ul>
 *
 * <p>两轮数据交换即可实现同步：
 * <pre>{@code
 * // 第一轮：交换版本向量
 * vvA = docA.stateVersion()
 * vvB = docB.stateVersion()
 *
 * // 第二轮：导出对方缺少的操作
 * updateA = docA.exportUpdates(vvB)
 * updateB = docB.exportUpdates(vvA)
 *
 * // 互相导入
 * docB.importUpdate(updateA)
 * docA.importUpdate(updateB)
 * }</pre>
 */
public final class SyncExample {

    private SyncExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        // ═══════════════════════════════════════════════════════════
        // 1. 基本同步：两个文档交换更新
        // ═══════════════════════════════════════════════════════════
        System.out.println("=== 基本同步 ===");

        LoroDocument docA = new LoroDocument();
        docA.setPeerId(1);
        docA.getText("text").insert(0, "Hello");
        docA.getMap("meta").set("author", "Alice");

        LoroDocument docB = new LoroDocument();
        docB.setPeerId(2);

        // 方式 1：直接交换完整快照（简单，适合初始同步）
        byte[] snapshot = docA.exportSnapshot();
        docB.importUpdate(snapshot);
        System.out.println("docB.text  = " + docB.getText("text").toString());
        System.out.println("docB.meta  = " + docB.getMap("meta").toJSON());

        // ═══════════════════════════════════════════════════════════
        // 2. 增量同步（仅交换缺少的操作）
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 增量同步 ===");

        // 双方同时进行并发编辑
        LoroDocument peer1 = new LoroDocument();
        peer1.setPeerId(10);
        LoroText text1 = peer1.getText("text");
        text1.insert(0, "Hello");

        LoroDocument peer2 = new LoroDocument();
        peer2.setPeerId(20);
        LoroText text2 = peer2.getText("text");
        text2.insert(0, "World");

        // 步骤 1: 交换版本向量
        VersionVector vv1 = peer1.stateVersion();
        VersionVector vv2 = peer2.stateVersion();

        // 步骤 2: 导出对方缺少的操作
        byte[] updateFrom1 = peer1.exportUpdates(vv2);
        byte[] updateFrom2 = peer2.exportUpdates(vv1);

        // 步骤 3: 互相导入
        peer2.importUpdate(updateFrom1);
        peer1.importUpdate(updateFrom2);

        System.out.println("peer1.text = " + text1.toString());
        System.out.println("peer2.text = " + text2.toString());
        System.out.println("两者一致: " + text1.toString().equals(text2.toString()));

        // ═══════════════════════════════════════════════════════════
        // 3. 实时同步：subscribeLocalUpdates + importUpdate
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 实时同步（模拟）===");

        LoroDocument liveA = new LoroDocument();
        liveA.setPeerId(100);
        LoroText liveTextA = liveA.getText("live");

        LoroDocument liveB = new LoroDocument();
        liveB.setPeerId(200);

        // A 订阅本地更新 — 通常是发送给服务器/WebSocket
        liveA.subscribeLocalUpdates(update -> {
            try {
                liveB.importUpdate(update);
            } catch (LoroException e) {
                e.printStackTrace();
            }
        });

        // B 订阅本地更新 — 同样发送给 A
        liveB.subscribeLocalUpdates(update -> {
            try {
                liveA.importUpdate(update);
            } catch (LoroException e) {
                e.printStackTrace();
            }
        });

        // A 编辑
        liveTextA.insert(0, "Hello");
        liveA.commit();

        // B 编辑
        LoroText liveTextB = liveB.getText("live");
        liveTextB.insert(5, " World");
        liveB.commit();

        // 等待事件触发（UniFFI 绑定中事件可能是同步的）
        Thread.sleep(50);

        System.out.println("liveA.text = " + liveTextA.toString());
        System.out.println("liveB.text = " + liveTextB.toString());

        // ═══════════════════════════════════════════════════════════
        // 4. 批量导入 — 更高效的导入方式
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 批量导入 ===");

        LoroDocument batchDoc = new LoroDocument();
        batchDoc.setPeerId(300);

        // 生成多个增量更新
        LoroDocument tmp = new LoroDocument();
        tmp.setPeerId(400);
        LoroText tmpText = tmp.getText("batch");
        tmpText.insert(0, "A");
        VersionVector v1 = tmp.stateVersion();
        tmpText.insert(1, "B");
        byte[] update1 = tmp.exportUpdates(v1);
        VersionVector v2 = tmp.stateVersion();
        tmpText.insert(2, "C");
        byte[] update2 = tmp.exportUpdates(v2);

        // 批量导入（只做一次 diff 计算，比逐个导入快）
        byte[][] batch = new byte[][] { update1, update2 };
        ImportStatus status = batchDoc.importBatch(batch);

        System.out.println("batchDoc.text = " + batchDoc.getText("batch").toString());
        System.out.println("import success: " + status.getSuccess());

        // ═══════════════════════════════════════════════════════════
        // 5. ImportStatus — 检查导入状态
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== ImportStatus ===");
        ImportStatus singleStatus = batchDoc.importUpdate(update1);
        System.out.println("已成功应用: " + singleStatus.getSuccess());
        // pending 为空表示没有缺失的依赖操作
        System.out.println("待处理操作: " + singleStatus.getPending());

        peer1.close();
        peer2.close();
        liveA.close();
        liveB.close();
        batchDoc.close();
        tmp.close();
        docA.close();
        docB.close();
    }
}
