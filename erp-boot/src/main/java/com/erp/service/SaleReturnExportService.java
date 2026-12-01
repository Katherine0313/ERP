package com.erp.service;

import com.erp.common.excel.ExcelStyles;
import com.erp.common.exception.BusinessException;
import com.erp.dto.SaleReturnQueryDTO;
import com.erp.mapper.SaleReturnMapper;
import com.erp.vo.SaleReturnExportItemVO;
import com.erp.vo.SaleReturnListVO;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 销售退货导出：主表 + 明细两个 Sheet。 */
@Service
public class SaleReturnExportService {

    private static final int MAX_ROWS = 5000;
    private static final DateTimeFormatter DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String[] HEAD_SHEET = {
            "退货单号", "源订单号", "客户", "销售员", "业务日期", "状态",
            "退货数量", "价税合计", "优惠", "退还费用", "应退合计", "备注"
    };
    private static final int[] HEAD_WIDTHS = {
            22, 22, 22, 12, 20, 10, 12, 14, 14, 14, 14, 30
    };
    private static final String[] ITEM_SHEET = {
            "退货单号", "行号", "源订单明细ID", "商品名称", "规格", "单位", "数量",
            "单价", "金额", "税率", "税额", "价税合计", "分摊优惠", "电商明细退款额", "备注"
    };
    private static final int[] ITEM_WIDTHS = {
            22, 8, 16, 24, 18, 10, 12, 14, 14, 10, 14, 14, 14, 16, 24
    };

    @Resource
    private SaleReturnMapper saleReturnMapper;

    public byte[] export(SaleReturnQueryDTO query) {
        SaleReturnQueryDTO q = query == null ? new SaleReturnQueryDTO() : query;
        long total = saleReturnMapper.countPage(q);
        if (total > MAX_ROWS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "导出最多 " + MAX_ROWS + " 单，请缩小筛选范围");
        }
        List<SaleReturnListVO> heads = saleReturnMapper.selectExportList(q);
        List<SaleReturnExportItemVO> items = saleReturnMapper.selectExportItems(q);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ExcelStyles styles = new ExcelStyles(workbook);
            writeHeadSheet(workbook, styles, heads);
            writeItemSheet(workbook, styles, items);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "导出文件生成失败");
        }
    }

    private void writeHeadSheet(XSSFWorkbook workbook, ExcelStyles styles,
                                List<SaleReturnListVO> heads) {
        XSSFSheet sheet = workbook.createSheet("退货单");
        styles.writeHeader(sheet, HEAD_SHEET);
        styles.layout(sheet, HEAD_WIDTHS);
        CellStyle text = styles.text();
        CellStyle center = styles.center();
        CellStyle amount = styles.amount();
        CellStyle quantity = styles.quantity();
        int rowIndex = 1;
        for (SaleReturnListVO head : heads) {
            var row = sheet.createRow(rowIndex++);
            setText(row, 0, head.getReturnNo(), text);
            setText(row, 1, head.getSourceOrderNo(), text);
            setText(row, 2, head.getCustomerName(), text);
            setText(row, 3, head.getSalerName(), text);
            setText(row, 4, formatDateTime(head.getBizDate()), center);
            setText(row, 5, statusText(head.getStatus()), center);
            setNumber(row, 6, head.getTotalQty(), quantity);
            setNumber(row, 7, head.getTotalTaxAmount(), amount);
            setNumber(row, 8, head.getDiscountAmount(), amount);
            setNumber(row, 9, head.getFeeAmount(), amount);
            setNumber(row, 10, head.getFinalAmount(), amount);
            setText(row, 11, head.getRemark(), text);
        }
        styles.autoFilter(sheet, HEAD_SHEET.length - 1, heads.size());
    }

    private void writeItemSheet(XSSFWorkbook workbook, ExcelStyles styles,
                                List<SaleReturnExportItemVO> items) {
        XSSFSheet sheet = workbook.createSheet("退货明细");
        styles.writeHeader(sheet, ITEM_SHEET);
        styles.layout(sheet, ITEM_WIDTHS);
        CellStyle text = styles.text();
        CellStyle center = styles.center();
        CellStyle amount = styles.amount();
        CellStyle quantity = styles.quantity();
        int rowIndex = 1;
        for (SaleReturnExportItemVO item : items) {
            var row = sheet.createRow(rowIndex++);
            setText(row, 0, item.getReturnNo(), text);
            setNumber(row, 1, item.getLineNo() == null
                    ? null : BigDecimal.valueOf(item.getLineNo()), center);
            setNumber(row, 2, item.getSourceItemId() == null
                    ? null : BigDecimal.valueOf(item.getSourceItemId()), center);
            setText(row, 3, item.getProductName(), text);
            setText(row, 4, item.getSpecText(), text);
            setText(row, 5, item.getUnitName(), center);
            setNumber(row, 6, item.getQty(), quantity);
            setNumber(row, 7, item.getPrice(), amount);
            setNumber(row, 8, item.getAmount(), amount);
            setNumber(row, 9, item.getTaxRate(), center);
            setNumber(row, 10, item.getTaxAmount(), amount);
            setNumber(row, 11, item.getTaxTotalAmount(), amount);
            setNumber(row, 12, item.getDiscountAmount(), amount);
            setNumber(row, 13, item.getSourceRefundAmount(), amount);
            setText(row, 14, item.getRemark(), text);
        }
        styles.autoFilter(sheet, ITEM_SHEET.length - 1, items.size());
    }

    private void setText(org.apache.poi.ss.usermodel.Row row, int index, String value,
                         CellStyle style) {
        var cell = row.createCell(index);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private void setNumber(org.apache.poi.ss.usermodel.Row row, int index, BigDecimal value,
                           CellStyle style) {
        var cell = row.createCell(index);
        if (value == null) {
            cell.setBlank();
        } else {
            cell.setCellValue(value.doubleValue());
        }
        cell.setCellStyle(style);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : DATETIME_FORMAT.format(value);
    }

    private String statusText(String status) {
        if ("1".equals(status)) {
            return "已审核";
        }
        if ("2".equals(status)) {
            return "已作废";
        }
        return "草稿";
    }
}
