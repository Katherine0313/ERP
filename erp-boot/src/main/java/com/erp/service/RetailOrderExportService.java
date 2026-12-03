package com.erp.service;

import com.erp.common.excel.ExcelStyles;
import com.erp.common.exception.BusinessException;
import com.erp.dto.RetailOrderQueryDTO;
import com.erp.mapper.RetailOrderItemMapper;
import com.erp.mapper.RetailOrderMapper;
import com.erp.vo.RetailOrderItemVO;
import com.erp.vo.RetailOrderListVO;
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
import java.util.Map;
import java.util.stream.Collectors;

/** 零售单导出：主表 + 明细两个 Sheet。 */
@Service
public class RetailOrderExportService {

    private static final int MAX_ROWS = 5000;
    private static final DateTimeFormatter DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String[] HEAD = {
            "单号", "业务日期", "收银员", "收款方式", "第三方流水号",
            "件数", "商品合计", "优惠", "应收", "实收", "找零", "状态", "审核时间", "备注"
    };
    private static final int[] HEAD_WIDTHS = {
            22, 20, 12, 12, 22, 10, 14, 12, 12, 12, 12, 10, 20, 30
    };
    private static final String[] ITEM = {
            "单号", "行号", "商品名称", "规格", "单位", "数量", "基本数量",
            "单价", "金额", "行优惠", "成本价", "成本金额", "备注"
    };
    private static final int[] ITEM_WIDTHS = {
            22, 8, 24, 18, 10, 12, 12, 12, 12, 12, 12, 14, 24
    };

    @Resource
    private RetailOrderMapper retailOrderMapper;
    @Resource
    private RetailOrderItemMapper retailOrderItemMapper;

    public byte[] export(RetailOrderQueryDTO query) {
        RetailOrderQueryDTO q = query == null ? new RetailOrderQueryDTO() : query;
        long total = retailOrderMapper.countPage(q);
        if (total > MAX_ROWS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "导出最多 " + MAX_ROWS + " 单，请缩小筛选范围");
        }
        List<RetailOrderListVO> heads = retailOrderMapper.selectPage(q, 0, MAX_ROWS);

        List<Long> orderIds = heads.stream().map(RetailOrderListVO::getId).toList();
        Map<Long, List<RetailOrderItemVO>> itemMap = heads.isEmpty()
                ? Map.of()
                : retailOrderItemMapper.selectByOrderIds(orderIds).stream()
                        .collect(Collectors.groupingBy(RetailOrderItemVO::getOrderId));

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ExcelStyles styles = new ExcelStyles(workbook);
            writeHeadSheet(workbook, styles, heads);
            writeItemSheet(workbook, styles, heads, itemMap);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "导出文件生成失败");
        }
    }

    private void writeHeadSheet(XSSFWorkbook workbook, ExcelStyles styles,
                                List<RetailOrderListVO> heads) {
        XSSFSheet sheet = workbook.createSheet("零售单");
        styles.writeHeader(sheet, HEAD);
        styles.layout(sheet, HEAD_WIDTHS);
        CellStyle text = styles.text();
        CellStyle center = styles.center();
        CellStyle amount = styles.amount();
        CellStyle quantity = styles.quantity();
        int rowIndex = 1;
        for (RetailOrderListVO h : heads) {
            var row = sheet.createRow(rowIndex++);
            setText(row, 0, h.getOrderNo(), text);
            setText(row, 1, formatDateTime(h.getBizDate()), center);
            setText(row, 2, h.getSalerName(), text);
            setText(row, 3, h.getPayMethod(), center);
            setText(row, 4, h.getTransactionNo(), text);
            setNumber(row, 5, h.getTotalQty(), quantity);
            setNumber(row, 6, h.getTotalAmount(), amount);
            setNumber(row, 7, h.getDiscountAmount(), amount);
            setNumber(row, 8, h.getReceivableAmount(), amount);
            setNumber(row, 9, h.getPaidAmount(), amount);
            setNumber(row, 10, h.getChangeAmount(), amount);
            setText(row, 11, statusText(h.getStatus()), center);
            setText(row, 12, formatDateTime(h.getAuditTime()), center);
            setText(row, 13, h.getRemark(), text);
        }
        styles.autoFilter(sheet, HEAD.length - 1, heads.size());
    }

    private void writeItemSheet(XSSFWorkbook workbook, ExcelStyles styles,
                                List<RetailOrderListVO> heads,
                                Map<Long, List<RetailOrderItemVO>> itemMap) {
        XSSFSheet sheet = workbook.createSheet("零售明细");
        styles.writeHeader(sheet, ITEM);
        styles.layout(sheet, ITEM_WIDTHS);
        CellStyle text = styles.text();
        CellStyle center = styles.center();
        CellStyle amount = styles.amount();
        CellStyle quantity = styles.quantity();
        int rowIndex = 1;
        int totalItems = 0;
        for (RetailOrderListVO h : heads) {
            List<RetailOrderItemVO> items = itemMap.getOrDefault(h.getId(), List.of());
            for (RetailOrderItemVO it : items) {
                totalItems++;
                var row = sheet.createRow(rowIndex++);
                setText(row, 0, h.getOrderNo(), text);
                setNumber(row, 1, BigDecimal.valueOf(it.getLineNo() == null ? 0 : it.getLineNo()), center);
                setText(row, 2, it.getProductName(), text);
                setText(row, 3, it.getSpecText(), text);
                setText(row, 4, it.getUnitName(), center);
                setNumber(row, 5, it.getQty(), quantity);
                setNumber(row, 6, it.getBaseQty(), quantity);
                setNumber(row, 7, it.getPrice(), amount);
                setNumber(row, 8, it.getAmount(), amount);
                setNumber(row, 9, it.getDiscountAmount(), amount);
                setNumber(row, 10, it.getCostPrice(), amount);
                setNumber(row, 11, it.getCostAmount(), amount);
                setText(row, 12, it.getRemark(), text);
            }
        }
        styles.autoFilter(sheet, ITEM.length - 1, totalItems);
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
        if (value == null) { cell.setBlank(); }
        else { cell.setCellValue(value.doubleValue()); }
        cell.setCellStyle(style);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "" : DATETIME_FORMAT.format(value);
    }

    private String statusText(String status) {
        if ("1".equals(status)) return "已审核";
        if ("2".equals(status)) return "已作废";
        return "草稿";
    }
}
