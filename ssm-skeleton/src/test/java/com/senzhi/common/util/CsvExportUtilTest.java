package com.senzhi.common.util;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class CsvExportUtilTest {

    @Test
    public void escapeHandlesNullAndPlain() {
        assertEquals("", CsvExportUtil.escape(null));
        assertEquals("", CsvExportUtil.escape(""));
        assertEquals("冷杉", CsvExportUtil.escape("冷杉"));
        assertEquals("Abies", CsvExportUtil.escape("Abies"));
    }

    @Test
    public void escapePreventsFormulaInjection() {
        assertEquals("'=SUM(A1)", CsvExportUtil.escape("=SUM(A1)"));
        assertEquals("'+1", CsvExportUtil.escape("+1"));
        assertEquals("'@x", CsvExportUtil.escape("@x"));
        assertEquals("'-5", CsvExportUtil.escape("-5"));
    }

    @Test
    public void escapeQuotesFieldsWithSpecialChars() {
        assertEquals("\"a,b\"", CsvExportUtil.escape("a,b"));
        assertEquals("\"he said \"\"hi\"\"\"", CsvExportUtil.escape("he said \"hi\""));
        assertEquals("\"line1\nline2\"", CsvExportUtil.escape("line1\nline2"));
        assertEquals("\"a\rb\"", CsvExportUtil.escape("a\rb"));
    }

    @Test
    public void formulaWithCommaIsPrefixedAndQuoted() {
        // 以 = 开头且含逗号：先前置单引号，再整体双引号包裹
        assertEquals("\"'=1,2\"", CsvExportUtil.escape("=1,2"));
    }

    @Test
    public void writeEmitsBomHeaderRowsAndLf() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<String> header = Arrays.asList("名称", "经度");
        List<List<String>> rows = Collections.singletonList(Arrays.asList("冷杉", "116.123456"));
        CsvExportUtil.write(out, header, rows);

        byte[] bytes = out.toByteArray();
        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        String body = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        assertEquals("名称,经度\n冷杉,116.123456\n", body);
    }

    @Test
    public void writeToleratesNullHeaderAndRows() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CsvExportUtil.write(out, null, null);
        // 仅写出 BOM，不抛异常
        assertEquals(3, out.toByteArray().length);
    }
}
