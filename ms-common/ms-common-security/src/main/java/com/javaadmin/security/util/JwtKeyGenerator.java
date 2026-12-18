package com.javaadmin.security.util;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/**
 * RSA 密钥对生成工具（一次性使用）：
 * <pre>
 *   mvn -q -pl ms-common/ms-common-security exec:java -Dexec.mainClass=com.javaadmin.security.util.JwtKeyGenerator
 *   （或直接 java -cp 编译产物 运行 main）
 * 输出私钥(PKCS8)/公钥(X509) 的 base64，粘贴到 application.yml 的 javaadmin.jwt.private-key/public-key。
 * 生产环境密钥不进代码仓库，走配置中心加密/KMS。
 * </pre>
 */
public final class JwtKeyGenerator {

    private JwtKeyGenerator() {
    }

    public static void main(String[] args) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair pair = generator.generateKeyPair();

        String privateKey = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        String publicKey = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
        System.out.println("private-key: " + privateKey);
        System.out.println("public-key:  " + publicKey);
    }
}