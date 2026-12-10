package com.erp.demo.controller;

import com.erp.common.result.Result;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CPU 高占用演示：请求这个接口，线程会一直跑满 CPU 不返回。
 *
 * <p>用来在生产上演练「CPU 高 → jstack 定位到代码行」的排查动作。
 * 因为是死循环，线程永不结束，任何时候抓栈都能抓到它。
 *
 * <p>默认关闭。演练步骤：
 * <pre>
 * 1. 打开开关：.env 里 DEMO_CPU_LOAD_ENABLED=true 后 docker compose up -d --force-recreate erp-boot
 * 2. 触发：curl "http://127.0.0.1:8082/api/demo/burn"
 * 3. 定位：jstack &lt;pid&gt; | grep -A20 "nid=0x&lt;TID转十六进制&gt;"
 * 4. 收尾：kill 该线程或重启容器
 * </pre>
 */
@RestController
@RequestMapping("/api/demo")
@ConditionalOnProperty(prefix = "demo.cpu", name = "load.enabled", havingValue = "true")
public class CpuLoadDemoController {

    @GetMapping("/burn")
    public Result<String> burn() {
        while (true) {
            // 这里就是 jstack 会定位到的那一行
            Math.sqrt(System.nanoTime());
        }
    }
}
