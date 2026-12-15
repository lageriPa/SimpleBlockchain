package simpleblockchain;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

public record Block(String hash, String previousHash, String data, long timeStamp, long nonce, int difficulty) {
    private static MessageDigest sha256() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static byte[] digest(MessageDigest md, String previous, String data, long stamp, long nonce, int difficulty) {
        String input = previous + "|" + stamp + "|" + difficulty + "|" + nonce + "|" + data;
        return md.digest(input.getBytes(StandardCharsets.UTF_8));
    }
    public static Block mine(String previous, String data, int difficulty) {
        if (difficulty < 1 || difficulty > 6) throw new IllegalArgumentException("Сложность вне диапазона");
        MessageDigest md = sha256();
        long stamp = System.currentTimeMillis();
        for (long nonce = 0; ; nonce++) {
            byte[] bytes = digest(md, previous, data, stamp, nonce, difficulty);
            boolean valid = true;
            for (int i = 0; i < difficulty; i++) {
                int nibble = (i % 2 == 0 ? bytes[i / 2] >> 4 : bytes[i / 2]) & 15;
                if (nibble != 0) { valid = false; break; }
            }
            if (valid) return new Block(HexFormat.of().formatHex(bytes), previous, data, stamp, nonce, difficulty);
        }
    }
    public Block edit(String value) { return new Block(hash, previousHash, value, timeStamp, nonce, difficulty); }
    public static int firstInvalid(List<Block> chain) {
        String previous = "0";
        for (int i = 0; i < chain.size(); i++) {
            Block b = chain.get(i);
            String actual = HexFormat.of().formatHex(digest(sha256(), b.previousHash, b.data, b.timeStamp, b.nonce, b.difficulty));
            if (!previous.equals(b.previousHash) || !actual.equals(b.hash) || b.difficulty < 1 || b.difficulty > 6
                    || !actual.startsWith("0".repeat(b.difficulty))) return i;
            previous = b.hash;
        }
        return chain.isEmpty() ? 0 : -1;
    }
}
