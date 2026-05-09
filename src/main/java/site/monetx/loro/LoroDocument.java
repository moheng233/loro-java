package site.monetx.loro;

import java.io.Closeable;
import java.util.List;
import java.util.Objects;

/**
 * LogicCraft 对 Loro CRDT 文档的 Java 封装。
 *
 * <p>内部委托给 UniFFI 生成的 {@code loro.LoroDoc}（Kotlin）。
 * 提供 Java 友好的 API，隐藏 Kotlin 特有语法（sealed class、coroutines 等）。
 *
 * <p>依赖：
 * <ul>
 *   <li>{@code loro.LoroDoc} — UniFFI 生成的 Kotlin 绑定</li>
 *   <li>{@code loro.ContainerIdLike} — 容器 ID trait</li>
 *   <li>{@link RootContainerId} — String → ContainerIdLike 适配器</li>
 * </ul>
 *
 * <h3>基本用法</h3>
 * <pre>{@code
 * LoroDocument doc = new LoroDocument();
 * doc.setPeerId(42);
 *
 * loro.LoroMap nodes = doc.getMap("nodes");
 * nodes.insert("node-1", "hello");
 * doc.commit();
 *
 * byte[] snapshot = doc.exportSnapshot();
 * }</pre>
 *
 * <h3>同步</h3>
 * <pre>{@code
 * doc.subscribeLocalUpdates(callback -> server.sendToPeers(callback));
 * doc.importUpdate(receivedBytes);
 * }</pre>
 */
public final class LoroDocument implements Closeable {

    private final loro.LoroDoc inner;
    private long peerId;

    /**
     * 创建一个新的 Loro 文档（自动分配随机 PeerID）。
     */
    public LoroDocument() {
        this.inner = new loro.LoroDoc();
        this.peerId = LoroBridge.getPeerId(this.inner);
    }

    /**
     * 仅供内部使用：直接访问底层 Kotlin LoroDoc。
     */
    loro.LoroDoc unwrap() {
        return inner;
    }

    // ═══════════════════════════════════════════════════════════════
    // PeerID（调用方自行管理 PeerID 与用户身份的映射，参见 PeerRegistry）
    // ═══════════════════════════════════════════════════════════════

    /**
     * 设置当前写入者的 PeerID。
     *
     * <p><b>警告：</b> 绝不能允许两个并行的对等端共享同一个 PeerID,
     * 否则会导致文档损坏。
     *
     * @param peerId 64 位无符号整数（Java long），必须全局唯一
     */
    public void setPeerId(long peerId) {
        this.peerId = peerId;
        LoroBridge.setPeerId(inner, peerId);
    }

    /** 获取当前 PeerID（Java long）。 */
    public long peerId() {
        return peerId;
    }

    // ═══════════════════════════════════════════════════════════════
    // 通用容器获取
    // ═══════════════════════════════════════════════════════════════

    /** 获取或创建一个根级 Map 容器。 */
    public loro.LoroMap getMap(String name) {
        Objects.requireNonNull(name, "name");
        return inner.getMap(new RootContainerId(name));
    }

    /** 获取或创建一个根级 List 容器。 */
    public loro.LoroList getList(String name) {
        Objects.requireNonNull(name, "name");
        return inner.getList(new RootContainerId(name));
    }

    /** 获取或创建一个根级 Text 容器。 */
    public loro.LoroText getText(String name) {
        Objects.requireNonNull(name, "name");
        return inner.getText(new RootContainerId(name));
    }

    /** 获取或创建一个根级 Tree 容器。 */
    public loro.LoroTree getTree(String name) {
        Objects.requireNonNull(name, "name");
        return inner.getTree(new RootContainerId(name));
    }

    /** 获取或创建一个根级 MovableList 容器。 */
    public loro.LoroMovableList getMovableList(String name) {
        Objects.requireNonNull(name, "name");
        return inner.getMovableList(new RootContainerId(name));
    }

    /** 获取或创建一个根级 Counter 容器。 */
    public loro.LoroCounter getCounter(String name) {
        Objects.requireNonNull(name, "name");
        return inner.getCounter(new RootContainerId(name));
    }

    // ═══════════════════════════════════════════════════════════════
    // 提交
    // ═══════════════════════════════════════════════════════════════

    /**
     * 提交所有待处理的本地操作。
     *
     * <p>事件将在提交后异步发出（microtask 后）。
     */
    public void commit() {
        inner.commit();
    }

    /**
     * 提交并附带 origin 标识和 commit message。
     *
     * @param origin  本地来源标记（不同步给远端，用于事件过滤）
     * @param message 提交消息（同步给所有对等端，类似 git commit message）
     */
    public void commit(String origin, String message) {
        inner.setNextCommitOrigin(origin);
        inner.setNextCommitMessage(message);
        inner.commit();
    }

    // ═══════════════════════════════════════════════════════════════
    // 导出
    // ═══════════════════════════════════════════════════════════════

    /** 导出完整快照（包含全部历史 + 当前状态）。 */
    public byte[] exportSnapshot() throws loro.LoroEncodeException {
        return inner.exportSnapshot();
    }

    /**
     * 导出增量更新——仅包含自 {@code from} 版本以来的操作。
     *
     * @param from 起始版本向量（另一个文档的当前版本）
     */
    public byte[] exportUpdates(loro.VersionVector from) throws loro.LoroEncodeException {
        Objects.requireNonNull(from, "from");
        return inner.exportUpdates(from);
    }

    /**
     * 导出浅快照——丢弃指定版本之前的全部历史。
     *
     * @param frontiers 保留历史的最新版本前沿
     */
    public byte[] exportShallowSnapshot(loro.Frontiers frontiers) throws loro.LoroEncodeException {
        Objects.requireNonNull(frontiers, "frontiers");
        return inner.exportShallowSnapshot(frontiers);
    }

    // ═══════════════════════════════════════════════════════════════
    // 导入
    // ═══════════════════════════════════════════════════════════════

    /**
     * 导入快照或增量更新。
     *
     * @return 导入状态，包含成功应用的 op 范围和可能缺失的依赖
     */
    public loro.ImportStatus importUpdate(byte[] data) throws loro.LoroException {
        Objects.requireNonNull(data, "data");
        return inner.importUpdate(data);
    }

    /** 批量导入多个更新（比逐个导入更高效，只做一次 diff 计算）。 */
    public loro.ImportStatus importBatch(byte[][] updates) throws loro.LoroException {
        Objects.requireNonNull(updates, "updates");
        List<byte[]> list = java.util.Arrays.asList(updates);
        return inner.importBatch(list);
    }

    // ═══════════════════════════════════════════════════════════════
    // 订阅
    // ═══════════════════════════════════════════════════════════════

    /**
     * 订阅本地更新——用于将本地修改发送给其他对等端。
     *
     * @param callback 接收二进制更新数据的回调
     * @return 可用于取消订阅的句柄
     */
    public loro.Subscription subscribeLocalUpdates(loro.LocalUpdateCallback callback) {
        Objects.requireNonNull(callback, "callback");
        return inner.subscribeLocalUpdate(callback);
    }

    /**
     * 订阅根级别文档变更。
     *
     * @param callback 接收 DiffEvent 的回调
     * @return 可用于取消订阅的句柄
     */
    public loro.Subscription subscribeRoot(loro.Subscriber callback) {
        Objects.requireNonNull(callback, "callback");
        return inner.subscribeRoot(callback);
    }

    // ═══════════════════════════════════════════════════════════════
    // 版本控制
    // ═══════════════════════════════════════════════════════════════

    /** 获取当前文档状态的 VersionVector。 */
    public loro.VersionVector stateVersion() {
        return inner.stateVv();
    }

    /** 获取 OpLog 的 VersionVector（最新已知版本）。 */
    public loro.VersionVector oplogVersion() {
        return inner.oplogVv();
    }

    /** 获取当前文档状态的 Frontiers。 */
    public loro.Frontiers stateFrontiers() {
        return inner.stateFrontiers();
    }

    /** 获取 OpLog 的 Frontiers。 */
    public loro.Frontiers oplogFrontiers() {
        return inner.oplogFrontiers();
    }

    /**
     * 将文档回退到指定版本（进入 detached 模式，不可编辑）。
     *
     * @param frontiers 目标版本的 frontiers
     */
    public void checkout(loro.Frontiers frontiers) throws loro.LoroException {
        Objects.requireNonNull(frontiers, "frontiers");
        inner.checkout(frontiers);
    }

    /** 恢复到最新版本（退出 detached 模式）。 */
    public void checkoutToLatest() {
        inner.checkoutToLatest();
    }

    /** 是否处于 detached 模式。 */
    public boolean isDetached() {
        return inner.isDetached();
    }

    // ═══════════════════════════════════════════════════════════════
    // 生命周期
    // ═══════════════════════════════════════════════════════════════

    @Override
    public void close() {
        inner.close();
    }

    @Override
    public String toString() {
        return "LoroDocument{peerId=" + peerId + "}";
    }
}
