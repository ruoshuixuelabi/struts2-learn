package com.example.learn.struts2.demo37;

/**
 * Struts Boot 的示例 Action。
 *
 * <p>Struts Boot 的 Action 就是普通 POJO —— 不需要实现 {@code Action} 接口，
 * 也不需要继承 {@code ActionSupport}：框架按 {@code ActionRegistry} 里登记的名字调用
 * {@code execute()}（或 {@code ActionDefinition.method(...)} 指定的方法）。
 *
 * <p>视图用 FreeMarker：文件放在 classpath 的 {@code templates/} 目录下，
 * 扩展名 {@code .ftl}（实测 {@code RegistryConfigurationProvider} 里
 * {@code TEMPLATE_ROOT = "templates/"}、result 类型为 {@code freemarker}）。
 */
public class GreeterAction {

    private String name = "World";

    public String execute() {
        return "success";
    }

    public String getGreeting() {
        return "Hello, " + name + "!";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
