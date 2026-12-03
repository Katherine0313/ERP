package com.erp.service.impl;

import com.erp.common.excel.ExcelStyles;
import com.erp.common.exception.BusinessException;
import com.erp.common.result.PageResult;
import com.erp.dto.CustomerQueryDTO;
import com.erp.dto.CustomerSaveDTO;
import com.erp.entity.Customer;
import com.erp.entity.CustomerChannel;
import com.erp.mapper.CustomerChannelMapper;
import com.erp.mapper.CustomerMapper;
import com.erp.service.CustomerService;
import com.erp.vo.CustomerDetailVO;
import com.erp.vo.CustomerImportResultVO;
import com.erp.vo.CustomerListVO;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** 客户档案维护。 */
@Service
public class CustomerServiceImpl implements CustomerService {

    private static final Pattern TAX_NUM_PATTERN =
            Pattern.compile("^[0-9A-HJ-NPQRTUWXY]{2}\\d{6}[0-9A-HJ-NPQRTUWXY]{10}$");
    private static final Set<String> CUSTOMER_LEVELS = Set.of("普通", "银卡", "金卡", "钻石");
    /** 客户分类：与前端 utils/dict.js 的 CUSTOMER_CATEGORY 保持一致，不建字典表。 */
    private static final Set<String> CUSTOMER_CATEGORIES = Set.of("RETAIL", "WHOLESALE", "CORP", "INTERNAL");
    /** 渠道账号渠道值，与 CustomerChannelServiceImpl.CHANNELS 保持一致。 */
    private static final Set<String> CHANNEL_VALUES = Set.of("ECOMMERCE", "POS", "MANUAL");
    private static final String[] EXCEL_HEADERS = {
            "客户名称", "客户编号", "客户类型", "客户分类", "公司全称", "法定代表人", "纳税人识别号",
            "客户等级", "联系人", "手机号码", "联系电话", "电子邮箱", "传真", "地址",
            "邮政编码", "开户行", "银行账号", "期初应收", "税率(%)", "备注", "排序", "状态"
    };
    private static final int[] EXCEL_WIDTHS = {
            24, 16, 12, 14, 30, 14, 22, 12, 14, 18, 18, 24, 18, 36, 12, 24, 24, 14, 12, 30, 10, 10
    };

    @Resource
    private CustomerMapper customerMapper;

    @Resource
    private CustomerChannelMapper customerChannelMapper;

    @Override
    public PageResult<CustomerListVO> page(CustomerQueryDTO query) {
        CustomerQueryDTO condition = normalizeQuery(query);
        int pageNum = condition.getPageNum() == null || condition.getPageNum() < 1
                ? 1 : condition.getPageNum();
        int pageSize = condition.getPageSize() == null || condition.getPageSize() < 1
                ? 20 : condition.getPageSize();
        pageSize = Math.min(pageSize, 100);
        Long tenantId = currentTenantId();
        long total = customerMapper.countPage(tenantId, condition);
        List<CustomerListVO> records = customerMapper.selectPage(
                tenantId, condition, (pageNum - 1) * pageSize, pageSize);
        return PageResult.of(total, records);
    }

    @Override
    public CustomerDetailVO detail(Long id) {
        return toDetailVO(getExisting(id));
    }

    @Override
    public List<CustomerListVO> listOptions(String keyword) {
        return customerMapper.selectOptions(currentTenantId(), trimToNull(keyword));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(CustomerSaveDTO dto) {
        Customer customer = fromDTO(dto);
        normalizeAndValidate(customer);
        Long tenantId = currentTenantId();
        checkNameUnique(tenantId, customer.getName(), null);
        customer.setSort(resolveSort(tenantId, customer.getSort(), null, null));

        LocalDateTime now = LocalDateTime.now();
        Long userId = currentUserId();
        customer.setTenantId(tenantId);
        customer.setCreatedBy(userId);
        customer.setUpdatedBy(userId);
        customer.setCreateTime(now);
        customer.setUpdateTime(now);
        customerMapper.insert(customer);
        generateCustomerNoIfAbsent(customer);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CustomerSaveDTO dto) {
        Customer existing = getExisting(id);
        Customer customer = fromDTO(dto);
        normalizeAndValidate(customer);
        checkNameUnique(existing.getTenantId(), customer.getName(), id);
        customer.setSort(resolveSort(existing.getTenantId(), customer.getSort(), id, existing.getSort()));

        customer.setId(id);
        customer.setTenantId(existing.getTenantId());
        customer.setCustomerNo(existing.getCustomerNo());
        customer.setUpdatedBy(currentUserId());
        customer.setUpdateTime(LocalDateTime.now());
        // 单据域落地后，有业务单据的客户禁止再直接修改 beginNeedGet。
        customerMapper.update(customer);
    }

    @Override
    public void delete(Long id) {
        Customer existing = getExisting(id);
        // TODO 销售订单等单据落地后，补客户引用校验。
        customerMapper.softDelete(existing.getTenantId(), id,
                UUID.randomUUID().toString().replace("-", ""),
                currentUserId(), LocalDateTime.now());
    }

    @Override
    public void updateStatus(Long id, Boolean enabled) {
        if (enabled == null) {
            throw badRequest("状态不能为空");
        }
        Customer existing = getExisting(id);
        customerMapper.updateEnabled(existing.getTenantId(), id, enabled,
                currentUserId(), LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStatus(List<Long> ids, Boolean enabled) {
        if (ids == null || ids.isEmpty()) {
            throw badRequest("请先选择要操作的客户");
        }
        if (enabled == null) {
            throw badRequest("状态不能为空");
        }
        customerMapper.batchUpdateEnabled(currentTenantId(), ids, enabled,
                currentUserId(), LocalDateTime.now());
    }

    @Override
    public byte[] exportExcel(CustomerQueryDTO query) {
        List<Customer> customers = customerMapper.selectForExport(
                currentTenantId(), normalizeQuery(query));
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSSFSheet sheet = workbook.createSheet("客户信息");
            ExcelStyles styles = new ExcelStyles(workbook);
            styles.writeHeader(sheet, EXCEL_HEADERS);
            styles.layout(sheet, EXCEL_WIDTHS);
            for (int i = 0; i < customers.size(); i++) {
                writeCustomerRow(sheet.createRow(i + 1), customers.get(i), styles);
            }
            styles.autoFilter(sheet, EXCEL_HEADERS.length - 1, customers.size());
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("生成客户信息 Excel 失败", e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerImportResultVO importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw badRequest("请选择要导入的 Excel 文件");
        }
        CustomerImportResultVO result = new CustomerImportResultVO();
        try (XSSFWorkbook workbook = new XSSFWorkbook(file.getInputStream())) {
            if (workbook.getNumberOfSheets() == 0) {
                throw badRequest("Excel 中没有工作表");
            }
            XSSFSheet sheet = workbook.getSheetAt(0);
            Map<String, Integer> headerMap = readHeaderMap(sheet.getRow(0));
            if (!headerMap.containsKey("客户名称")) {
                throw badRequest("Excel 缺少「客户名称」列，请使用本系统提供的导入模板");
            }
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                XSSFRow row = sheet.getRow(i);
                if (isEmptyRow(row)) {
                    continue;
                }
                result.setTotal(result.getTotal() + 1);
                try {
                    importRow(row, headerMap);
                    result.setSuccess(result.getSuccess() + 1);
                } catch (Exception e) {
                    result.setFail(result.getFail() + 1);
                    if (result.getMessages().size() < 20) {
                        result.getMessages().add("第 " + (i + 1) + " 行：" + importErrorMessage(e));
                    }
                }
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw badRequest("无法读取 Excel，请使用本系统提供的 .xlsx 模板");
        }
    }

    /** 表头名 → 列下标。按名称取值，列顺序可调整；末尾 * 与税率的括号单位会被忽略。 */
    private Map<String, Integer> readHeaderMap(XSSFRow headerRow) {
        if (headerRow == null) {
            throw badRequest("Excel 表头为空，请使用本系统提供的导入模板");
        }
        Map<String, Integer> headerMap = new HashMap<>();
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            String title = trimToNull(cellText(headerRow.getCell(i)));
            if (title == null) {
                continue;
            }
            title = title.replace("*", "").trim();
            if (title.startsWith("税率")) {
                title = "税率";
            }
            if (!title.isEmpty()) {
                headerMap.putIfAbsent(title, i);
            }
        }
        return headerMap;
    }

    /** 导入只新增；编号或名称与已有数据（含本文件前序行）重复时，该行失败。 */
    private void importRow(XSSFRow row, Map<String, Integer> headerMap) {
        Customer customer = new Customer();
        customer.setName(cellText(row, headerMap, "客户名称"));
        customer.setCustomerNo(trimToNull(cellText(row, headerMap, "客户编号")));
        customer.setCustomerType(parseCustomerType(cellText(row, headerMap, "客户类型")));
        customer.setCustomerCategory(parseCustomerCategory(cellText(row, headerMap, "客户分类")));
        customer.setCompanyName(cellText(row, headerMap, "公司全称"));
        customer.setLegalPerson(cellText(row, headerMap, "法定代表人"));
        customer.setTaxNum(cellText(row, headerMap, "纳税人识别号"));
        customer.setCustomerLevel(cellText(row, headerMap, "客户等级"));
        customer.setContacts(cellText(row, headerMap, "联系人"));
        customer.setMobile(cellText(row, headerMap, "手机号码"));
        customer.setPhone(cellText(row, headerMap, "联系电话"));
        customer.setEmail(cellText(row, headerMap, "电子邮箱"));
        customer.setFax(cellText(row, headerMap, "传真"));
        customer.setAddress(cellText(row, headerMap, "地址"));
        customer.setPostCode(cellText(row, headerMap, "邮政编码"));
        customer.setBankName(cellText(row, headerMap, "开户行"));
        customer.setAccountNumber(cellText(row, headerMap, "银行账号"));
        customer.setBeginNeedGet(cellDecimal(row, headerMap, "期初应收"));
        customer.setTaxRate(cellDecimal(row, headerMap, "税率"));
        customer.setRemark(cellText(row, headerMap, "备注"));
        customer.setSort(cellInteger(row, headerMap, "排序"));
        customer.setEnabled(parseEnabled(cellText(row, headerMap, "状态")));
        normalizeAndValidate(customer);

        Long tenantId = currentTenantId();
        if (customer.getCustomerNo() != null) {
            checkLength("客户编号", customer.getCustomerNo(), 50);
            if (customerMapper.countByCustomerNo(tenantId, customer.getCustomerNo(), null) > 0) {
                throw badRequest("客户编号已存在");
            }
        }
        checkNameUnique(tenantId, customer.getName(), null);
        customer.setSort(resolveSort(tenantId, customer.getSort(), null, null));

        LocalDateTime now = LocalDateTime.now();
        Long userId = currentUserId();
        customer.setTenantId(tenantId);
        customer.setCreatedBy(userId);
        customer.setUpdatedBy(userId);
        customer.setCreateTime(now);
        customer.setUpdateTime(now);
        customerMapper.insert(customer);
        generateCustomerNoIfAbsent(customer);
    }

    @Override
    public byte[] importTemplate() {
        String[] headers = EXCEL_HEADERS.clone();
        headers[0] = "客户名称*";
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSSFSheet sheet = workbook.createSheet("客户导入模板");
            ExcelStyles styles = new ExcelStyles(workbook);
            styles.writeHeader(sheet, headers);
            styles.layout(sheet, EXCEL_WIDTHS);

            XSSFRow sample = sheet.createRow(1);
            setText(sample, 0, "示例客户", styles.text());
            setText(sample, 1, "", styles.text());
            setText(sample, 2, "企业客户", styles.center());
            setText(sample, 3, "零售散客", styles.center());
            setText(sample, 4, "示例网络科技有限公司", styles.text());
            setText(sample, 5, "张三", styles.text());
            setText(sample, 6, "91330106MA27X0K43A", styles.text());
            setText(sample, 7, "普通", styles.center());
            setText(sample, 8, "李四", styles.text());
            setText(sample, 9, "13800000000", styles.text());
            setText(sample, 10, "0571-00000000", styles.text());
            setText(sample, 11, "demo@example.com", styles.text());
            setText(sample, 12, "", styles.text());
            setText(sample, 13, "杭州市示例路1号", styles.text());
            setText(sample, 14, "310000", styles.center());
            setText(sample, 15, "示例银行", styles.text());
            setText(sample, 16, "3301000000000000", styles.text());
            setDecimal(sample, 17, BigDecimal.ZERO, styles.amount());
            setDecimal(sample, 18, new BigDecimal("13"), styles.quantity());
            setText(sample, 19, "示例行，导入前请删除", styles.text());
            setInteger(sample, 20, 0, styles.center());
            setText(sample, 21, "启用", styles.center());

            XSSFSheet help = workbook.createSheet("填写说明");
            String[][] notes = {
                    {"字段", "是否必填", "说明"},
                    {"客户名称", "必填", "租户内唯一；与已有客户重复时该行失败"},
                    {"客户编号", "选填", "留空由后端生成 KH+至少6位数字；填写则保留旧编号，重复时该行失败"},
                    {"客户类型", "选填", "企业客户/个人客户，也支持1/2；留空默认企业客户"},
                    {"客户分类", "选填", "零售散客/经销商/企业大客户/内部门店；留空默认零售散客"},
                    {"公司全称", "条件必填", "企业客户填写税号时必填；个人客户自动清空"},
                    {"法定代表人/税号", "选填", "仅企业客户有效；个人客户自动清空，税号须为18位统一社会信用代码"},
                    {"客户等级", "选填", "普通/银卡/金卡/钻石，留空默认普通"},
                    {"期初应收", "选填", "最多6位小数，留空默认0"},
                    {"税率(%)", "选填", "0到100，最多4位小数；个人客户也允许保留税率"},
                    {"排序", "选填", "整数，租户内不能重复；留空自动排到末尾"},
                    {"状态", "选填", "启用/停用，也支持1/0；留空默认启用"},
                    {"导入规则", "—", "只新增、不更新；编号或名称重复均失败，坏行不影响其他行"}
            };
            for (int r = 0; r < notes.length; r++) {
                XSSFRow row = help.createRow(r);
                for (int c = 0; c < notes[r].length; c++) {
                    CellStyle style = r == 0 ? styles.header() : (c == 1 ? styles.center() : styles.text());
                    setText(row, c, notes[r][c], style);
                }
            }
            help.setColumnWidth(0, 28 * 256);
            help.setColumnWidth(1, 12 * 256);
            help.setColumnWidth(2, 85 * 256);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("生成客户导入模板失败", e);
        }
    }

    private Customer fromDTO(CustomerSaveDTO dto) {
        if (dto == null) {
            throw badRequest("客户信息不能为空");
        }
        Customer customer = new Customer();
        customer.setName(dto.getName());
        customer.setCustomerType(dto.getCustomerType());
        customer.setCustomerCategory(dto.getCustomerCategory());
        customer.setCompanyName(dto.getCompanyName());
        customer.setLegalPerson(dto.getLegalPerson());
        customer.setContacts(dto.getContacts());
        customer.setMobile(dto.getMobile());
        customer.setPhone(dto.getPhone());
        customer.setFax(dto.getFax());
        customer.setEmail(dto.getEmail());
        customer.setTaxNum(dto.getTaxNum());
        customer.setTaxRate(dto.getTaxRate());
        customer.setCustomerLevel(dto.getCustomerLevel());
        customer.setBankName(dto.getBankName());
        customer.setAccountNumber(dto.getAccountNumber());
        customer.setAddress(dto.getAddress());
        customer.setPostCode(dto.getPostCode());
        customer.setBeginNeedGet(dto.getBeginNeedGet());
        customer.setSort(dto.getSort());
        customer.setEnabled(dto.getEnabled());
        customer.setRemark(dto.getRemark());
        return customer;
    }

    /** 后端统一裁剪、补默认值并按主体类型清理字段，页面与 Excel 共用。 */
    private void normalizeAndValidate(Customer customer) {
        customer.setName(trimToNull(customer.getName()));
        if (customer.getName() == null) {
            throw badRequest("客户名称不能为空");
        }
        String type = trimToNull(customer.getCustomerType());
        type = type == null ? "1" : type;
        if (!"1".equals(type) && !"2".equals(type)) {
            throw badRequest("客户类型只能是1（企业客户）或2（个人客户）");
        }
        customer.setCustomerType(type);
        String category = trimToNull(customer.getCustomerCategory());
        category = category == null ? "RETAIL" : category.toUpperCase(Locale.ROOT);
        if (!CUSTOMER_CATEGORIES.contains(category)) {
            throw badRequest("客户分类只能是零售散客、经销商、企业大客户或内部门店");
        }
        customer.setCustomerCategory(category);
        customer.setCompanyName(trimToNull(customer.getCompanyName()));
        customer.setLegalPerson(trimToNull(customer.getLegalPerson()));
        customer.setContacts(trimToNull(customer.getContacts()));
        customer.setMobile(trimToNull(customer.getMobile()));
        customer.setPhone(trimToNull(customer.getPhone()));
        customer.setFax(trimToNull(customer.getFax()));
        customer.setEmail(trimToNull(customer.getEmail()));
        customer.setTaxNum(trimToNull(customer.getTaxNum()));
        customer.setCustomerLevel(trimToNull(customer.getCustomerLevel()));
        customer.setBankName(trimToNull(customer.getBankName()));
        customer.setAccountNumber(trimToNull(customer.getAccountNumber()));
        customer.setAddress(trimToNull(customer.getAddress()));
        customer.setPostCode(trimToNull(customer.getPostCode()));
        customer.setRemark(trimToNull(customer.getRemark()));

        if ("2".equals(type)) {
            customer.setCompanyName(null);
            customer.setLegalPerson(null);
            customer.setTaxNum(null);
        } else if (customer.getTaxNum() != null) {
            String taxNum = customer.getTaxNum().toUpperCase(Locale.ROOT);
            if (!TAX_NUM_PATTERN.matcher(taxNum).matches()) {
                throw badRequest("纳税人识别号格式不正确（应为18位统一社会信用代码）");
            }
            if (customer.getCompanyName() == null) {
                throw badRequest("已填写纳税人识别号，必须同时填写公司全称（开票抬头）");
            }
            customer.setTaxNum(taxNum);
        }

        checkLength("客户名称", customer.getName(), 100);
        checkLength("公司全称", customer.getCompanyName(), 200);
        checkLength("法定代表人", customer.getLegalPerson(), 50);
        checkLength("联系人", customer.getContacts(), 50);
        checkLength("手机号码", customer.getMobile(), 30);
        checkLength("联系电话", customer.getPhone(), 30);
        checkLength("传真", customer.getFax(), 30);
        checkLength("电子邮箱", customer.getEmail(), 100);
        checkLength("纳税人识别号", customer.getTaxNum(), 18);
        checkLength("客户等级", customer.getCustomerLevel(), 20);
        checkLength("开户行", customer.getBankName(), 100);
        checkLength("银行账号", customer.getAccountNumber(), 50);
        checkLength("地址", customer.getAddress(), 255);
        checkLength("邮政编码", customer.getPostCode(), 10);
        checkLength("备注", customer.getRemark(), 500);

        if (customer.getCustomerLevel() == null) {
            customer.setCustomerLevel("普通");
        } else if (!CUSTOMER_LEVELS.contains(customer.getCustomerLevel())) {
            throw badRequest("客户等级只能是普通、银卡、金卡或钻石");
        }
        if (customer.getTaxRate() == null) {
            customer.setTaxRate(BigDecimal.ZERO);
        }
        checkDecimal("税率", customer.getTaxRate(), 3, 4);
        if (customer.getTaxRate().compareTo(BigDecimal.ZERO) < 0
                || customer.getTaxRate().compareTo(new BigDecimal("100")) > 0) {
            throw badRequest("税率必须在0到100之间");
        }
        if (customer.getBeginNeedGet() == null) {
            customer.setBeginNeedGet(BigDecimal.ZERO);
        }
        checkDecimal("期初应收", customer.getBeginNeedGet(), 18, 6);
        // 排序留空不在这里补 0，保存时统一按「留空自动排到末尾」处理
        if (customer.getEnabled() == null) {
            customer.setEnabled(Boolean.TRUE);
        }
    }

    private void checkNameUnique(Long tenantId, String name, Long excludeId) {
        if (customerMapper.countByName(tenantId, name, excludeId) > 0) {
            throw badRequest("客户名称已存在");
        }
    }

    /** 租户内排序：留空沿用原值或排到末尾，填写则不能重复 */
    private int resolveSort(Long tenantId, Integer sort, Long excludeId, Integer fallback) {
        int finalSort = sort != null ? sort : (fallback != null ? fallback : customerMapper.selectMaxSort(tenantId) + 1);
        if (finalSort < 0) {
            throw badRequest("排序值不能小于0");
        }
        if (customerMapper.countBySort(tenantId, finalSort, excludeId) > 0) {
            throw badRequest("排序值 " + finalSort + " 已被其他客户占用，请使用其他值");
        }
        return finalSort;
    }

    @Override
    @Transactional
    public Long findOrCreateChannelCustomer(String channel, String account, String accountName) {
        String channelValue = trimToNull(channel);
        channelValue = channelValue == null ? null : channelValue.toUpperCase(Locale.ROOT);
        if (channelValue == null || !CHANNEL_VALUES.contains(channelValue)) {
            throw badRequest("渠道只能是电商、门店或手工");
        }
        String accountValue = trimToNull(account);
        if (accountValue == null) {
            throw badRequest("渠道账号不能为空");
        }
        if (accountValue.length() > 128) {
            throw badRequest("渠道账号长度不能超过128个字符");
        }

        Long bound = customerChannelMapper.selectCustomerIdByAccount(currentTenantId(), channelValue, accountValue);
        if (bound != null) {
            return bound;
        }

        Customer customer = new Customer();
        customer.setTenantId(currentTenantId());
        customer.setCustomerType("2");
        customer.setCustomerCategory("RETAIL");
        customer.setName(buildChannelCustomerName(channelValue, accountValue));
        customer.setCustomerLevel("普通");
        customer.setTaxRate(BigDecimal.ZERO);
        customer.setBeginNeedGet(BigDecimal.ZERO);
        customer.setSort(customerMapper.selectMaxSort(currentTenantId()) + 1);
        customer.setEnabled(Boolean.TRUE);
        customer.setRemark("渠道同步自动建档");
        customer.setCreateTime(LocalDateTime.now());
        customer.setUpdateTime(LocalDateTime.now());
        customerMapper.insert(customer);
        generateCustomerNoIfAbsent(customer);

        CustomerChannel binding = new CustomerChannel();
        binding.setTenantId(currentTenantId());
        binding.setCustomerId(customer.getId());
        binding.setChannel(channelValue);
        binding.setChannelAccount(accountValue);
        binding.setChannelAccountName(trimToNull(accountName));
        binding.setRemark("渠道同步自动建档");
        binding.setEnabled(Boolean.TRUE);
        customerChannelMapper.insert(binding);
        return customer.getId();
    }

    /** 自动建档名称固定「渠道标签 + 账号」，重名时追加序号，避免 uk_tenant_name 冲突。 */
    private String buildChannelCustomerName(String channel, String account) {
        String label = switch (channel) {
            case "POS" -> "门店客户 ";
            case "MANUAL" -> "手工客户 ";
            default -> "电商用户 ";
        };
        String base = label + account;
        if (base.length() > 100) {
            base = base.substring(0, 100);
        }
        String name = base;
        int seq = 2;
        while (customerMapper.countByName(currentTenantId(), name, null) > 0) {
            String suffix = "(" + seq + ")";
            int keep = Math.min(base.length(), 100 - suffix.length());
            name = base.substring(0, keep) + suffix;
            seq++;
        }
        return name;
    }

    private Customer getExisting(Long id) {
        Customer customer = customerMapper.selectById(currentTenantId(), id);
        if (customer == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "客户不存在或已删除");
        }
        return customer;
    }

    /** 用自增ID生成编号，天然避免并发取号重复；编号不允许通过普通保存接口修改。 */
    private void generateCustomerNoIfAbsent(Customer customer) {
        if (customer.getCustomerNo() != null) {
            return;
        }
        String customerNo = String.format("KH%06d", customer.getId());
        int updated = customerMapper.updateCustomerNo(customer.getTenantId(), customer.getId(), customerNo);
        if (updated != 1) {
            throw new IllegalStateException("生成客户编号失败");
        }
        customer.setCustomerNo(customerNo);
    }

    private CustomerQueryDTO normalizeQuery(CustomerQueryDTO query) {
        CustomerQueryDTO condition = query == null ? new CustomerQueryDTO() : query;
        condition.setKeyword(trimToNull(condition.getKeyword()));
        condition.setCustomerType(trimToNull(condition.getCustomerType()));
        condition.setCustomerCategory(trimToNull(condition.getCustomerCategory()));
        condition.setCustomerLevel(trimToNull(condition.getCustomerLevel()));
        return condition;
    }

    private CustomerDetailVO toDetailVO(Customer customer) {
        CustomerDetailVO vo = new CustomerDetailVO();
        vo.setId(customer.getId());
        vo.setCustomerNo(customer.getCustomerNo());
        vo.setCustomerType(customer.getCustomerType());
        vo.setCustomerCategory(customer.getCustomerCategory());
        vo.setName(customer.getName());
        vo.setCompanyName(customer.getCompanyName());
        vo.setLegalPerson(customer.getLegalPerson());
        vo.setContacts(customer.getContacts());
        vo.setMobile(customer.getMobile());
        vo.setPhone(customer.getPhone());
        vo.setFax(customer.getFax());
        vo.setEmail(customer.getEmail());
        vo.setTaxNum(customer.getTaxNum());
        vo.setTaxRate(customer.getTaxRate());
        vo.setCustomerLevel(customer.getCustomerLevel());
        vo.setBankName(customer.getBankName());
        vo.setAccountNumber(customer.getAccountNumber());
        vo.setAddress(customer.getAddress());
        vo.setPostCode(customer.getPostCode());
        vo.setBeginNeedGet(customer.getBeginNeedGet());
        vo.setSort(customer.getSort());
        vo.setEnabled(customer.getEnabled());
        vo.setRemark(customer.getRemark());
        vo.setCreateTime(customer.getCreateTime());
        vo.setUpdateTime(customer.getUpdateTime());
        return vo;
    }

    private void writeCustomerRow(XSSFRow row, Customer customer, ExcelStyles styles) {
        setText(row, 0, nullToEmpty(customer.getName()), styles.text());
        setText(row, 1, nullToEmpty(customer.getCustomerNo()), styles.text());
        setText(row, 2, "2".equals(customer.getCustomerType()) ? "个人客户" : "企业客户", styles.center());
        setText(row, 3, categoryLabel(customer.getCustomerCategory()), styles.center());
        setText(row, 4, nullToEmpty(customer.getCompanyName()), styles.text());
        setText(row, 5, nullToEmpty(customer.getLegalPerson()), styles.text());
        setText(row, 6, nullToEmpty(customer.getTaxNum()), styles.text());
        setText(row, 7, nullToEmpty(customer.getCustomerLevel()), styles.center());
        setText(row, 8, nullToEmpty(customer.getContacts()), styles.text());
        setText(row, 9, nullToEmpty(customer.getMobile()), styles.text());
        setText(row, 10, nullToEmpty(customer.getPhone()), styles.text());
        setText(row, 11, nullToEmpty(customer.getEmail()), styles.text());
        setText(row, 12, nullToEmpty(customer.getFax()), styles.text());
        setText(row, 13, nullToEmpty(customer.getAddress()), styles.text());
        setText(row, 14, nullToEmpty(customer.getPostCode()), styles.text());
        setText(row, 15, nullToEmpty(customer.getBankName()), styles.text());
        setText(row, 16, nullToEmpty(customer.getAccountNumber()), styles.text());
        setDecimal(row, 17, customer.getBeginNeedGet(), styles.amount());
        setDecimal(row, 18, customer.getTaxRate(), styles.quantity());
        setText(row, 19, nullToEmpty(customer.getRemark()), styles.text());
        setInteger(row, 20, customer.getSort(), styles.center());
        setText(row, 21, Boolean.FALSE.equals(customer.getEnabled()) ? "停用" : "启用", styles.center());
    }

    /** 客户分类同时接受英文枚举与中文名称，留空交给 normalize 补默认值。 */
    private String parseCustomerCategory(String text) {
        String value = trimToNull(text);
        if (value == null) {
            return null;
        }
        String upper = value.toUpperCase(Locale.ROOT);
        if (CUSTOMER_CATEGORIES.contains(upper)) {
            return upper;
        }
        return switch (value) {
            case "零售散客", "零售" -> "RETAIL";
            case "经销商", "批发客户", "批发" -> "WHOLESALE";
            case "企业大客户" -> "CORP";
            case "内部门店", "内部客户" -> "INTERNAL";
            default -> throw badRequest("客户分类只能填零售散客、经销商、企业大客户或内部门店");
        };
    }

    private String categoryLabel(String category) {
        if (category == null) {
            return "零售散客";
        }
        return switch (category) {
            case "WHOLESALE" -> "经销商";
            case "CORP" -> "企业大客户";
            case "INTERNAL" -> "内部门店";
            default -> "零售散客";
        };
    }

    private String parseCustomerType(String text) {
        String value = trimToNull(text);
        if (value == null || "1".equals(value) || "企业".equals(value) || "企业客户".equals(value)) {
            return "1";
        }
        if ("2".equals(value) || "个人".equals(value) || "个人客户".equals(value)) {
            return "2";
        }
        throw badRequest("客户类型只能填企业客户或个人客户");
    }

    private Boolean parseEnabled(String text) {
        String value = trimToNull(text);
        if (value == null || "1".equals(value) || "启用".equals(value) || "true".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if ("0".equals(value) || "停用".equals(value) || "禁用".equals(value)
                || "false".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        throw badRequest("状态只能填启用或停用");
    }

    private XSSFCell cellAt(XSSFRow row, Map<String, Integer> headerMap, String header) {
        Integer index = headerMap.get(header);
        return index == null ? null : row.getCell(index);
    }

    private String cellText(XSSFRow row, Map<String, Integer> headerMap, String header) {
        return cellText(cellAt(row, headerMap, header));
    }

    private BigDecimal cellDecimal(XSSFRow row, Map<String, Integer> headerMap, String header) {
        return cellDecimal(cellAt(row, headerMap, header));
    }

    private Integer cellInteger(XSSFRow row, Map<String, Integer> headerMap, String header) {
        return cellInteger(cellAt(row, headerMap, header), header);
    }

    private String cellText(XSSFCell cell) {
        if (cell == null) {
            return "";
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> cell.getBooleanCellValue() ? "1" : "0";
            case FORMULA -> switch (cell.getCachedFormulaResultType()) {
                case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
                case STRING -> cell.getStringCellValue();
                case BOOLEAN -> cell.getBooleanCellValue() ? "1" : "0";
                default -> "";
            };
            default -> "";
        };
    }

    private BigDecimal cellDecimal(XSSFCell cell) {
        String text = trimToNull(cellText(cell));
        if (text == null) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("数值格式错误：" + text);
        }
    }

    private Integer cellInteger(XSSFCell cell, String fieldName) {
        String text = trimToNull(cellText(cell));
        if (text == null) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + "必须为整数");
        }
    }

    private boolean isEmptyRow(XSSFRow row) {
        if (row == null) {
            return true;
        }
        for (int i = 0; i < row.getLastCellNum(); i++) {
            if (trimToNull(cellText(row.getCell(i))) != null) {
                return false;
            }
        }
        return true;
    }

    private void checkLength(String fieldName, String value, int maxLength) {
        if (value != null && value.length() > maxLength) {
            throw badRequest(fieldName + "不能超过" + maxLength + "个字符");
        }
    }

    private void checkDecimal(String fieldName, BigDecimal value, int integerDigits, int fractionDigits) {
        BigDecimal normalized = value.stripTrailingZeros();
        int scale = Math.max(normalized.scale(), 0);
        int integer = normalized.precision() - normalized.scale();
        if (scale > fractionDigits || integer > integerDigits) {
            throw badRequest(fieldName + "数值精度不正确");
        }
    }

    private void setText(XSSFRow row, int index, String value, CellStyle style) {
        XSSFCell cell = row.createCell(index);
        cell.setCellStyle(style);
        cell.setCellValue(value);
    }

    private void setDecimal(XSSFRow row, int index, BigDecimal value, CellStyle style) {
        XSSFCell cell = row.createCell(index);
        cell.setCellStyle(style);
        if (value != null) {
            cell.setCellValue(value.doubleValue());
        }
    }

    private void setInteger(XSSFRow row, int index, Integer value, CellStyle style) {
        XSSFCell cell = row.createCell(index);
        cell.setCellStyle(style);
        if (value != null) {
            cell.setCellValue(value);
        }
    }

    private String importErrorMessage(Exception e) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? "数据格式或内容不正确" : message;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    /** 当前单租户运行，恒为0；不接受前端传值。 */
    private Long currentTenantId() {
        return 0L;
    }

    /** 与现有商品域一致，登录人上下文接入后再补。 */
    private Long currentUserId() {
        return null;
    }
}
