package site.monetx.loro;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Loro native library 加载器。
 *
 * <p>UniFFI 生成的 Kotlin 代码通过 JNA 加载 {@code loro_ffi} native library。
 * 在 Minecraft mod 环境中，.dll/.so/.dylib 打包在 mod jar 中，
 * 需要在运行时提取到临时目录后再加载。
 *
 * <p>使用方法：在 mod 初始化时调用 {@link #load()}。
 *
 * <pre>{@code
 * static {
 *     LoroNativeLoader.load();
 * }
 * }</pre>
 */
public final class LoroNativeLoader {

    private static volatile boolean loaded = false;

    private LoroNativeLoader() {}

    /**
     * 提取并加载 loro_ffi native library。
     *
     * <p>幂等——多次调用只执行一次加载。
     *
     * @throws RuntimeException 如果加载失败
     */
    public static synchronized void load() {
        if (loaded) {
            return;
        }

        String libName = getPlatformLibraryName();
        Path tempLib = null;

        try {
            // 1. 从 classpath 提取 native library 到临时文件
            String resourcePath = "/natives/" + libName;
            try (InputStream in = LoroNativeLoader.class.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    throw new IOException(
                        "Native library not found in classpath: " + resourcePath
                        + "\nMake sure loro-ffi has been built with 'cargo build --release'"
                        + " and the output is placed in loro-java/src/main/resources/natives/"
                    );
                }

                // 使用可预测的文件名，放在 java.io.tmpdir 下
                Path tempDir = Path.of(System.getProperty("java.io.tmpdir"), "logiccraft-loro");
                Files.createDirectories(tempDir);
                tempLib = tempDir.resolve(libName);

                // 始终覆盖以支持版本升级
                Files.copy(in, tempLib, StandardCopyOption.REPLACE_EXISTING);
            }

            // 2. 加载 library
            System.load(tempLib.toAbsolutePath().toString());
            loaded = true;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load loro_ffi native library", e);
        }
    }

    /** 是否已加载。 */
    public static boolean isLoaded() {
        return loaded;
    }

    private static String getPlatformLibraryName() {
        String os = System.getProperty("os.name").toLowerCase();
        String arch = System.getProperty("os.arch").toLowerCase();

        if (os.contains("win")) {
            return "loro_ffi.dll";
        } else if (os.contains("mac")) {
            return "libloro_ffi.dylib";
        } else {
            // Linux
            return "libloro_ffi.so";
        }
    }
}
