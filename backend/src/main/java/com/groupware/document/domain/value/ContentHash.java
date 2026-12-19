package com.groupware.document.domain.value;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

public record ContentHash(String value) {

    private static final String SEPARATOR = "\n";
    private static final int HASH_LENGTH = 64;

    public ContentHash {
        Objects.requireNonNull(value, "value");
        boolean hasHashLength = value.length() == HASH_LENGTH;
        boolean onlyLowerHex = value.chars().allMatch(c -> ('0' <= c && c <= '9') || ('a' <= c && c <= 'f'));
        if (!hasHashLength || !onlyLowerHex) {
            throw new IllegalArgumentException("내용 해시는 소문자 16진수 64자여야 합니다.");
        }
    }

    public static ContentHash of(String content, long formVersionId, String rendererVersion) {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(rendererVersion, "rendererVersion");
        String material = content + SEPARATOR + Long.toString(formVersionId) + SEPARATOR + rendererVersion;
        MessageDigest sha256;
        try {
            sha256 = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("이 JAVA에서 SHA-256을 사용할 수 없습니다.", e);
        }
        byte[] digest = sha256.digest(material.getBytes(StandardCharsets.UTF_8));
        return new ContentHash(HexFormat.of().formatHex(digest));
    }
}
