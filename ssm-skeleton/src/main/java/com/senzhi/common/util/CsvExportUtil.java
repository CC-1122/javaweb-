package com.senzhi.common.util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * CSV 导出工具：统一写 UTF-8 BOM（Excel 不乱码）与字段转义。
 *
 * <p>转义规则（RFC 4180 + 防公式注入）：
 * <ul>
 *   <li>null → 空字符串</li>
 *   <li>以 = + @ - 开头的文本前置单引号，避免被表格软件当作公式执行</li>
 *   <li>含逗号、双引号、换行的字段用双引号包裹，内部双引号转义为两个双引号</li>
 * </ul>
 */
public final class CsvExportUtil {

    /** UTF-8 BOM：EF BB BF */
    public static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private CsvExportUtil() {
    }

    /** 转义单个字段（含公式注入防护），null 返回空串。 */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        // 防止电子表格把用户文本当作公式执行（与现有 TaskServiceImpl.safe 保持一致）
        if (value.matches("^[=+@\\-].*")) {
            value = "'" + value;
        }
        boolean needQuote = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (needQuote) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** 写出完整 CSV（先写 BOM，再写表头与数据行，行尾 LF）。 */
    public static void write(OutputStream os, List<String> header, List<List<String>> rows)
            throws IOException {
        os.write(UTF8_BOM);
        if (header != null) {
            os.write(line(header).getBytes(StandardCharsets.UTF_8));
        }
        if (rows != null) {
            for (List<String> row : rows) {
                os.write(line(row).getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private static String line(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        if (cells != null) {
            for (int i = 0; i < cells.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(escape(cells.get(i)));
            }
        }
        sb.append('\n');
        return sb.toString();
    }
}
