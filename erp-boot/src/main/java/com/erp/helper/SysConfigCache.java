package com.erp.helper;

import com.erp.mapper.SysConfigMapper;
import com.erp.vo.SysConfigVO;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 配置内存缓存。
 *
 * <p>业务代码统一从这里读配置，禁止直接查 sys_config 表；
 * 保存配置后由 SysConfigService 调 refresh() 刷新。
 */
@Component
public class SysConfigCache {

    public static final String GROUP_SYSTEM = "SYSTEM";
    public static final String GROUP_PLATFORM = "PLATFORM";

    @Resource
    private SysConfigMapper sysConfigMapper;

    /** key = config_group + ":" + config_key */
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    @PostConstruct
    public void load() {
        refresh();
    }

    public void refresh() {
        Map<String, String> latest = new ConcurrentHashMap<>();
        for (SysConfigVO item : sysConfigMapper.selectAll()) {
            latest.put(item.getConfigGroup() + ":" + item.getConfigKey(), item.getConfigValue());
        }
        cache.clear();
        cache.putAll(latest);
    }

    public String getString(String configKey, String defaultValue) {
        String value = cache.get(GROUP_SYSTEM + ":" + configKey);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public boolean getBool(String configKey, boolean defaultValue) {
        String value = cache.get(GROUP_SYSTEM + ":" + configKey);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return "true".equalsIgnoreCase(value.trim()) || "1".equals(value.trim());
    }

    public int getInt(String configKey, int defaultValue) {
        String value = cache.get(GROUP_SYSTEM + ":" + configKey);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public String getPlatform(String configKey, String defaultValue) {
        String value = cache.get(GROUP_PLATFORM + ":" + configKey);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
