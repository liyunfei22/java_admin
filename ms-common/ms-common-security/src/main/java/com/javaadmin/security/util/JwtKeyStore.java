package com.javaadmin.security.util;

import com.javaadmin.security.token.JwtProperties;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * JWT 密钥仓库：本地文件持久化的 RSA 密钥对（开发机免手抄）。
 * <pre>
 * 行为：
 *   1) 首次启动：自动生成 2048 位 RSA 密钥对，写入 ${keyDir}/private_key.pem 与 public_key.pem（纯 base64，无 PEM 头）；
 *   2) 之后启动：直接读取，密钥不变（token 不会因重启失效）；
 *   3) 文件被删 → 重新生成（旧 token 全部失效，属预期）。
 * 为什么不用 application.yml 内嵌密钥（曾踩过的坑：超长 base64 手工复制极易丢字符导致解码失败）：
 *   密钥属于「环境事实」而非「代码/配置」，生产放 KMS/配置中心加密，本质是同一原则。
 * M3 说明：auth(签)/gateway(验) 共享同一 keyDir(默认 ~/.javaadmin/jwt)，即共享同一密钥对——开发机天然成立。
 * </pre>
 */
@Slf4j
public final class JwtKeyStore {

    private JwtKeyStore() {
    }

    public static KeyPair loadOrGenerate(JwtProperties properties) throws Exception {
        Path dir = Path.of(properties.getKeyDir());
        Files.createDirectories(dir);
        Path privatePath = dir.resolve("private_key.pem");
        Path publicPath = dir.resolve("public_key.pem");

        if (Files.exists(privatePath) && Files.exists(publicPath)) {
            return read(privatePath, publicPath);
        }
        if (properties.isVerifyOnly()) {
            // 验签模式：只读公钥，绝不在本服务落地私钥（安全边界）；密钥由 auth 服务生成共享
            if (Files.exists(publicPath) && !Files.exists(privatePath)) {
                PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(
                        new X509EncodedKeySpec(Base64.getDecoder().decode(readBase64(publicPath))));
                return new KeyPair(publicKey, null);
            }
            throw new IllegalStateException(
                    "verify-only 模式缺少公钥: " + publicPath + " —— 请先启动 ms-auth 生成并共享密钥对");
        }
        return generate(dir, privatePath, publicPath);
    }

    private static KeyPair read(Path privatePath, Path publicPath) throws Exception {
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
        PrivateKey privateKey = keyFactory.generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(readBase64(privatePath))));
        PublicKey publicKey = keyFactory.generatePublic(
                new X509EncodedKeySpec(Base64.getDecoder().decode(readBase64(publicPath))));
        return new KeyPair(publicKey, privateKey);
    }

    private static KeyPair generate(Path dir, Path privatePath, Path publicPath) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();

        Files.writeString(privatePath, Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()));
        Files.writeString(publicPath, Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));
        log.warn("JWT 密钥对不存在，已自动生成到 {}（删除文件将导致所有已签发 token 失效）", dir.toAbsolutePath());
        return pair;
    }

    private static String readBase64(Path path) throws IOException {
        return String.join("", Files.readAllLines(path, StandardCharsets.UTF_8)).trim();
    }
}