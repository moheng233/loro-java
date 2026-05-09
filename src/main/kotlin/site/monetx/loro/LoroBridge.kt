@file:JvmName("LoroBridge")

package site.monetx.loro

import site.monetx.loro.bindgen.LoroDoc

/**
 * Kotlin ↔ Java 类型桥接。
 *
 * <p>Kotlin 的 {@code ULong}（inline value class）和 backtick 方法名
 * 无法从 Java 直接调用。本文件提供 Java 可调用的静态辅助方法。
 */
public fun longToULong(value: Long): kotlin.ULong = value.toULong()

public fun uLongToLong(value: kotlin.ULong): Long = value.toLong()

/** 从 Java 读取 LoroDoc 的 PeerID（规避 backtick 方法名）。 */
public fun getPeerId(doc: LoroDoc): Long = doc.peerId().toLong()

/** 从 Java 设置 LoroDoc 的 PeerID（规避 backtick 方法名）。 */
public fun setPeerId(doc: LoroDoc, peerId: Long) {
    doc.setPeerId(peerId.toULong())
}
