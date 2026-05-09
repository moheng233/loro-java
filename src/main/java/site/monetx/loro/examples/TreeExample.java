package site.monetx.loro.examples;

import site.monetx.loro.LoroDocument;
import site.monetx.loro.LoroNativeLoader;
import site.monetx.loro.bindgen.*;


/**
 * 树形结构示例：展示 LoroTree 的用法。
 *
 * <p>LoroTree 基于 Kleppmann 等人的可移动树 CRDT 算法。
 * 支持创建、移动、删除节点，并发移动不会产生循环。
 * 每个节点关联一个 LoroMap 用于存储元数据。
 * 默认启用 Fractional Index 保证兄弟节点有序排列。
 */
public final class TreeExample {

    private TreeExample() {}

    public static void main(String[] args) throws Exception {
        LoroNativeLoader.load();

        LoroDocument doc = new LoroDocument();
        doc.setPeerId(1);

        // ═══════════════════════════════════════════════════════════
        // 1. 创建树节点
        // ═══════════════════════════════════════════════════════════
        System.out.println("=== 创建树 ===");

        LoroTree fileSystem = doc.getTree("files");

        // 创建根节点
        LoroTreeNode root = fileSystem.createNode();
        root.getData().set("name", "root");
        root.getData().set("type", "folder");

        // 创建子节点（默认追加到末尾）
        LoroTreeNode src = fileSystem.createNode(root.getId());
        src.getData().set("name", "src");
        src.getData().set("type", "folder");

        LoroTreeNode readme = fileSystem.createNode(root.getId());
        readme.getData().set("name", "README.md");
        readme.getData().set("type", "file");

        // 在指定位置创建子节点
        LoroTreeNode tests = fileSystem.createNode(root.getId(), 1); // 插入到索引 1
        tests.getData().set("name", "tests");
        tests.getData().set("type", "folder");

        // 在 src 下创建子节点
        LoroTreeNode mainFile = fileSystem.createNode(src.getId());
        mainFile.getData().set("name", "Main.java");
        mainFile.getData().set("type", "file");

        printTree(fileSystem, "");

        // ═══════════════════════════════════════════════════════════
        // 2. 移动节点
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 移动节点 ===");

        // 将 tests 移到 src 下面
        fileSystem.move(tests.getId(), src.getId());
        System.out.println("move tests → src/ 之后:");
        printTree(fileSystem, "");

        // moveAfter / moveBefore
        LoroTreeNode lib = fileSystem.createNode(src.getId());
        lib.getData().set("name", "lib");
        lib.getData().set("type", "folder");

        // 将 lib 移到 tests 前面
        lib.moveBefore(tests);
        System.out.println("moveBefore lib → tests 之后:");
        printTree(fileSystem, "");

        // ═══════════════════════════════════════════════════════════
        // 3. 删除节点（连同子树）
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 删除节点 ===");

        LoroTreeNode temp = fileSystem.createNode(root.getId());
        temp.getData().set("name", "temp");
        temp.getData().set("type", "folder");
        fileSystem.createNode(temp.getId()).getData().set("name", "tmp.txt");

        System.out.println("删除前 temp 存在: " + fileSystem.has(temp.getId()));
        fileSystem.delete(temp.getId());
        System.out.println("删除后 temp 存在: " + fileSystem.has(temp.getId())); // 仍为 true（保留墓碑）
        System.out.println("temp 已删除:     " + fileSystem.isNodeDeleted(temp.getId()));

        printTree(fileSystem, "");

        // ═══════════════════════════════════════════════════════════
        // 4. 节点元数据（LoroMap）
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 节点元数据 ===");

        // 每个节点的 .data 是一个 LoroMap
        LoroMap rootMeta = root.getData();
        rootMeta.set("owner", "Alice");
        rootMeta.set("createdAt", "2025-01-01");

        // 嵌套容器
        LoroList tags = rootMeta.setContainer("tags", new LoroList());
        tags.insert(0, "project");
        tags.insert(1, "java");

        System.out.println("root metadata: " + rootMeta.toJSON());

        // ═══════════════════════════════════════════════════════════
        // 5. 查询节点信息
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== 查询节点 ===");

        // 获取所有节点
        LoroTreeNode[] allNodes = fileSystem.nodes();
        System.out.println("总节点数: " + allNodes.length);

        // 获取根节点
        LoroTreeNode[] roots = fileSystem.roots();
        System.out.println("根节点数: " + roots.length);

        // 子节点
        LoroTreeNode[] children = root.children();
        System.out.println("root 的子节点:");
        for (LoroTreeNode child : children) {
            System.out.println("  - " + child.getData().get("name")
                + " (index=" + child.index() + ")");
        }

        // 检查节点是否存在
        System.out.println("root 包含 mainFile: " + fileSystem.has(mainFile.getId()));

        // ═══════════════════════════════════════════════════════════
        // 6. Fractional Index 控制
        // ═══════════════════════════════════════════════════════════
        System.out.println("\n=== Fractional Index ===");

        // 默认启用
        System.out.println("FI enabled: " + fileSystem.isFractionalIndexEnabled());

        // 获取节点的 fractional index（需要 attached 状态）
        if (mainFile.fractionalIndex() != null) {
            System.out.println("mainFile FI: " + mainFile.fractionalIndex());
        }

        doc.commit();
        doc.close();
    }

    /**
     * 递归打印树结构（depth-first）。
     */
    private static void printTree(LoroTree tree, String indent) {
        for (LoroTreeNode root : tree.roots()) {
            printNode(tree, root, indent);
        }
    }

    private static void printNode(LoroTree tree, LoroTreeNode node, String indent) {
        if (node.isDeleted()) {
            System.out.println(indent + "  [" + node.getData().get("name") + "] (已删除)");
            return;
        }
        String type = String.valueOf(node.getData().get("type"));
        String name = String.valueOf(node.getData().get("name"));
        System.out.println(indent + (type.equals("folder") ? "📁 " : "📄 ") + name);

        LoroTreeNode[] children = node.children();
        if (children != null) {
            for (LoroTreeNode child : children) {
                printNode(tree, child, indent + "  ");
            }
        }
    }
}
