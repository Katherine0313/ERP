package com.erp.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** 防止新增接口漏标中文注解，导致 Swagger 回退成英文方法名/类名。 */
class ControllerSwaggerAnnotationTest {

    private static final Pattern CJK = Pattern.compile("[\\u4e00-\\u9fa5]");

    @Test
    void everyControllerAndEndpointShouldHaveChineseSwaggerAnnotation() {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        Set<BeanDefinition> definitions = scanner.findCandidateComponents("com.erp");
        List<String> missingOperations = new ArrayList<>();
        List<String> missingTags = new ArrayList<>();

        for (BeanDefinition definition : definitions) {
            Class<?> controller = load(definition);

            Tag tag = AnnotatedElementUtils.findMergedAnnotation(controller, Tag.class);
            if (tag == null || !hasChinese(tag.name())) {
                missingTags.add(controller.getSimpleName());
            }

            for (Method method : controller.getDeclaredMethods()) {
                // @GetMapping 等组合注解均由 @RequestMapping 元注解标记，这里一并覆盖
                if (!AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class)) {
                    continue;
                }
                Operation operation = AnnotatedElementUtils.findMergedAnnotation(method, Operation.class);
                if (operation == null || !hasChinese(operation.summary())) {
                    missingOperations.add(controller.getSimpleName() + "#" + method.getName());
                }
            }
        }

        assertTrue(missingTags.isEmpty(), "以下 Controller 缺少中文 @Tag: " + missingTags);
        assertTrue(missingOperations.isEmpty(),
                "以下接口缺少中文 @Operation 摘要，Swagger 会显示英文方法名: " + missingOperations);
    }

    private static boolean hasChinese(String text) {
        return text != null && CJK.matcher(text).find();
    }

    private static Class<?> load(BeanDefinition definition) {
        try {
            return Class.forName(definition.getBeanClassName());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("无法加载 Controller: " + definition.getBeanClassName(), e);
        }
    }
}
