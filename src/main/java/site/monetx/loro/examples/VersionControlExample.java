package site.monetx.loro.examples;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;


/**
 * 版本控制示例：展示 Loro 的时间旅行（time-travel）、checkout、fork、detached mode 等功能。
 *
 * <p>类似 Git，Loro 保存完整的编辑历史 DAG。
 * <ul>
 *   <li><b>stateVersion()</b> — 当前状态版本向量</li>
 *   <li><b>stateFrontiers()</b> — 当前状态前沿（Frontiers，紧凑的版本表示）</li>
 *   <li><b>oplogVersion()</b> — OpLog 中已知的最新版本</li>
 *   <li><b>checkout(frontiers)</b> — 跳转到历史版本（只读 detached 模式）</li>
 *   <li><b>checkoutToLatest()</b> — 回到最新版本</li>
 *   <li><b>isDetached()</b> — 是否处于 detached 模式</li>
 * </ul>
 */
public final class VersionControlExample {

    private VersionControlExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        LoroDocument doc = new LoroDocument();
        doc.setPeerId(1);

        // ═══════════════════════════════════════════════════════════
        // 1. 版本向量与 Frontiers 基础
        // ═══════════════════════════════════════════════════════════
        System.out.println("=== 版本状态 ===");
        VersionVector stateVv = doc.stateVersion();
        Frontiers stateFrontiers = doc.stateFrontiers();
        System.out.println("初始 stateVv:       " + stateVv.toJSON());
        System.out.println("初始 stateFrontiers: " + stateFrontiers);

        // ═══════════════════════════════════════════════════════════
        // 2. 时间旅行：记录历史版本并 checkout
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 时间旅行 ===");

        LoroText text = doc.getText("text");
        text.insert(0, "H");
        doc.commit();
        Frontiers v1 = doc.stateFrontiers(); // 版本 1: "H"

        text.insert(1, "i");
        doc.commit();
        Frontiers v2 = doc.stateFrontiers(); // 版本 2: "Hi"

        text.insert(2, "!");
        doc.commit();
        Frontiers v3 = doc.stateFrontiers(); // 版本 3: "Hi!"

        // 查看当前内容
        System.out.println("最新版本: " + text.toString()); // "Hi!"

        // 回到版本 1
        doc.checkout(v1);
        System.out.println("checkout(v1): " + text.toString()); // "H"
        System.out.println("isDetached: " + doc.isDetached()); // true

        // 回到版本 2
        doc.checkout(v2);
        System.out.println("checkout(v2): " + text.toString()); // "Hi"

        // 回到最新版本
        doc.checkoutToLatest();
        System.out.println("checkoutToLatest: " + text.toString()); // "Hi!"
        System.out.println("isDetached: " + doc.isDetached()); // false

        // ═══════════════════════════════════════════════════════════
        // 3. detached 模式中的 import 行为
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== detached 模式 import ===");

        LoroDocument remote = new LoroDocument();
        remote.setPeerId(2);
        remote.getText("text").insert(0, "Remote edit");
        byte[] remoteUpdate = remote.exportSnapshot();

        // checkout 后，import 被记录但不应用到当前状态
        doc.checkout(v1);
        doc.importUpdate(remoteUpdate);
        System.out.println("detached 时 import 后: " + text.toString()); // 仍是 "H"

        // checkoutToLatest 后，import 的内容才生效
        doc.checkoutToLatest();
        System.out.println("回到最新后: " + text.toString()); // "Hi!Remote edit"

        // ═══════════════════════════════════════════════════════════
        // 4. 版本向量与 Frontiers 互转
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 版本互转 ===");

        Frontiers f = doc.stateFrontiers();
        VersionVector vv = doc.stateVersion();

        // Frontiers → VersionVector
        VersionVector fromFF = doc.unwrap().frontiersToVV(f);
        System.out.println("frontiersToVV: " + fromFF.toJSON());

        // VersionVector → Frontiers
        Frontiers fromVV = doc.unwrap().vvToFrontiers(vv);
        System.out.println("vvToFrontiers: " + fromVV);

        // ═══════════════════════════════════════════════════════════
        // 5. 比较版本
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 版本比较 ===");

        // cmpWithFrontiers: -1 表示落后, 0 表示相等, 1 表示超前
        int cmp = doc.unwrap().cmpWithFrontiers(v1);
        System.out.println("当前 vs v1: " + (cmp > 0 ? "超前" : cmp < 0 ? "落后" : "相等"));

        // cmpFrontiers: 比较两个 Frontiers（可能返回 undefined 表示不可比较/并行）
        Integer cmp2 = doc.unwrap().cmpFrontiers(v1, v2);
        System.out.println("v1 vs v2: " + (cmp2 == null ? "不可比较(并行)" : cmp2 < 0 ? "v1 < v2" : "v1 > v2"));

        // ═══════════════════════════════════════════════════════════
        // 6. 统计信息
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 文档统计 ===");
        System.out.println("changeCount: " + doc.unwrap().changeCount());
        System.out.println("opCount:     " + doc.unwrap().opCount());

        doc.close();
        remote.close();
    }
}
