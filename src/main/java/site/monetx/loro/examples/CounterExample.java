package site.monetx.loro.examples;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;


/**
 * 计数器示例：展示 LoroCounter 的用法。
 *
 * <p>Loro Counter 将所有增量累加，支持整数和浮点数。
 * 并发 increment/decrement 的和等于各自增量的总和。
 *
 * <p>典型用途：点赞数、投票数、库存数量等分布式计数场景。
 */
public final class CounterExample {

    private CounterExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        // ═══════════════════════════════════════════════════════════
        // 1. 基本计数操作
        // ═══════════════════════════════════════════════════════════
        System.out.println("=== 基本计数 ===");

        LoroDocument doc = new LoroDocument();
        doc.setPeerId(1);

        LoroCounter likes = doc.getCounter("likes");
        likes.increment(1);
        likes.increment(10);
        likes.decrement(3);

        System.out.println("likes = " + likes.getValue()); // 8
        doc.commit();

        // ═══════════════════════════════════════════════════════════
        // 2. 并发计数 — 分布式场景
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 并发计数 ===");

        LoroDocument docA = new LoroDocument();
        docA.setPeerId(1);
        LoroCounter counterA = docA.getCounter("score");
        counterA.increment(10);

        LoroDocument docB = new LoroDocument();
        docB.setPeerId(2);
        LoroCounter counterB = docB.getCounter("score");
        counterB.increment(20);

        // 双方同时做不同操作
        counterA.decrement(5);  // A: 10 - 5 = 5
        counterB.increment(7);  // B: 20 + 7 = 27

        // 同步
        byte[] updateA = docA.exportSnapshot();
        byte[] updateB = docB.exportSnapshot();
        docA.importUpdate(updateB);
        docB.importUpdate(updateA);

        // 合并后：10 - 5 + 20 + 7 = 32
        System.out.println("合并后 counterA = " + docA.getCounter("score").getValue());
        System.out.println("合并后 counterB = " + docB.getCounter("score").getValue());
        System.out.println("两者一致: " +
            (docA.getCounter("score").getValue() == docB.getCounter("score").getValue()));

        // ═══════════════════════════════════════════════════════════
        // 3. 多个计数器
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 多个计数器 ===");

        LoroDocument multi = new LoroDocument();
        multi.setPeerId(3);

        LoroCounter views = multi.getCounter("views");
        LoroCounter shares = multi.getCounter("shares");
        LoroCounter bookmarks = multi.getCounter("bookmarks");

        views.increment(100);
        shares.increment(25);
        bookmarks.increment(30);

        // 浮点数也支持
        LoroCounter rating = multi.getCounter("rating");
        rating.increment(4.5);

        System.out.println("views:     " + views.getValue());
        System.out.println("shares:    " + shares.getValue());
        System.out.println("bookmarks: " + bookmarks.getValue());
        System.out.println("rating:    " + rating.getValue());

        multi.commit();

        doc.close();
        docA.close();
        docB.close();
        multi.close();
    }
}
