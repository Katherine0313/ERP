package com.erp.common.excel;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;

/**
 * Excel 样式工具。
 *
 * <p>裸 POI 生成的表格默认没有任何样式（表头也是普通文字），这里统一封装：
 * 表头底色 + 加粗 + 居中 + 细边框、数据区边框 + 数字格式 + 冻结首行。
 *
 * <p>样式对象由 {@link Workbook} 缓存（POI 的 CellStyle 有数量上限 64000，
 * 必须复用而不是每行新建），所以这里用 Map 按「用途」缓存。
 */
public class ExcelStyles {

    /** 表头底色：深青灰 */
    private static final byte[] HEADER_BG = {(byte) 0x00, (byte) 0x3F, (byte) 0x8C};
    /** 金额类数字格式：千分位 + 两位小数 */
    private static final String FORMAT_AMOUNT = "#,##0.00";
    /** 数量类数字格式：千分位 + 四位小数（与系统数量精度一致） */
    private static final String FORMAT_QUANTITY = "#,##0.####";

    private final Workbook workbook;
    private CellStyle headerStyle;
    private CellStyle textStyle;
    private CellStyle centerStyle;
    private CellStyle amountStyle;
    private CellStyle quantityStyle;

    public ExcelStyles(Workbook workbook) {
        this.workbook = workbook;
    }

    /**
     * 表头样式：深色底 + 白色加粗 + 居中 + 四周细边框
     */
    public CellStyle header() {
        if (headerStyle == null) {
            XSSFCellStyle style = (XSSFCellStyle) workbook.createCellStyle();
            XSSFFont font = (XSSFFont) workbook.createFont();
            font.setBold(true);
            font.setColor(new XSSFColor(new byte[]{(byte) 0xFF, (byte) 0xFF, (byte) 0xFF}, null));
            font.setFontHeightInPoints((short) 11);
            style.setFont(font);
            style.setFillForegroundColor(new XSSFColor(HEADER_BG, null));
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(style);
            headerStyle = style;
        }
        return headerStyle;
    }

    /** 数据区：文本（左对齐）+ 边框 */
    public CellStyle text() {
        if (textStyle == null) {
            CellStyle style = workbook.createCellStyle();
            style.setAlignment(HorizontalAlignment.LEFT);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(style);
            textStyle = style;
        }
        return textStyle;
    }

    /** 数据区：居中 + 边框 */
    public CellStyle center() {
        if (centerStyle == null) {
            CellStyle style = workbook.createCellStyle();
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(style);
            centerStyle = style;
        }
        return centerStyle;
    }

    /** 数据区：金额（千分位两位小数）+ 右对齐 + 边框 */
    public CellStyle amount() {
        if (amountStyle == null) {
            CellStyle style = workbook.createCellStyle();
            style.setDataFormat(workbook.createDataFormat().getFormat(FORMAT_AMOUNT));
            style.setAlignment(HorizontalAlignment.RIGHT);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(style);
            amountStyle = style;
        }
        return amountStyle;
    }

    /** 数据区：数量（千分位，最多四位小数）+ 右对齐 + 边框 */
    public CellStyle quantity() {
        if (quantityStyle == null) {
            CellStyle style = workbook.createCellStyle();
            style.setDataFormat(workbook.createDataFormat().getFormat(FORMAT_QUANTITY));
            style.setAlignment(HorizontalAlignment.RIGHT);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            applyThinBorder(style);
            quantityStyle = style;
        }
        return quantityStyle;
    }

    /**
     * 写表头行：加粗底色 + 居中 + 适当行高
     */
    public void writeHeader(XSSFSheet sheet, String[] headers) {
        Row row = sheet.createRow(0);
        row.setHeightInPoints(22);
        CellStyle style = header();
        for (int i = 0; i < headers.length; i++) {
            row.createCell(i).setCellStyle(style);
            row.getCell(i).setCellValue(headers[i]);
        }
    }

    /**
     * 冻结首行 + 设置列宽。
     *
     * @param widths 各列宽度（单位：字符数），null 表示用默认宽度
     */
    public void layout(XSSFSheet sheet, int[] widths) {
        sheet.createFreezePane(0, 1);
        if (widths == null) {
            return;
        }
        for (int i = 0; i < widths.length; i++) {
            // POI 的 setColumnWidth 单位是 1/256 字符宽
            sheet.setColumnWidth(i, widths[i] * 256);
        }
    }

    /**
     * 给已写入的数据区加自动筛选（冻结首行 + 筛选下拉）
     */
    public void autoFilter(XSSFSheet sheet, int lastColumnIndex, int lastRowIndex) {
        if (lastRowIndex <= 0) {
            return;
        }
        sheet.setAutoFilter(new CellRangeAddress(0, lastRowIndex, 0, lastColumnIndex));
    }

    /**
     * 四边细边框
     */
    private void applyThinBorder(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }
}
