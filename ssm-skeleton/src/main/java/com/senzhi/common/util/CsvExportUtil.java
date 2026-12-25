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
 *
 * <p>解决的问题：① Windows 版 Excel 默认按 GBK 解析无 BOM 的 CSV，
 * 中文会乱码，故先写 UTF-8 BOM；② 用户填写的文本（如物种备注）若以 = 开头，
 * 被 Excel 打开时会当作公式执行，存在命令注入风险，必须前置单引号钝化。</p>
 *
 * <p>链路位置：Controller 在导出接口中设置 Content-Type 与
 * Content-Disposition 后，把 response.getOutputStream() 传入本工具写流；
 * 属于链路末端（数据已查完，只做序列化输出），不参与鉴权与事务。</p>
 *
 * <p>注意：本类只负责内容格式，不负责响应头与关闭流，均由调用方处理。</p>
 *
 * @author 森知团队
 */
public final class CsvExportUtil {

    /** UTF-8 BOM：EF BB BF */
    /** UTF-8 BOM：EF BB BF。写在文件最前面，Excel 才会按 UTF-8 解析中文。 */
    public static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    /**
     * 私有构造：纯静态工具类，禁止实例化。
     */
    private CsvExportUtil() {
    }

    /** 转义单个字段（含公式注入防护），null 返回空串。 */
    /**
     * 转义单个字段（含公式注入防护），null 返回空串。
     *
     * <p>先做公式注入钝化（前置单引号），再判断是否需要加引号包裹；
     * 顺序不能反，否则加引号后的字段不再匹配行首特殊字符规则。</p>
     *
     * @param value 原始字段值，可为 null
     * @return 可直接拼进 CSV 的字符串；null 转为空字符串
     */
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
    /**
     * 写出完整 CSV（先写 BOM，再写表头与数据行，行尾 LF）。
     *
     * <p>表头与数据行都允许为 null（跳过不写）；每行由 line() 逐字段转义后
     * 以逗号拼接、LF 结尾。本方法不关闭传入的输出流。</p>
     *
     * @param os     响应输出流，由调用方负责关闭
     * @param header 表头字段列表，可为 null
     * @param rows   数据行，每行字段数建议与表头一致，可为 null
     * @throws IOException 写流失败（通常为客户端断开连接）
     */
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
