package com.erp.service;

import com.erp.common.excel.ExcelStyles;
import com.erp.common.exception.BusinessException;
import com.erp.dto.RetailReturnQueryDTO;
import com.erp.mapper.RetailReturnItemMapper;
import com.erp.mapper.RetailReturnMapper;
import com.erp.vo.RetailReturnItemVO;
import com.erp.vo.RetailReturnListVO;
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

/** 零售退货导出：主表 + 明细两个 Sheet。 */
@Service
public class RetailReturnExportService {

    private static final int MAX_ROWS = 5000;
    private static final DateTimeFormatter DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String[] HEAD = {
            "退货单号", "原单号", "业务日期", "经办人", "退款方式", "退款流水号",
            "退货件数", "应退合计", "优惠冲减", "实退", "成本金额", "状态", "退款时间", "备注"
    };
    private static final int[] HEAD_WIDTHS = {
            22, 22, 20, 12, 12, 22, 12, 14, 12, 12, 12, 10, 20, 30
    };
    private static final String[] ITEM = {
            "退货单号", "行号", "商品名称", "规格", "单位", "数量", "基本数量",
            "原单价", "应退金额", "优惠冲减", "分摊实退", "成本价", "成本金额", "备注"
    };
    private static final int[] ITEM_WIDTHS = {
            22, 8, 24, 18, 10, 12, 12, 12, 14, 12, 12, 12, 14, 24
    };

    @Resource
    private RetailReturnMapper retailReturnMapper;
    @Resource
    private RetailReturnItemMapper retailReturnItemMapper;

    public byte[] export(RetailReturnQueryDTO query) {
        RetailReturnQueryDTO q = query == null ? new RetailReturnQueryDTO() : query;
        long total = retailReturnMapper.countPage(q);
        if (total > MAX_ROWS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "导出最多 " + MAX_ROWS + " 单，请缩小筛选范围");
        }
        List<RetailReturnListVO> heads = retailReturnMapper.selectPage(q, 0, MAX_ROWS);

        List<Long> returnIds = heads.stream().map(RetailReturnListVO::getId).toList();
        Map<Long, List<RetailReturnItemVO>> itemMap = heads.isEmpty()
                ? Map.of()
                : retailReturnItemMapper.selectByReturnIds(returnIds).stream()
                        .collect(Collectors.groupingBy(RetailReturnItemVO::getReturnId));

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
                                List<RetailReturnListVO> heads) {
        XSSFSheet sheet = workbook.createSheet("退货单");
        styles.writeHeader(sheet, HEAD);
        styles.layout(sheet, HEAD_WIDTHS);
        CellStyle text = styles.text();
        CellStyle center = styles.center();
        CellStyle amount = styles.amount();
        CellStyle quantity = styles.quantity();
        int rowIndex = 1;
        for (RetailReturnListVO h : heads) {
            var row = sheet.createRow(rowIndex++);
            setText(row, 0, h.getReturnNo(), text);
            setText(row, 1, h.getSourceOrderNo(), text);
            setText(row, 2, formatDateTime(h.getBizDate()), center);
            setText(row, 3, h.getSalerName(), text);
            setText(row, 4, h.getRefundMethod(), center);
            setText(row, 5, /* refundNo 不在 ListVO，留空 */ null, text);
            setNumber(row, 6, h.getTotalQty(), quantity);
            setNumber(row, 7, h.getTotalAmount(), amount);
            setNumber(row, 8, h.getDiscountAmount(), amount);
            setNumber(row, 9, h.getRefundAmount(), amount);
            setNumber(row, 10, null, amount);
            setText(row, 11, statusText(h.getStatus()), center);
            setText(row, 12, formatDateTime(h.getRefundTime()), center);
            setText(row, 13, h.getRemark(), text);
        }
        styles.autoFilter(sheet, HEAD.length - 1, heads.size());
    }

    private void writeItemSheet(XSSFWorkbook workbook, ExcelStyles styles,
                                List<RetailReturnListVO> heads,
                                Map<Long, List<RetailReturnItemVO>> itemMap) {
        XSSFSheet sheet = workbook.createSheet("退货明细");
        styles.writeHeader(sheet, ITEM);
        styles.layout(sheet, ITEM_WIDTHS);
        CellStyle text = styles.text();
        CellStyle center = styles.center();
        CellStyle amount = styles.amount();
        CellStyle quantity = styles.quantity();
        int rowIndex = 1;
        int totalItems = 0;
        for (RetailReturnListVO h : heads) {
            List<RetailReturnItemVO> items = itemMap.getOrDefault(h.getId(), List.of());
            for (RetailReturnItemVO it : items) {
                totalItems++;
                var row = sheet.createRow(rowIndex++);
                setText(row, 0, h.getReturnNo(), text);
                setNumber(row, 1, BigDecimal.valueOf(it.getLineNo() == null ? 0 : it.getLineNo()), center);
                setText(row, 2, it.getProductName(), text);
                setText(row, 3, it.getSpecText(), text);
                setText(row, 4, it.getUnitName(), center);
                setNumber(row, 5, it.getQty(), quantity);
                setNumber(row, 6, it.getBaseQty(), quantity);
                setNumber(row, 7, it.getPrice(), amount);
                setNumber(row, 8, it.getAmount(), amount);
                setNumber(row, 9, it.getDiscountAmount(), amount);
                setNumber(row, 10, it.getRefundAmount(), amount);
                setNumber(row, 11, it.getCostPrice(), amount);
                setNumber(row, 12, it.getCostAmount(), amount);
                setText(row, 13, it.getRemark(), text);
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
