package simpleblockchain;

import java.util.*;
import java.util.regex.*;

final class ChainJson {
    private static final String STRING = "\"(?:[^\"\\\\\\x00-\\x1f]|\\\\(?:[\"\\\\/bfnrt]|u[0-9a-fA-F]{4}))*\"";
    private static final Pattern TOKEN = Pattern.compile("\\s*(" + STRING + "|-?(?:0|[1-9][0-9]*)|[\\[\\]{},:])");
    private final List<String> tokens = new ArrayList<>();
    private int pos;
    private ChainJson(String text) {
        Matcher m = TOKEN.matcher(text.strip());
        int offset = 0;
        while (m.find()) {
            if (offset != m.start()) throw error();
            tokens.add(m.group(1));
            offset = m.end();
        }
        if (offset != text.strip().length()) throw error();
    }
    private static IllegalArgumentException error() { return new IllegalArgumentException("Некорректная структура JSON"); }
    private String next() { if (pos == tokens.size()) throw error(); return tokens.get(pos++); }
    private boolean take(String token) {
        if (pos < tokens.size() && tokens.get(pos).equals(token)) { pos++; return true; }
        return false;
    }
    private void expect(String token) { if (!take(token)) throw error(); }
    private static String unpack(String s) {
        if (s == null || !s.startsWith("\"")) throw error();
        StringBuilder out = new StringBuilder();
        for (int i = 1; i < s.length()-1; i++) {
            char c = s.charAt(i);
            if (c == '\\') {
                c = s.charAt(++i);
                if (c == 'u') { c = (char)Integer.parseInt(s.substring(i+1,i+5),16); i += 4; }
                else {
                    int index = "bfnrt".indexOf(c);
                    if (index >= 0) c = "\b\f\n\r\t".charAt(index);
                }
            }
            out.append(c);
        }
        return out.toString();
    }
    private static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c < 32) out.append(String.format("\\u%04x", (int)c));
            else { if (c == '"' || c == '\\') out.append('\\'); out.append(c); }
        }
        return out.append('"').toString();
    }
    static String encode(List<Block> chain) {
        StringJoiner rows = new StringJoiner(",\n", "[\n", "\n]");
        for (Block b : chain) rows.add("  {\n    \"hash\": " + quote(b.hash()) + ",\n    \"previousHash\": " + quote(b.previousHash())
                + ",\n    \"data\": " + quote(b.data()) + ",\n    \"timeStamp\": " + b.timeStamp() + ",\n    \"nonce\": " + b.nonce()
                + ",\n    \"difficulty\": " + b.difficulty() + "\n  }");
        return rows.toString();
    }
    private Block block() {
        expect("{");
        Map<String,String> values = new HashMap<>();
        do {
            String key = unpack(next());
            expect(":");
            if (values.put(key, next()) != null) throw error();
        } while (take(","));
        expect("}");
        return new Block(unpack(values.get("hash")), unpack(values.get("previousHash")), unpack(values.get("data")),
                Long.parseLong(values.get("timeStamp")), Long.parseLong(values.get("nonce")), Integer.parseInt(values.get("difficulty")));
    }
    static List<Block> decode(String text) {
        ChainJson parser = new ChainJson(text);
        List<Block> chain = new ArrayList<>();
        parser.expect("[");
        do { chain.add(parser.block()); } while (parser.take(","));
        parser.expect("]");
        if (parser.pos != parser.tokens.size()) throw error();
        return chain;
    }
}
