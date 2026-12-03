package com.groupware.tool;

import com.groupware.config.PasswordEncoderConfig;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.Console;
import java.nio.CharBuffer;
import java.util.Arrays;

/**
 * 회사 개설 스크립트에 넣을 첫 관리자 비밀번호 해시를 만드는 데에 쓰임
 * 비밀번호는 화면에 보이지 않게 두 번 입력하고, 해시는 한 줄만 출력
 * 테스트 소스에 있으므로 WAR에 포함되지 않음
 */
public final class PasswordHashTool {

    private static final int MIN_PASSWORD_LENGTH = 15;

    private PasswordHashTool() {

    }

    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("No console. Run this in Windows PowerShell or cmd.");
            return;
        }
        char[] password = console.readPassword("New password: ");
        char[] confirm = console.readPassword("Repeat password: ");
        String problem = findProblem(password, confirm);
        if (problem != null) {
            clear(password, confirm);
            System.err.println(problem + " Nothing was created.");
            return;
        }
        String hash = createHash(password);
        clear(password, confirm);
        System.out.println(hash);
    }

    private static String findProblem(char[] password, char[] confirm) {
        if (password == null || confirm == null) {
            return "Input was cancelled.";
        }
        if (!Arrays.equals(password, confirm)) {
            return "Passwords do not match.";
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.";
        }
        return null;
    }

    private static String createHash(char[] password) {
        PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();
        return encoder.encode(CharBuffer.wrap(password));
    }

    private static void clear(char[] password, char[] confirm) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
        if (confirm != null) {
            Arrays.fill(confirm, '\0');
        }
    }

}
