package site.monetx.loro.examples;

import site.monetx.loro.bindgen.LoroValue;
import site.monetx.loro.bindgen.LoroValueLike;

/**
 * Utility to create {@link LoroValueLike} values from Java primitives,
 * and to convert {@link LoroValue} back to Java objects.
 *
 * <p>UniFFI 生成的 Kotlin 代码要求容器操作方法接受 {@code LoroValueLike}，
 * 本类提供便捷的工厂方法避免手写匿名类。
 */
public final class LoroValues {

    private LoroValues() {}

    /** 创建字符串值。 */
    public static LoroValueLike of(String value) {
        return () -> new LoroValue.String(value);
    }

    /** 创建 64 位整数值。 */
    public static LoroValueLike of(long value) {
        return () -> new LoroValue.I64(value);
    }

    /** 创建浮点数值。 */
    public static LoroValueLike of(double value) {
        return () -> new LoroValue.Double(value);
    }

    /** 创建布尔值。 */
    public static LoroValueLike of(boolean value) {
        return () -> new LoroValue.Bool(value);
    }

    /** 创建 null 值。 */
    public static LoroValueLike ofNull() {
        return () -> LoroValue.Null.INSTANCE;
    }

    /** 将 LoroValue 转换为 Java 原生对象，方便打印。 */
    public static Object toJava(LoroValue v) {
        if (v instanceof LoroValue.String) return ((LoroValue.String) v).getValue();
        if (v instanceof LoroValue.I64)    return ((LoroValue.I64)    v).getValue();
        if (v instanceof LoroValue.Double) return ((LoroValue.Double) v).getValue();
        if (v instanceof LoroValue.Bool)   return ((LoroValue.Bool)   v).getValue();
        if (v instanceof LoroValue.Null)   return null;
        return v; // List / Map / Container
    }
}
