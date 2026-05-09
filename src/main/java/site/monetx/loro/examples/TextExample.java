package site.monetx.loro.examples;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;


/**
 * 文本协作示例：展示 LoroText 的插入、删除、富文本样式（mark/unmark）和 Delta 格式。
 *
 * <p>LoroText 使用 CRDT 合并并发编辑，不会出现交错（interleaving）问题。
 * LoroText 也支持样式锚点（style anchor）实现富文本功能。
 */
public final class TextExample {

    private TextExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        LoroDocument doc = new LoroDocument();
        doc.setPeerId(1);

        // ═══════════════════════════════════════════════════════════
        // 文本基本操作
        // ═══════════════════════════════════════════════════════════
        LoroText text = doc.getText("content");
        text.insert(0, "Hello World");
        System.out.println("初始     : " + text.toString());

        text.delete(5, 1);       // 删除空格
        text.insert(5, ", ");
        System.out.println("修改后   : " + text.toString());

        // splice: 删除 + 插入
        String old = text.splice(0, 5, "Hi");
        System.out.println("splice后 : " + text.toString() + "   (删除: '" + old + "')");

        // ═══════════════════════════════════════════════════════════
        // 富文本：配置文本样式
        // ═══════════════════════════════════════════════════════════
        // 在 Loro 的 JVM 绑定中，configTextStyle 由底层 LoroDoc 提供。
        // 如果 UniFFI 生成了对应方法，则可以直接调用；
        // 否则需要通过 LoroText 的 mark/unmark 进行标注（内部已默认支持）。
        doc.unwrap().configTextStyle(java.util.Map.of(
            "bold", java.util.Map.of("expand", "after"),
            "link", java.util.Map.of("expand", "none")
        ));

        // ═══════════════════════════════════════════════════════════
        // 富文本操作
        // ═══════════════════════════════════════════════════════════
        // 重新设置文本内容
        LoroText richText = doc.getText("rich");
        richText.insert(0, "Hello World!");

        // mark: 将前 5 个字符设置为粗体
        richText.mark(
            new loro.LoroText.MarkRange(0, 5),
            "bold",
            true
        );

        // unmark: 移除部分粗体
        richText.unmark(
            new loro.LoroText.MarkRange(2, 5),
            "bold"
        );

        // 插入时根据 expand 行为自动继承样式
        // bold 配置为 expand="after"，插入在粗体后会继承
        richText.insert(5, " Bold"); // "Bold" 会继承 bold 样式

        // ═══════════════════════════════════════════════════════════
        // Delta 格式导出
        // ═══════════════════════════════════════════════════════════
        Delta<String>[] deltas = richText.toDelta();
        System.out.println("\n=== Delta 格式 ===");
        for (Delta<String> d : deltas) {
            if (d.getInsert() != null) {
                System.out.printf("  insert: \"%s\"  attrs: %s%n",
                    d.getInsert(), d.getAttributes());
            }
        }

        // ═══════════════════════════════════════════════════════════
        // Delta 格式导入 — applyDelta
        // ═══════════════════════════════════════════════════════════
        LoroText cloned = doc.getText("cloned");
        cloned.applyDelta(deltas);
        System.out.println("\ncloned = " + cloned.toString());

        // ═══════════════════════════════════════════════════════════
        // 字符串级别更新 — update() 使用 Myers diff
        // ═══════════════════════════════════════════════════════════
        LoroText updatable = doc.getText("updatable");
        updatable.insert(0, "hello loro");
        System.out.println("\n更新前: " + updatable.toString());

        updatable.update("hello world"); // 自动计算差异并应用
        System.out.println("更新后: " + updatable.toString());

        doc.commit();

        // ═══════════════════════════════════════════════════════════
        // 并发文本编辑（模拟两个对等端同时编辑同一文本）
        // ═══════════════════════════════════════════════════════════
        LoroDocument docA = new LoroDocument();
        docA.setPeerId(1);
        LoroText textA = docA.getText("collab");
        textA.insert(0, "Hello");

        LoroDocument docB = new LoroDocument();
        docB.setPeerId(2);
        LoroText textB = docB.getText("collab");
        textB.insert(0, "World");

        // 同步：Loro 使用 Fugue 算法，不会产生 "HWeolrllod" 这种交错
        byte[] updateB = docB.exportSnapshot();
        docA.importUpdate(updateB);

        System.out.println("\n=== 并发合并结果 ===");
        System.out.println("docA.collab = " + textA.toString());
        // 结果: "HelloWorld" 或 "WorldHello"（取决于因果顺序）

        doc.close();
        docA.close();
        docB.close();
    }
}
