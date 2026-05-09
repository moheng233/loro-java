package site.monetx.loro;

import java.util.Objects;

import org.jetbrains.annotations.NotNull;
import site.monetx.loro.bindgen.ContainerId;
import site.monetx.loro.bindgen.ContainerIdLike;
import site.monetx.loro.bindgen.ContainerType;

/**
 * 字符串 → ContainerIdLike 适配器。
 *
 * <p>UniFFI 生成的 {@code ContainerIdLike} 是一个 trait interface，
 * 不能直接用 String 调用 {@code getMap()} 等容器获取方法。
 * 本类实现 {@code ContainerIdLike}，将逻辑容器名称包装为符合要求的 {@code ContainerId}。
 */
public final class RootContainerId implements ContainerIdLike {

    private final String rootName;

    public RootContainerId(String rootName) {
        this.rootName = Objects.requireNonNull(rootName, "rootName");
    }

    @Override
    public @NotNull ContainerId asContainerId(@NotNull ContainerType ty) {
        return new ContainerId.Root(rootName.toLowerCase(), ty);
    }

    @Override
    public String toString() {
        return "RootContainerId(" + rootName + ")";
    }
}
