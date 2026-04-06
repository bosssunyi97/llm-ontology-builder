package com.cmict.frame.core.util.cipher;

/**
 * SM4 工具类（迁移适配占位）。
 *
 * 说明：原系统若使用国密 SM4 加解密，这里需要替换为你们真实的 SM4 实现。
 * 目前为了让项目先跑起来，默认做“透传”(encode/decode 不改变内容)。
 */
public class Sm4Util {

    public static final String LOGIN_KEY = "LOGIN_KEY";

    public static String encode(String plain) {
        return plain;
    }

    public static String encode(String plain, String key, Integer encrypt) {
        return plain;
    }

    public static String decode(String cipher) {
        return cipher;
    }

    public static String decode(String cipher, String key) {
        return cipher;
    }
}
