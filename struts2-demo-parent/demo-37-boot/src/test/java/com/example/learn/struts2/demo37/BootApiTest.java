package com.example.learn.struts2.demo37;

import org.apache.struts2.boot.ActionDefinition;
import org.apache.struts2.boot.ActionRegistry;
import org.apache.struts2.boot.BootSettings;
import org.apache.struts2.boot.HttpMethods;
import org.apache.struts2.boot.NamespaceActions;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Struts Boot 的<b>纯 Java API</b>用例 —— 跨平台可运行。
 *
 * <p>断言依据来自 {@code struts2-boot-starter-7.5.1.jar} 的字节码：
 * <ul>
 *   <li>{@code ActionRegistry.action(String, Class)} 返回 {@code ActionDefinition}；</li>
 *   <li>{@code ActionDefinition.success(String)} 注册名为 {@code success} 的结果；</li>
 *   <li>{@code ActionDefinition.httpMethods(HttpMethod...)} 记录允许的 HTTP 方法；</li>
 *   <li>{@code BootSettings.load(String[])} 解析 {@code --key=value} 命令行参数，
 *       端口默认 8080。</li>
 * </ul>
 *
 * <p><b>为什么没有「启动内嵌 Tomcat」的用例？</b>
 * 见 {@link BootServerTest} —— 那是 Windows 上的已知限制。
 */
public class BootApiTest {

    @Test
    public void testActionRegistryRegistersAction() {
        ActionRegistry registry = new ActionRegistry();
        ActionDefinition definition = registry.action("hello", GreeterAction.class)
                .success("hello.ftl");

        assertEquals("hello", definition.name());
        assertEquals(GreeterAction.class, definition.actionClass());
        assertTrue(definition.results().containsKey("success"));
        // ResultDefinition 是 record，访问器是 value()（不是 location()）
        assertEquals("hello.ftl", definition.results().get("success").value());
    }

    @Test
    public void testNamespaceAndHttpMethods() {
        ActionRegistry registry = new ActionRegistry();
        // NamespaceActions.action(...) 返回 ActionDefinition，所以要用块 lambda 注册多个 action
        registry.namespace("/orders", ns -> {
            ns.action("save", OrderSaveAction.class)
                    .method("execute")
                    .httpMethods(HttpMethods.POST, HttpMethods.PUT)
                    .result("input", "orders/edit.ftl")
                    .redirectAction("success", "list");
        });

        Optional<NamespaceActions> namespace = registry.namespaces().stream()
                .filter(ns -> "/orders".equals(ns.namespace()))
                .findFirst();
        assertTrue(namespace.isPresent(), "应注册出 /orders 命名空间");

        ActionDefinition definition = namespace.get().actions().iterator().next();
        assertEquals("save", definition.name());
        assertEquals("execute", definition.methodName());
        assertTrue(definition.httpMethodSet().contains(HttpMethods.POST));
        assertTrue(definition.httpMethodSet().contains(HttpMethods.PUT));
        assertTrue(definition.httpMethodSet().size() == 2, "只应有两个允许的方法");
    }

    @Test
    public void testBootSettingsDefaultsAndOverrides() {
        // 默认端口 8080（实测 BootSettings 字节码：merged.getProperty(PORT_KEY, "8080")）
        BootSettings defaults = BootSettings.load(new String[]{});
        assertEquals(8080, defaults.port());
        assertEquals("", defaults.contextPath());
        assertTrue(defaults.address().isEmpty(), "默认不限制监听地址");

        // 命令行覆盖
        BootSettings overridden = BootSettings.load(new String[]{
                "--struts.boot.port=9090",
                "--struts.boot.address=127.0.0.1",
                "--struts.boot.context-path=/boot"});
        assertEquals(9090, overridden.port());
        assertEquals("127.0.0.1", overridden.address().orElse(null));
        assertEquals("/boot", overridden.contextPath());
    }

    @Test
    public void testHttpMethodsConstants() {
        // HttpMethods 是个常量持有类（不是枚举），共 7 个 HTTP 方法常量
        assertEquals(7, java.util.Arrays.stream(HttpMethods.class.getFields())
                .filter(f -> f.getType() == org.apache.struts2.interceptor.httpmethod.HttpMethod.class)
                .count());
        assertEquals(org.apache.struts2.interceptor.httpmethod.HttpMethod.GET, HttpMethods.GET);
        assertEquals(org.apache.struts2.interceptor.httpmethod.HttpMethod.POST, HttpMethods.POST);
    }
}
