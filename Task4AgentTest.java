import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Agent-generated JUnit 5 suite for ToolBox.
 */
public class Task4AgentTest {

    @Test
    void isEmptyAndBlank() {
        assertTrue(ToolBox.isEmpty(null));
        assertTrue(ToolBox.isEmpty(""));
        assertTrue(ToolBox.isEmpty(new StringBuilder()));
        assertFalse(ToolBox.isEmpty(" "));
        assertFalse(ToolBox.isEmpty("a"));

        assertTrue(ToolBox.isBlank(null));
        assertTrue(ToolBox.isBlank(""));
        assertTrue(ToolBox.isBlank(" \t\r\n"));
        assertFalse(ToolBox.isBlank(" a "));
        assertFalse(ToolBox.isBlank("\u00A0"));
    }

    @Test
    void sequenceEquality() {
        assertTrue(ToolBox.equals(null, null));
        assertTrue(ToolBox.equals("abc", "abc"));
        assertTrue(ToolBox.equals(new StringBuilder("ab"), "ab"));
        assertFalse(ToolBox.equals(null, "a"));
        assertFalse(ToolBox.equals("a", null));
        assertFalse(ToolBox.equals("abc", "abd"));
        assertFalse(ToolBox.equals("abc", "ab"));
    }

    @Test
    void equalsIgnoreCaseHandlesNulls() {
        assertTrue(ToolBox.equalsIgnoreCase(null, null));
        assertFalse(ToolBox.equalsIgnoreCase(null, "a"));
        assertFalse(ToolBox.equalsIgnoreCase("a", null));
        assertTrue(ToolBox.equalsIgnoreCase("ABC", "abc"));
        assertFalse(ToolBox.equalsIgnoreCase("abc", "abd"));
    }

    @Test
    void regionMatching() {
        assertTrue(ToolBox.regionMatches("Hello", true, 1, "eLLo", 0, 4));
        assertFalse(ToolBox.regionMatches("Hello", false, 1, "eLLo", 0, 4));
        assertTrue(ToolBox.regionMatches("Hello", false, 1, "ello", 0, 4));
        assertFalse(ToolBox.regionMatches(null, false, 0, "x", 0, 1));
        assertFalse(ToolBox.regionMatches("abc", false, -1, "abc", 0, 1));
        assertFalse(ToolBox.regionMatches("abc", false, 0, "abc", 0, -1));
        assertTrue(ToolBox.regionMatches("abc", false, 3, "abc", 3, 0));
        assertFalse(ToolBox.regionMatches("abc", false, 4, "abc", 0, 0));
    }

    @Test
    void regionMatchesExtraInvalidInputs() {
        assertFalse(ToolBox.regionMatches("abc", true, 0, null, 0, 1));
        assertFalse(ToolBox.regionMatches("abc", false, 0, "abc", -1, 1));
        assertTrue(ToolBox.regionMatches("aBc", true, 0, "AbC", 0, 3));
        assertFalse(ToolBox.regionMatches("aBc", false, 0, "AbC", 0, 3));
    }

    @Test
    void numericCharacterChecks() {
        assertFalse(ToolBox.isNumeric(null));
        assertFalse(ToolBox.isNumeric(""));
        assertTrue(ToolBox.isNumeric("0123"));
        assertFalse(ToolBox.isNumeric("12.3"));
        assertFalse(ToolBox.isNumeric("-12"));
        assertFalse(ToolBox.isNumeric("12 "));
    }

    @Test
    void numberSyntax() {
        assertTrue(ToolBox.isNumber("0"));
        assertTrue(ToolBox.isNumber("-1.5e3"));
        assertTrue(ToolBox.isNumber("0x1F"));
        assertTrue(ToolBox.isNumber("0x1fL"));
        assertTrue(ToolBox.isNumber("1L"));
        assertTrue(ToolBox.isNumber("1F"));
        assertTrue(ToolBox.isNumber(".5"));
        assertTrue(ToolBox.isNumber("5."));
        assertTrue(ToolBox.isNumber("1e+3"));
        assertFalse(ToolBox.isNumber("1.5L"));
        assertFalse(ToolBox.isNumber("1e3L"));
        assertFalse(ToolBox.isNumber("1e"));
        assertFalse(ToolBox.isNumber("0x"));
        assertFalse(ToolBox.isNumber("+"));
        assertFalse(ToolBox.isNumber(""));
        assertFalse(ToolBox.isNumber(null));
        assertFalse(ToolBox.isNumber("1..2"));
        assertFalse(ToolBox.isNumber("abc"));
    }

    @Test
    void numberSyntaxSignedHexAndSuffixes() {
        assertTrue(ToolBox.isNumber("+0x1F"));
        assertTrue(ToolBox.isNumber("-0xffL"));
        assertTrue(ToolBox.isNumber("0X0"));
        assertFalse(ToolBox.isNumber("+0x"));
        assertFalse(ToolBox.isNumber("0x1G"));
        assertFalse(ToolBox.isNumber("0x1LG"));
        assertTrue(ToolBox.isNumber("1E-3"));
        assertFalse(ToolBox.isNumber("1e5e5"));
        assertFalse(ToolBox.isNumber(".e5"));
        assertFalse(ToolBox.isNumber("1e+"));
        assertTrue(ToolBox.isNumber("1d"));
        assertTrue(ToolBox.isNumber("1D"));
        assertTrue(ToolBox.isNumber("1f"));
        assertTrue(ToolBox.isNumber("1l"));
        assertTrue(ToolBox.isNumber(".5d"));
        assertTrue(ToolBox.isNumber("1.5d"));
        assertTrue(ToolBox.isNumber("1e3D"));
        assertFalse(ToolBox.isNumber("1x"));
    }

    @Test
    void lowerHashCodeFoldsAscii() {
        String nonAscii = "\u00C9";
        assertEquals(0, ToolBox.lowerHashCode(null));
        assertEquals(0, ToolBox.lowerHashCode(""));
        assertEquals("ab".hashCode(), ToolBox.lowerHashCode("AB"));
        assertEquals("mixedcase1".hashCode(), ToolBox.lowerHashCode("MIXEDCASE1"));
        assertEquals(nonAscii.hashCode(), ToolBox.lowerHashCode(nonAscii));
    }

    @Test
    void removeNameQuotesCases() {
        assertNull(ToolBox.removeNameQuotes(null));
        assertEquals("", ToolBox.removeNameQuotes(""));
        assertEquals("x", ToolBox.removeNameQuotes("x"));
        assertEquals("x", ToolBox.removeNameQuotes("`x`"));
        assertEquals("x", ToolBox.removeNameQuotes("'x'"));
        assertEquals("x", ToolBox.removeNameQuotes("\"x\""));
        assertEquals("`x", ToolBox.removeNameQuotes("`x"));
        assertEquals("`x'", ToolBox.removeNameQuotes("`x'"));
    }

    @Test
    void removeNameQuotesEqualNonQuoteEdges() {
        assertEquals("aa", ToolBox.removeNameQuotes("aa"));
        assertEquals("[x]", ToolBox.removeNameQuotes("[x]"));
    }

    @Test
    void replaceAllOccurrences() {
        assertEquals("a-b-c", ToolBox.replaceAll("a.b.c", ".", "-"));
        assertEquals("xxx", ToolBox.replaceAll("aaa", "a", "x"));
        assertEquals("--", ToolBox.replaceAll("aa", "a", "-"));
        assertEquals("abc", ToolBox.replaceAll("abc", "z", "y"));
        assertNull(ToolBox.replaceAll(null, "a", "b"));
        assertEquals("abc", ToolBox.replaceAll("abc", "", "b"));
        assertEquals("abc", ToolBox.replaceAll("abc", "a", null));
        assertEquals("abc", ToolBox.replaceAll("abc", null, "b"));
    }

    @Test
    void substringBetweenMarkers() {
        assertEquals("b", ToolBox.substringBetween("<a>b</a>", "<a>", "</a>", false));
        assertEquals("abc", ToolBox.substringBetween("abc", null, null, false));
        assertEquals("x", ToolBox.substringBetween("k=x;y", "k=", ";", false));
        assertEquals("x</i>y", ToolBox.substringBetween("<i>x</i>y</i>", "<i>", "</i>", true));
        assertEquals("x", ToolBox.substringBetween("<i>x</i>y</i>", "<i>", "</i>", false));
        assertEquals("", ToolBox.substringBetween("abc", null, "a", false));
        assertNull(ToolBox.substringBetween(null, null, null, false));
        assertNull(ToolBox.substringBetween("abc", "z", null, false));
        assertNull(ToolBox.substringBetween("abc", "c", "a", false));
    }

    @Test
    void fuzzyMatchSubsequence() {
        assertTrue(ToolBox.fuzzyMatch("Hello World", "hlw"));
        assertTrue(ToolBox.fuzzyMatch("abc", ""));
        assertTrue(ToolBox.fuzzyMatch("", ""));
        assertTrue(ToolBox.fuzzyMatch("aXbXc", "abc"));
        assertFalse(ToolBox.fuzzyMatch("abc", "abcd"));
        assertFalse(ToolBox.fuzzyMatch("abc", "d"));
        assertFalse(ToolBox.fuzzyMatch("aXbX", "abc"));
        assertFalse(ToolBox.fuzzyMatch(null, "a"));
        assertFalse(ToolBox.fuzzyMatch("abc", null));
    }

    @Test
    void simpleNameExtraction() {
        assertNull(ToolBox.getSimpleName(null));
        assertEquals("", ToolBox.getSimpleName(""));
        assertEquals("Foo", ToolBox.getSimpleName("Foo"));
        assertEquals("Foo", ToolBox.getSimpleName("a.b.Foo"));
        assertEquals("Inner", ToolBox.getSimpleName("a.b.Outer$Inner"));
    }

    @Test
    void appendQueryArgumentHandling() {
        assertEquals("http://x?a=1", ToolBox.appendQueryArgument("http://x", "a=1"));
        assertEquals("http://x?a=1&b=2", ToolBox.appendQueryArgument("http://x?a=1", "&b=2"));
        assertEquals("http://x?a=1", ToolBox.appendQueryArgument("http://x?", "a=1"));
        assertEquals("http://x?a=1&b=2#f", ToolBox.appendQueryArgument("http://x?a=1#f", "?b=2"));
        assertEquals("http://x", ToolBox.appendQueryArgument("http://x", "?"));
        assertEquals("http://x", ToolBox.appendQueryArgument("http://x", "&"));
        assertEquals("http://x", ToolBox.appendQueryArgument("http://x", ""));
        assertEquals("http://x", ToolBox.appendQueryArgument("http://x", null));
        assertNull(ToolBox.appendQueryArgument(null, "a=1"));
    }

    @Test
    void appendQueryArgumentTrailingSeparators() {
        assertEquals("http://x?a=1&b=2", ToolBox.appendQueryArgument("http://x?a=1&", "b=2"));
        assertEquals("http://x?b=2", ToolBox.appendQueryArgument("http://x?", "?b=2"));
        assertEquals("http://x?a=1&b=2#f", ToolBox.appendQueryArgument("http://x?a=1&#f", "b=2"));
    }

    @Test
    void grepLinesFiltering() {
        assertEquals(List.of("B"), ToolBox.grepLines("a\nB\nc", "b", true));
        assertEquals(List.of("a"), ToolBox.grepLines("a\nB\nc", "a", false));
        assertEquals(List.of(), ToolBox.grepLines("a\nb", "z", false));
        assertEquals(List.of(), ToolBox.grepLines(null, "a", false));
        assertEquals(List.of(), ToolBox.grepLines("a", null, false));
        assertEquals(List.of("a", "", "b"), ToolBox.grepLines("a\n\nb", "", false));
        assertEquals(List.of("x", "y"), ToolBox.grepLines("x\r\ny", "", false));
        List<String> mutable = ToolBox.grepLines("a", "a", false);
        mutable.add("b");
        assertEquals(2, mutable.size());
    }

    @Test
    void valueAfterKeyExtraction() {
        assertEquals("alice", ToolBox.valueAfterKey("user=alice;pass=bob", "user=", ";"));
        assertEquals("alice;pass=bob", ToolBox.valueAfterKey("user=alice;pass=bob", "user=", null));
        assertEquals("alice", ToolBox.valueAfterKey("user=alice", "user=", ";"));
        assertEquals("", ToolBox.valueAfterKey("user=alice", "id=", ";"));
        assertEquals("", ToolBox.valueAfterKey(null, "a", ";"));
        assertEquals("", ToolBox.valueAfterKey("abc", null, ";"));
    }

    @Test
    void normalizeWhitespaceText() {
        assertNull(ToolBox.normalizeWhitespace(null));
        assertEquals("", ToolBox.normalizeWhitespace(""));
        assertEquals("", ToolBox.normalizeWhitespace(" \t\r\n"));
        assertEquals("a b", ToolBox.normalizeWhitespace("  a   b  "));
        assertEquals("a b c", ToolBox.normalizeWhitespace("a\tb\nc"));
    }

    @Test
    void repeatValue() {
        assertNull(ToolBox.repeat(null, 3, "-"));
        assertEquals("", ToolBox.repeat("a", 0, "-"));
        assertEquals("", ToolBox.repeat("a", -2, "-"));
        assertEquals("a", ToolBox.repeat("a", 1, "-"));
        assertEquals("ab-ab-ab", ToolBox.repeat("ab", 3, "-"));
        assertEquals("aaa", ToolBox.repeat("a", 3, null));
    }

    @Test
    void parseIntegerValues() {
        assertEquals(42, ToolBox.parseInteger(" 42 ", 0).intValue());
        assertEquals(31, ToolBox.parseInteger("0x1F", 0).intValue());
        assertEquals(16, ToolBox.parseInteger("#10", 0).intValue());
        assertEquals(8, ToolBox.parseInteger("010", 0).intValue());
        assertEquals(-5, ToolBox.parseInteger("-5", 0).intValue());
        assertEquals(7, ToolBox.parseInteger("abc", 7).intValue());
        assertEquals(7, ToolBox.parseInteger("", 7).intValue());
        assertEquals(7, ToolBox.parseInteger("   ", 7).intValue());
        assertNull(ToolBox.parseInteger(null, null));
        assertNull(ToolBox.parseInteger("0xZZ", null));
    }

    @Test
    void parseBooleanValues() {
        assertEquals(Boolean.TRUE, ToolBox.parseBoolean(" YES ", null));
        assertEquals(Boolean.TRUE, ToolBox.parseBoolean("on", null));
        assertEquals(Boolean.TRUE, ToolBox.parseBoolean("1", null));
        assertEquals(Boolean.FALSE, ToolBox.parseBoolean("Off", null));
        assertEquals(Boolean.FALSE, ToolBox.parseBoolean("no", null));
        assertEquals(Boolean.FALSE, ToolBox.parseBoolean("0", null));
        assertEquals(Boolean.TRUE, ToolBox.parseBoolean("maybe", Boolean.TRUE));
        assertNull(ToolBox.parseBoolean(null, null));
    }

    @Test
    void parseIpv4AddressCases() {
        assertEquals(0x01020304, ToolBox.parseIpv4Address("1.2.3.4"));
        assertEquals(0x01020304, ToolBox.parseIpv4Address(" 1.2.3.4 "));
        assertEquals(0x00000000, ToolBox.parseIpv4Address("0.0.0.0"));
        assertEquals(0x7f000001, ToolBox.parseIpv4Address("127.0.0.1"));
        assertEquals(0xC0A80001, ToolBox.parseIpv4Address("192.168.0.1"));

        assertEquals(-1, ToolBox.parseIpv4Address(null));
        assertEquals(-1, ToolBox.parseIpv4Address(""));
        assertEquals(-1, ToolBox.parseIpv4Address("   "));
        assertEquals(-1, ToolBox.parseIpv4Address("1.2.3"));
        assertEquals(-1, ToolBox.parseIpv4Address("1.2.3.4.5"));
        assertEquals(-1, ToolBox.parseIpv4Address("1.2.3.256"));
        assertEquals(-1, ToolBox.parseIpv4Address("1.2.3.01"));
        assertEquals(-1, ToolBox.parseIpv4Address("1.2.3.a"));
        assertEquals(-1, ToolBox.parseIpv4Address("1..3.4"));
    }

    @Test
    void versionToLongPacking() {
        assertEquals(0L, ToolBox.versionToLong(null));
        assertEquals(0L, ToolBox.versionToLong("abc"));
        assertEquals(1L, ToolBox.versionToLong("1"));
        assertEquals(1002003L, ToolBox.versionToLong("1.2.3"));
        assertEquals(2013004L, ToolBox.versionToLong("release-2.13.4"));
        assertEquals(1999L, ToolBox.versionToLong("1.1000"));
        assertEquals(1002003004L, ToolBox.versionToLong("1.2.3.4.5"));
    }

    @Test
    void versionToLongTrailingAndEmptyComponents() {
        assertEquals(1L, ToolBox.versionToLong("1."));
        assertEquals(1L, ToolBox.versionToLong("1.x"));
        assertEquals(0L, ToolBox.versionToLong("a"));
        assertEquals(1000002L, ToolBox.versionToLong("1..2"));
        assertEquals(0L, ToolBox.versionToLong("0"));
        assertEquals(1999L, ToolBox.versionToLong("1.99999999999"));
    }

    @Test
    void parseQueryDecoding() {
        Map<String, List<String>> query = ToolBox.parseQuery("?a=1&b=2;c=hello+world");
        assertEquals(List.of("1"), query.get("a"));
        assertEquals(List.of("2"), query.get("b"));
        assertEquals(List.of("hello world"), query.get("c"));
        assertEquals(3, query.size());

        assertEquals(List.of("1", "2"), ToolBox.parseQuery("a=1&a=2").get("a"));
        assertEquals(List.of("AB"), ToolBox.parseQuery("k=%41%42").get("k"));
        assertEquals(List.of(""), ToolBox.parseQuery("flag").get("flag"));
        assertEquals(List.of(""), ToolBox.parseQuery("a=").get("a"));

        assertTrue(ToolBox.parseQuery(null).isEmpty());
        assertTrue(ToolBox.parseQuery("").isEmpty());
        assertTrue(ToolBox.parseQuery("a=%ZZ").isEmpty());
        assertTrue(ToolBox.parseQuery("a=%4").isEmpty());
        assertTrue(ToolBox.parseQuery("=v").isEmpty());
        assertTrue(ToolBox.parseQuery("&&;").isEmpty());
    }

    @Test
    void parseQuerySeparatorEdges() {
        assertTrue(ToolBox.parseQuery("?").isEmpty());
        assertEquals(List.of("1"), ToolBox.parseQuery("&a=1").get("a"));
        assertEquals(List.of("1"), ToolBox.parseQuery("a=1&").get("a"));
        assertEquals(List.of("1"), ToolBox.parseQuery(";a=1;").get("a"));
    }

    @Test
    void unescapeUnicodeShortForms() {
        assertNull(ToolBox.unescapeUnicode(null));
        assertEquals("plain", ToolBox.unescapeUnicode("plain"));
        assertEquals("\b\f\n\r\t", ToolBox.unescapeUnicode("\\b\\f\\n\\r\\t"));
        assertEquals("a\\b'c\"d", ToolBox.unescapeUnicode("a\\\\b\\'c\\\"d"));
        assertEquals("A", ToolBox.unescapeUnicode("\\u0041"));
        assertEquals("\u0000", ToolBox.unescapeUnicode("\\u0000"));
    }

    @Test
    void unescapeUnicodeCodePointsAndErrors() {
        assertEquals("\uD83D\uDE00", ToolBox.unescapeUnicode("\\uD83D\\uDE00"));
        assertEquals("\uD83D\uDE00", ToolBox.unescapeUnicode("\\U0001F600"));

        assertNull(ToolBox.unescapeUnicode("abc\\"));
        assertNull(ToolBox.unescapeUnicode("\\q"));
        assertNull(ToolBox.unescapeUnicode("\\u12"));
        assertNull(ToolBox.unescapeUnicode("\\uZZZZ"));
        assertNull(ToolBox.unescapeUnicode("\\uD83D"));
        assertNull(ToolBox.unescapeUnicode("\\uD83D\\u0041"));
        assertNull(ToolBox.unescapeUnicode("\\uDE00"));
        assertNull(ToolBox.unescapeUnicode("\\U0001F60"));
        assertNull(ToolBox.unescapeUnicode("\\U00110000"));
    }

    @Test
    void unescapeUnicodeSurrogateAndCodePointGuards() {
        assertNull(ToolBox.unescapeUnicode("\\uD83Dx0041"));
        assertNull(ToolBox.unescapeUnicode("\\uD83D\\x0041"));
        assertNull(ToolBox.unescapeUnicode("\\uD83D\\uD"));
        assertNull(ToolBox.unescapeUnicode("\\uD83D\\uZZZZ"));
        assertNull(ToolBox.unescapeUnicode("\\UZZZZZZZZ"));
        assertEquals("A", ToolBox.unescapeUnicode("\\U00000041"));
    }

    @Test
    void splitEscapedFields() {
        assertEquals(List.of("a", "b", "c"), ToolBox.splitEscaped("a,b,c", ',', '\\'));
        assertEquals(List.of("a,b", "c"), ToolBox.splitEscaped("\"a,b\",c", ',', '\\'));
        assertEquals(List.of("a,b"), ToolBox.splitEscaped("a\\,b", ',', '\\'));
        assertEquals(List.of(""), ToolBox.splitEscaped("", ',', '\\'));
        assertEquals(List.of("a", ""), ToolBox.splitEscaped("a,", ',', '\\'));

        assertNull(ToolBox.splitEscaped(null, ',', '\\'));
        assertNull(ToolBox.splitEscaped("\"a,b", ',', '\\'));
        assertNull(ToolBox.splitEscaped("a\\", ',', '\\'));
    }

    @Test
    void base64EncodingAndDecoding() {
        byte[] highBytes = {(byte) 0xFB, (byte) 0xFF};
        assertNull(ToolBox.base64Encode(null, false, false));
        assertEquals("YWJj", ToolBox.base64Encode("abc".getBytes(StandardCharsets.UTF_8), false, false));
        assertEquals("YQ==", ToolBox.base64Encode("a".getBytes(StandardCharsets.UTF_8), false, false));
        assertEquals("YQ", ToolBox.base64Encode("a".getBytes(StandardCharsets.UTF_8), false, true));
        assertEquals("+/8=", ToolBox.base64Encode(highBytes, false, false));
        assertEquals("-_8=", ToolBox.base64Encode(highBytes, true, false));
        assertEquals("-_8", ToolBox.base64Encode(highBytes, true, true));

        assertNull(ToolBox.base64Decode(null, false));
        assertArrayEquals("abc".getBytes(StandardCharsets.UTF_8), ToolBox.base64Decode("YWJj", false));
        assertArrayEquals(highBytes, ToolBox.base64Decode("-_8=", true));
        assertNull(ToolBox.base64Decode("not base64!", false));
    }

    @Test
    void gzipRoundTrip() throws IOException {
        assertNull(ToolBox.gzip(null));
        assertNull(ToolBox.gunzip(null));
        byte[] data = "hello hello hello".getBytes(StandardCharsets.UTF_8);
        byte[] compressed = ToolBox.gzip(data);
        assertTrue(compressed.length > 0);
        assertArrayEquals(data, ToolBox.gunzip(compressed));
        assertArrayEquals(new byte[0], ToolBox.gunzip(ToolBox.gzip(new byte[0])));
        assertThrows(IOException.class, () -> ToolBox.gunzip(new byte[] {1, 2, 3}));
    }

    @Test
    void messageDigests() {
        assertNull(ToolBox.md5Hex(null));
        assertNull(ToolBox.sha256Hex(null));
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", ToolBox.md5Hex(""));
        assertEquals("900150983cd24fb0d6963f7d28e17f72", ToolBox.md5Hex("abc"));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                ToolBox.sha256Hex("abc"));
    }

    @Test
    void hmacSha1HexOutput() {
        assertNull(ToolBox.hmacSha1Hex(null, "m"));
        assertNull(ToolBox.hmacSha1Hex("k", null));
        assertEquals("DE7C9B85B8B78AA6BC8A7A36F70A90701C9DB4D9",
                ToolBox.hmacSha1Hex("key", "The quick brown fox jumps over the lazy dog"));
        assertEquals(40, ToolBox.hmacSha1Hex("k", "").length());
    }

    @Test
    void parseCookieHeaderPairs() {
        Map<String, String> cookies = ToolBox.parseCookieHeader("a=1; b=2");
        assertEquals("1", cookies.get("a"));
        assertEquals("2", cookies.get("b"));
        assertEquals(2, cookies.size());

        assertEquals("x;y", ToolBox.parseCookieHeader("a=\"x;y\"; b=2").get("a"));
        assertEquals("2", ToolBox.parseCookieHeader("a=1; a=2").get("a"));
        assertEquals("5", ToolBox.parseCookieHeader("  a = 5  ").get("a"));

        assertTrue(ToolBox.parseCookieHeader(null).isEmpty());
        assertTrue(ToolBox.parseCookieHeader("   ").isEmpty());
        assertTrue(ToolBox.parseCookieHeader("noequals").isEmpty());
        assertTrue(ToolBox.parseCookieHeader("=x").isEmpty());
        assertTrue(ToolBox.parseCookieHeader("a=\"x").isEmpty());
    }

    @Test
    void parseCookieQuotedValueBranches() {
        assertEquals("x", ToolBox.parseCookieHeader("a=\\\"x\\\"").get("a"));
        assertTrue(ToolBox.parseCookieHeader("a=x\\\"y").isEmpty());
        assertEquals("1", ToolBox.parseCookieHeader("  =x; a=1").get("a"));
    }

    @Test
    void fnvHashes() {
        assertEquals(0L, ToolBox.fnv64(null));
        assertEquals(0L, ToolBox.fnv64Lower(null));
        assertEquals(0xcbf29ce484222325L, ToolBox.fnv64(""));
        assertEquals(0xcbf29ce484222325L, ToolBox.fnv64Lower("- _"));
        assertEquals(ToolBox.fnv64("a"), ToolBox.fnv64Lower("A"));
        assertEquals(ToolBox.fnv64("a"), ToolBox.fnv64Lower(" A -_"));
    }

    @Test
    void fnvLowerFoldsOnlyUppercase() {
        assertEquals(ToolBox.fnv64("abc"), ToolBox.fnv64Lower("abc"));
        assertEquals(ToolBox.fnv64("abc"), ToolBox.fnv64Lower("ABC"));
        assertNotEquals(ToolBox.fnv64("abc"), ToolBox.fnv64("abd"));
    }

    @Test
    void murmurHashDeterminism() {
        assertEquals(0L, ToolBox.murmurHash64(null, 1));
        assertEquals(0L, ToolBox.murmurHash64(new byte[0], 0));
        byte[] data = "The quick brown fox".getBytes(StandardCharsets.UTF_8);
        assertEquals(ToolBox.murmurHash64(data, 7), ToolBox.murmurHash64(data, 7));
        assertNotEquals(ToolBox.murmurHash64(data, 1), ToolBox.murmurHash64(data, 2));
        for (int length = 0; length <= 7; length++) {
            byte[] chunk = new byte[length];
            Arrays.fill(chunk, (byte) length);
            assertEquals(ToolBox.murmurHash64(chunk, 3), ToolBox.murmurHash64(chunk, 3));
        }
    }

    @Test
    void decodeVarIntValuesAndErrors() {
        assertEquals(1, ToolBox.decodeVarInt(new byte[] {0x02}, 0, -1));
        assertEquals(-1, ToolBox.decodeVarInt(new byte[] {0x01}, 0, -1));
        assertEquals(0, ToolBox.decodeVarInt(new byte[] {0x00}, 0, -1));
        assertEquals(300, ToolBox.decodeVarInt(new byte[] {(byte) 0xD8, 0x04}, 0, -1));
        assertEquals(300, ToolBox.decodeVarInt(new byte[] {(byte) 0xFF, (byte) 0xD8, 0x04}, 1, -1));

        assertEquals(-1, ToolBox.decodeVarInt(null, 0, -1));
        assertEquals(-1, ToolBox.decodeVarInt(new byte[] {1}, -1, -1));
        assertEquals(-1, ToolBox.decodeVarInt(new byte[] {1}, 1, -1));
        assertEquals(-1, ToolBox.decodeVarInt(new byte[] {(byte) 0x80}, 0, -1));
        assertEquals(-1,
                ToolBox.decodeVarInt(new byte[] {(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, 0x10}, 0, -1));
    }

    @Test
    void decodeVarIntFiveByteValue() {
        assertEquals(536870912,
                ToolBox.decodeVarInt(new byte[] {(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, 0x04}, 0, -1));
        assertEquals(-1,
                ToolBox.decodeVarInt(new byte[] {(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80}, 0, -1));
    }

    @Test
    void bigEndianIntReads() {
        byte[] buffer = {0x01, 0x02, 0x03, 0x04, 0x05};
        assertEquals(0x01020304, ToolBox.getIntBE(buffer, 0, -1));
        assertEquals(0x02030405, ToolBox.getIntBE(buffer, 1, -1));
        assertEquals(-1, ToolBox.getIntBE(buffer, 2, -1));
        assertEquals(-1, ToolBox.getIntBE(buffer, -1, -1));
        assertEquals(-1, ToolBox.getIntBE(null, 0, -1));
    }

    @Test
    void topKFrequentRanking() {
        assertArrayEquals(new int[] {1, 2}, ToolBox.topKFrequent(new int[] {1, 1, 2, 2, 3}, 2));
        assertArrayEquals(new int[] {3, 4}, ToolBox.topKFrequent(new int[] {5, 5, 4, 4, 3, 3, 2, 1}, 2));
        assertArrayEquals(new int[] {1, 2, 3}, ToolBox.topKFrequent(new int[] {1, 1, 2, 3}, 10));
        assertArrayEquals(new int[] {1}, ToolBox.topKFrequent(new int[] {1}, 1));
        assertEquals(0, ToolBox.topKFrequent(null, 1).length);
        assertEquals(0, ToolBox.topKFrequent(new int[0], 1).length);
        assertEquals(0, ToolBox.topKFrequent(new int[] {1}, 0).length);
    }

    @Test
    void editDistanceValues() {
        assertEquals(3, ToolBox.editDistance("kitten", "sitting", 5));
        assertEquals(0, ToolBox.editDistance(null, null, 0));
        assertEquals(3, ToolBox.editDistance(null, "abc", 5));
        assertEquals(0, ToolBox.editDistance("abc", "abc", 0));
        assertEquals(1, ToolBox.editDistance("abc", "adc", 2));
        assertEquals(3, ToolBox.editDistance("kitten", "sitting", Integer.MAX_VALUE));
        assertEquals(0, ToolBox.editDistance("", "", Integer.MAX_VALUE));
    }

    @Test
    void editDistanceBounds() {
        assertThrows(IllegalArgumentException.class, () -> ToolBox.editDistance("a", "b", -1));
        assertEquals(3, ToolBox.editDistance("abc", "abcdef", 2));
        assertEquals(2, ToolBox.editDistance("ab", "xyz", 1));
        assertEquals(1, ToolBox.editDistance("abc", "abd", 1));
        assertEquals(9, ToolBox.editDistance("a", "abcdefghij", Integer.MAX_VALUE));
        assertEquals(9, ToolBox.editDistance("abcdefghij", "a", Integer.MAX_VALUE));
    }

    @Test
    void escapeJsonText() {
        assertNull(ToolBox.escapeJson(null));
        assertEquals("", ToolBox.escapeJson(""));
        assertEquals("plain text", ToolBox.escapeJson("plain text"));
        assertEquals("a\\\"b", ToolBox.escapeJson("a\"b"));
        assertEquals("a\\\\b", ToolBox.escapeJson("a\\b"));
        assertEquals("\\b\\f\\n\\r\\t", ToolBox.escapeJson("\b\f\n\r\t"));
        assertEquals("\\u0001\\u001F", ToolBox.escapeJson("\u0001\u001F"));
    }

    @Test
    void unescapeJsonTextAndErrors() {
        assertNull(ToolBox.unescapeJson(null));
        assertEquals("", ToolBox.unescapeJson(""));
        assertEquals("\"\\/", ToolBox.unescapeJson("\\\"\\\\\\/"));
        assertEquals("\b\f\n\r\t", ToolBox.unescapeJson("\\b\\f\\n\\r\\t"));
        assertEquals("A", ToolBox.unescapeJson("\\u0041"));
        assertEquals("x/y", ToolBox.unescapeJson("x/y"));

        assertNull(ToolBox.unescapeJson("abc\\"));
        assertNull(ToolBox.unescapeJson("\\x"));
        assertNull(ToolBox.unescapeJson("\\u12"));
        assertNull(ToolBox.unescapeJson("\\uZZZZ"));
        assertNull(ToolBox.unescapeJson("a\u0001b"));
    }

    @Test
    void countUtf8BytesValues() {
        assertEquals(-1, ToolBox.countUtf8Bytes(null));
        assertEquals(0, ToolBox.countUtf8Bytes(""));
        assertEquals(3, ToolBox.countUtf8Bytes("abc"));
        assertEquals(2, ToolBox.countUtf8Bytes("\u00e9"));
        assertEquals(3, ToolBox.countUtf8Bytes("\u20ac"));
        assertEquals(4, ToolBox.countUtf8Bytes("\uD83D\uDE00"));
        assertEquals(1, ToolBox.countUtf8Bytes("\uD83D"));
        assertEquals(2, ToolBox.countUtf8Bytes("\uD83Da"));
        assertEquals(1, ToolBox.countUtf8Bytes("\uDE00"));
    }

    @Test
    void formatDatePatterns() {
        assertEquals("1970-01-01 00:00:00", ToolBox.formatDate(0L, null, null));
        assertEquals("1970-01-01", ToolBox.formatDate(0L, "yyyy-MM-dd", "UTC"));
        assertEquals("1970", ToolBox.formatDate(0L, "yyyy", "  "));
        assertNull(ToolBox.formatDate(0L, "j", "UTC"));
    }

    @Test
    void parseDateValues() {
        assertEquals(0L, ToolBox.parseDate("1970-01-01 00:00:00", "yyyy-MM-dd HH:mm:ss", null).longValue());
        assertEquals(1577836800000L,
                ToolBox.parseDate("2020-01-01 00:00:00", "yyyy-MM-dd HH:mm:ss", "UTC").longValue());
        assertEquals(1577836800000L, ToolBox.parseDate("2020-01-01", "yyyy-MM-dd", "UTC").longValue());

        assertNull(ToolBox.parseDate(null, "yyyy", null));
        assertNull(ToolBox.parseDate("2020-01-01", null, null));
        assertNull(ToolBox.parseDate("2020-01-01", "   ", null));
        assertNull(ToolBox.parseDate("not a date", "yyyy-MM-dd", null));
    }

    @Test
    void ipv6Validation() {
        assertTrue(ToolBox.isValidIpv6("::1"));
        assertTrue(ToolBox.isValidIpv6("::"));
        assertTrue(ToolBox.isValidIpv6("2001:db8::1"));
        assertTrue(ToolBox.isValidIpv6("1:2:3:4:5:6:7:8"));
        assertTrue(ToolBox.isValidIpv6("::ffff:192.168.0.1"));
        assertTrue(ToolBox.isValidIpv6("fe80::1%eth0"));

        assertFalse(ToolBox.isValidIpv6(null));
        assertFalse(ToolBox.isValidIpv6(""));
        assertFalse(ToolBox.isValidIpv6("1:2:3:4:5:6:7"));
        assertFalse(ToolBox.isValidIpv6("1:2:3:4:5:6:7:8:9"));
        assertFalse(ToolBox.isValidIpv6("1::2::3"));
        assertFalse(ToolBox.isValidIpv6("fe80::1%"));
        assertFalse(ToolBox.isValidIpv6("fe80::1%a%b"));
        assertFalse(ToolBox.isValidIpv6("12345::"));
        assertFalse(ToolBox.isValidIpv6("::g"));
        assertFalse(ToolBox.isValidIpv6("1:2:3:4:5:6:7:8::"));
    }

    @Test
    void ipv6EmbeddedIpv4AndZoneEdges() {
        assertTrue(ToolBox.isValidIpv6("::255.255.255.255"));
        assertTrue(ToolBox.isValidIpv6("1:2:3:4:5:6:7.8.9.1"));
        assertFalse(ToolBox.isValidIpv6("1:2:3:4:5:6:7.8"));
        assertFalse(ToolBox.isValidIpv6("1.2.3.4::"));
        assertFalse(ToolBox.isValidIpv6("::1.2.3.256"));
        assertFalse(ToolBox.isValidIpv6("::1.2.3.4:5"));
        assertFalse(ToolBox.isValidIpv6("1:2:3:4:5:6:7.8:9"));
        assertFalse(ToolBox.isValidIpv6("%eth0"));
        assertFalse(ToolBox.isValidIpv6("1:::2"));
        assertFalse(ToolBox.isValidIpv6("::1:2:3:4:5:6:7:8"));
    }

    @Test
    void calendarBasics() {
        assertEquals(31, ToolBox.daysInMonth(2023, 1));
        assertEquals(29, ToolBox.daysInMonth(2024, 2));
        assertEquals(28, ToolBox.daysInMonth(1900, 2));
        assertEquals(29, ToolBox.daysInMonth(2000, 2));
        assertEquals(30, ToolBox.daysInMonth(2023, 4));
        assertEquals(-1, ToolBox.daysInMonth(2023, 0));
        assertEquals(-1, ToolBox.daysInMonth(2023, 13));

        assertTrue(ToolBox.isValidDate(2024, 2, 29));
        assertFalse(ToolBox.isValidDate(2023, 2, 29));
        assertFalse(ToolBox.isValidDate(2023, 4, 31));
        assertTrue(ToolBox.isValidDate(2023, 1, 31));
        assertFalse(ToolBox.isValidDate(2023, 1, 0));
        assertFalse(ToolBox.isValidDate(2023, 13, 1));
    }

    @Test
    void parseIsoDateTimeValues() {
        assertEquals("2020-01-02T03:04", ToolBox.parseIsoDateTime("2020-01-02 03:04"));
        assertEquals("2020-01-02T03:04:05", ToolBox.parseIsoDateTime("2020/01/02 03:04:05"));
        assertEquals("2020-01-02T03:04:05", ToolBox.parseIsoDateTime("2020-01-02T03:04:05"));
        assertEquals("2020-01-02T03:04:05.500", ToolBox.parseIsoDateTime("2020-01-02 03:04:05.5"));
        assertEquals("2020-01-02T03:04:05", ToolBox.parseIsoDateTime("2020/01/02T03:04:05"));

        assertNull(ToolBox.parseIsoDateTime(null));
        assertNull(ToolBox.parseIsoDateTime("2020-01-02"));
        assertNull(ToolBox.parseIsoDateTime("2020-13-02 03:04"));
    }

    @Test
    void parseIsoDurationValues() {
        assertEquals(1000L, ToolBox.parseIsoDuration("PT1S"));
        assertEquals(86400000L, ToolBox.parseIsoDuration("P1D"));
        assertEquals(0L, ToolBox.parseIsoDuration("PT0S"));
        assertEquals(5400000L, ToolBox.parseIsoDuration("PT1H30M"));
        assertEquals(1100L, ToolBox.parseIsoDuration("PT1.1S"));
        assertEquals(-183604500L, ToolBox.parseIsoDuration("-P2DT3H4.5S"));
    }

    @Test
    void parseIsoDurationInvalid() {
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration(null));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration(""));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("-"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("1D"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1Y"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1.5D"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1.2345S"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1M1H"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1SX"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1D1D"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT99999999999999999999S"));
    }

    @Test
    void parseIsoDurationUnitOrdering() {
        assertEquals(0L, ToolBox.parseIsoDuration("P0D"));
        assertEquals(0L, ToolBox.parseIsoDuration("PT0H"));
        assertEquals(0L, ToolBox.parseIsoDuration("PT0M"));
        assertEquals(62000L, ToolBox.parseIsoDuration("PT1M2S"));
        assertEquals(3661000L, ToolBox.parseIsoDuration("PT1H1M1S"));
        assertEquals(129600000L, ToolBox.parseIsoDuration("PT36H"));
        assertEquals(183604000L, ToolBox.parseIsoDuration("P2DT3H4S"));
    }

    @Test
    void parseIsoDurationRejectsMisorderedUnits() {
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1D"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1H"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1S"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1H2H"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1M2H"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1S2M"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1S2S"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1.5H"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1.5S2S"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("PT1HT2H"));
        assertEquals(Long.MIN_VALUE, ToolBox.parseIsoDuration("P1DT2HT"));
    }

    @Test
    void startOfDayAndDaysBetween() {
        assertEquals(0L, ToolBox.startOfDayEpochMillis(0L, null));
        assertEquals(0L, ToolBox.startOfDayEpochMillis(0L, "UTC"));
        assertEquals(0L, ToolBox.startOfDayEpochMillis(50000000L, "UTC"));
        assertEquals(86400000L, ToolBox.startOfDayEpochMillis(90000000L, "UTC"));

        assertEquals(30, ToolBox.daysBetween("2020-01-01", "2020-01-31"));
        assertEquals(-1, ToolBox.daysBetween("2020-01-02", "2020-01-01"));
        assertEquals(0, ToolBox.daysBetween("2020-01-01", "2020-01-01"));
        assertEquals(Integer.MIN_VALUE, ToolBox.daysBetween(null, "2020-01-01"));
        assertEquals(Integer.MIN_VALUE, ToolBox.daysBetween("2020-13-01", "2020-01-01"));
        assertEquals(Integer.MIN_VALUE, ToolBox.daysBetween("2020-01-01", null));
    }

    @Test
    void weekendCheck() {
        assertTrue(ToolBox.isWeekend("2024-06-01"));
        assertTrue(ToolBox.isWeekend("2024-06-02"));
        assertFalse(ToolBox.isWeekend("2024-06-03"));
        assertFalse(ToolBox.isWeekend(null));
        assertFalse(ToolBox.isWeekend("2024-13-01"));
    }

    @Test
    void partitionArray() {
        int[][] chunks = ToolBox.partition(new int[] {1, 2, 3, 4, 5}, 2);
        assertEquals(3, chunks.length);
        assertArrayEquals(new int[] {1, 2}, chunks[0]);
        assertArrayEquals(new int[] {3, 4}, chunks[1]);
        assertArrayEquals(new int[] {5}, chunks[2]);

        assertEquals(0, ToolBox.partition(null, 3).length);
        assertEquals(0, ToolBox.partition(new int[0], 3).length);
        assertThrows(IllegalArgumentException.class, () -> ToolBox.partition(new int[] {1}, 0));
        assertThrows(IllegalArgumentException.class, () -> ToolBox.partition(new int[] {1}, -1));
    }

    @Test
    void mergeIntervalsRows() {
        int[][] merged = ToolBox.mergeIntervals(new int[][] {{1, 3}, {2, 6}, {8, 10}, {15, 18}});
        assertEquals(3, merged.length);
        assertArrayEquals(new int[] {1, 6}, merged[0]);
        assertArrayEquals(new int[] {8, 10}, merged[1]);
        assertArrayEquals(new int[] {15, 18}, merged[2]);

        int[][] touching = ToolBox.mergeIntervals(new int[][] {{5, 4}, {1, 2}, {3, 3}});
        assertEquals(1, touching.length);
        assertArrayEquals(new int[] {1, 5}, touching[0]);

        assertNull(ToolBox.mergeIntervals(null));
        assertEquals(0, ToolBox.mergeIntervals(new int[0][]).length);

        int[][] withNulls = ToolBox.mergeIntervals(new int[][] {null, {7}, {1, 2}});
        assertEquals(1, withNulls.length);
        assertArrayEquals(new int[] {1, 2}, withNulls[0]);
    }

    @Test
    void mergeIntervalsEqualStarts() {
        int[][] merged = ToolBox.mergeIntervals(new int[][] {{2, 5}, {2, 3}});
        assertEquals(1, merged.length);
        assertArrayEquals(new int[] {2, 5}, merged[0]);
    }

    @Test
    void arrayStatistics() {
        assertEquals(0, ToolBox.frequency(null, 1));
        assertEquals(2, ToolBox.frequency(new int[] {1, 2, 1}, 1));
        assertEquals(0, ToolBox.frequency(new int[] {1, 2}, 5));

        assertEquals(Integer.MIN_VALUE, ToolBox.mode(null));
        assertEquals(Integer.MIN_VALUE, ToolBox.mode(new int[0]));
        assertEquals(3, ToolBox.mode(new int[] {3, 3, 2, 2}));
        assertEquals(7, ToolBox.mode(new int[] {1, 7, 7, 2}));

        assertTrue(Double.isNaN(ToolBox.median(null)));
        assertTrue(Double.isNaN(ToolBox.median(new int[0])));
        assertEquals(2.0, ToolBox.median(new int[] {3, 1, 2}), 0.0);
        assertEquals(2.5, ToolBox.median(new int[] {4, 1, 3, 2}), 0.0);
        assertEquals(2147483647.0, ToolBox.median(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}), 0.0);

        assertEquals(Integer.MAX_VALUE, ToolBox.min(null));
        assertEquals(Integer.MAX_VALUE, ToolBox.min(new int[0]));
        assertEquals(-4, ToolBox.min(new int[] {3, -4, 5}));
        assertEquals(Integer.MIN_VALUE, ToolBox.max(null));
        assertEquals(Integer.MIN_VALUE, ToolBox.max(new int[0]));
        assertEquals(5, ToolBox.max(new int[] {3, -4, 5}));
    }

    @Test
    void sortedAndRotate() {
        assertTrue(ToolBox.isSortedAscending(null));
        assertTrue(ToolBox.isSortedAscending(new int[0]));
        assertTrue(ToolBox.isSortedAscending(new int[] {5}));
        assertTrue(ToolBox.isSortedAscending(new int[] {1, 1, 2}));
        assertFalse(ToolBox.isSortedAscending(new int[] {1, 3, 2}));

        assertNull(ToolBox.rotate(null, 1));
        assertEquals(0, ToolBox.rotate(new int[0], 2).length);
        assertArrayEquals(new int[] {1, 2, 3}, ToolBox.rotate(new int[] {1, 2, 3}, 3));
        assertArrayEquals(new int[] {4, 5, 1, 2, 3}, ToolBox.rotate(new int[] {1, 2, 3, 4, 5}, 2));
        assertArrayEquals(new int[] {2, 3, 1}, ToolBox.rotate(new int[] {1, 2, 3}, -1));
        assertArrayEquals(new int[] {3, 1, 2}, ToolBox.rotate(new int[] {1, 2, 3}, 10));
    }

    @Test
    void mergeMapsPolicy() {
        Map<String, String> first = new LinkedHashMap<>();
        first.put("a", "1");
        Map<String, String> second = new LinkedHashMap<>();
        second.put("a", "2");
        second.put("b", "3");

        Map<String, String> keepFirst = ToolBox.mergeMaps(first, second, false);
        assertEquals("1", keepFirst.get("a"));
        assertEquals("3", keepFirst.get("b"));
        assertEquals(2, keepFirst.size());
        assertEquals("2", ToolBox.mergeMaps(first, second, true).get("a"));

        assertTrue(ToolBox.mergeMaps(null, null, false).isEmpty());
        assertEquals("3", ToolBox.mergeMaps(null, second, false).get("b"));
        assertEquals("1", ToolBox.mergeMaps(first, null, true).get("a"));
    }

    @Test
    void compareSemanticVersions() {
        assertEquals(0, ToolBox.compareSemanticVersions("1.0.0", "1.0.0"));
        assertEquals(0, ToolBox.compareSemanticVersions("v1.2.3", "1.2.3"));
        assertEquals(0, ToolBox.compareSemanticVersions("1.0.0+build", "1.0.0"));
        assertEquals(0, ToolBox.compareSemanticVersions("1.0", "1.0.0"));

        assertTrue(ToolBox.compareSemanticVersions("1.0.0", "1.0.1") < 0);
        assertTrue(ToolBox.compareSemanticVersions("1.10.0", "1.9.0") > 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-alpha", "1.0.0") < 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-alpha", "1.0.0-beta") < 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-alpha.1", "1.0.0-alpha") > 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-2", "1.0.0-10") < 0);
        assertTrue(ToolBox.compareSemanticVersions(null, "1.0.0") < 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0", null) > 0);
        assertTrue(ToolBox.compareSemanticVersions("abc", "abd") < 0);
    }

    @Test
    void compareSemanticVersionsPaddingAndTokens() {
        assertEquals(0, ToolBox.compareSemanticVersions(new String("1.0.0"), new String("1.0.0")));
        assertEquals(0, ToolBox.compareSemanticVersions("1.0.0", "1"));
        assertEquals(0, ToolBox.compareSemanticVersions("V1.0.0", "1.0.0"));
        assertEquals(0, ToolBox.compareSemanticVersions("1.0.01", "1.0.1"));
        assertEquals(0, ToolBox.compareSemanticVersions("1.0.0-0.0.0", "1.0.0-0.0.0"));
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-1", "1.0.0-alpha") < 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-alpha", "1.0.0-1") > 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-alpha", "1.0.0-alpha.1") < 0);
        assertTrue(ToolBox.compareSemanticVersions("1.0.0-alpha.1", "1.0.0-alpha") > 0);
    }

    @Test
    void parseLongListValuesAndErrors() {
        assertArrayEquals(new long[] {1, 2, 3}, ToolBox.parseLongList("1,2,3", ','));
        assertArrayEquals(new long[] {1000, -2}, ToolBox.parseLongList("1_000,-2", ','));
        assertArrayEquals(new long[] {12}, ToolBox.parseLongList("1_2", ','));
        assertArrayEquals(new long[] {5}, ToolBox.parseLongList(" 5 ", ','));
        assertArrayEquals(new long[] {0}, ToolBox.parseLongList("+0", ','));
        assertEquals(0, ToolBox.parseLongList(null, ',').length);
        assertEquals(0, ToolBox.parseLongList("   ", ',').length);

        assertNull(ToolBox.parseLongList("1,,2", ','));
        assertNull(ToolBox.parseLongList("1,", ','));
        assertNull(ToolBox.parseLongList("1.5", ','));
        assertNull(ToolBox.parseLongList("-", ','));
        assertNull(ToolBox.parseLongList("abc", ','));
        assertNull(ToolBox.parseLongList("0x10", ','));
        assertNull(ToolBox.parseLongList("9223372036854775808", ','));
    }

    @Test
    void pathMatching() {
        assertTrue(ToolBox.pathMatches("*.txt", "a.txt"));
        assertTrue(ToolBox.pathMatches("a?c", "abc"));
        assertTrue(ToolBox.pathMatches("a*b*c", "axxbyyc"));
        assertTrue(ToolBox.pathMatches("*", ""));
        assertTrue(ToolBox.pathMatches("***", "abc"));

        assertFalse(ToolBox.pathMatches("a.txt", "b.txt"));
        assertFalse(ToolBox.pathMatches("*.txt", "a.txt.bak"));
        assertFalse(ToolBox.pathMatches(null, "a"));
        assertFalse(ToolBox.pathMatches("a", null));
        assertFalse(ToolBox.pathMatches("abc", "ab"));
    }

    @Test
    void normalizePathSegments() {
        assertNull(ToolBox.normalizePath(null));
        assertEquals("", ToolBox.normalizePath(""));
        assertEquals("a/c", ToolBox.normalizePath("a/./b/../c"));
        assertEquals("/a", ToolBox.normalizePath("/../a"));
        assertEquals("/", ToolBox.normalizePath("/.."));
        assertEquals("a/b", ToolBox.normalizePath("a////b"));
        assertEquals("a", ToolBox.normalizePath("a\\b\\.."));
        assertEquals("../b", ToolBox.normalizePath("a/../../b"));
        assertEquals(".", ToolBox.normalizePath("."));
        assertEquals(".", ToolBox.normalizePath("a/.."));
        assertEquals("C:/a/b", ToolBox.normalizePath("c:\\a\\.\\b"));
        assertEquals("C:", ToolBox.normalizePath("c:"));
        assertEquals("C:foo/bar", ToolBox.normalizePath("c:foo\\bar"));
        assertEquals("C:/", ToolBox.normalizePath("c:\\"));
    }

    @Test
    void normalizePathParentSegments() {
        assertEquals("..", ToolBox.normalizePath(".."));
        assertEquals("../..", ToolBox.normalizePath("../.."));
        assertEquals("..", ToolBox.normalizePath("./.."));
    }

    @Test
    void fileExtensionCases() {
        assertEquals("", ToolBox.fileExtension(null));
        assertEquals("", ToolBox.fileExtension(""));
        assertEquals("txt", ToolBox.fileExtension("a.txt"));
        assertEquals("txt", ToolBox.fileExtension("a.TXT"));
        assertEquals("gz", ToolBox.fileExtension("archive.tar.gz"));
        assertEquals("txt", ToolBox.fileExtension("a.txt?x=1"));
        assertEquals("txt", ToolBox.fileExtension("a.txt#frag"));
        assertEquals("", ToolBox.fileExtension("a"));
        assertEquals("", ToolBox.fileExtension(".gitignore"));
        assertEquals("", ToolBox.fileExtension("a."));
        assertEquals("", ToolBox.fileExtension("dir/file"));
        assertEquals("", ToolBox.fileExtension("a?b=c.txt"));
    }

    @Test
    void fileExtensionQueryBeforeFragment() {
        assertEquals("txt", ToolBox.fileExtension("a.txt?x#y"));
        assertEquals("", ToolBox.fileExtension("a?x.txt#y"));
    }

    @Test
    void columnNameToIndexCases() {
        assertEquals(0, ToolBox.columnNameToIndex("A"));
        assertEquals(0, ToolBox.columnNameToIndex("a"));
        assertEquals(0, ToolBox.columnNameToIndex("A1"));
        assertEquals(25, ToolBox.columnNameToIndex("Z"));
        assertEquals(26, ToolBox.columnNameToIndex("AA"));
        assertEquals(51, ToolBox.columnNameToIndex("AZ"));
        assertEquals(54, ToolBox.columnNameToIndex("$BC$12"));
        assertEquals(701, ToolBox.columnNameToIndex("ZZ"));

        assertEquals(-1, ToolBox.columnNameToIndex(null));
        assertEquals(-1, ToolBox.columnNameToIndex(""));
        assertEquals(-1, ToolBox.columnNameToIndex("1"));
        assertEquals(-1, ToolBox.columnNameToIndex("$"));
        assertEquals(-1, ToolBox.columnNameToIndex("A$"));
        assertEquals(-1, ToolBox.columnNameToIndex("A B"));
        assertEquals(-1, ToolBox.columnNameToIndex("A1B"));
        assertEquals(-1, ToolBox.columnNameToIndex("ABCDEFGH"));
        assertEquals(-1, ToolBox.columnNameToIndex("\u00C9A"));
    }

    @Test
    void columnNameToIndexAbsoluteRowWithoutDigits() {
        assertEquals(-1, ToolBox.columnNameToIndex("A$B"));
        assertEquals(1, ToolBox.columnNameToIndex("$B"));
    }

    @Test
    void colorDistanceCases() {
        assertEquals(0.0, ToolBox.colorDistance(0x123456, 0x123456), 0.0);
        assertEquals(0.0, ToolBox.colorDistance(0xFF000000, 0x00000000), 0.0);
        assertEquals(0.0, ToolBox.colorDistance(0xFF123456, 0x00123456), 0.0);
        assertTrue(ToolBox.colorDistance(0x000000, 0xFFFFFF) > 0.0);
        double distance = ToolBox.colorDistance(0xFF0000, 0x00FF00);
        assertEquals(distance, ToolBox.colorDistance(0xFF0000, 0x00FF00), 0.0);
    }

    @Test
    void colorDistanceHueBranches() {
        assertTrue(ToolBox.colorDistance(0x00FF00, 0x0000FF) > 0.0);
        assertTrue(ToolBox.colorDistance(0x0000FF, 0xFF0000) > 0.0);
        assertTrue(ToolBox.colorDistance(0xCCFF00, 0xFF0000) > 0.0);
        assertTrue(ToolBox.colorDistance(0x808080, 0x7F7F7F) > 0.0);
        assertEquals(ToolBox.colorDistance(0x123456, 0xABCDEF),
                ToolBox.colorDistance(0xABCDEF, 0x123456), 1.0e-6);
    }
}
