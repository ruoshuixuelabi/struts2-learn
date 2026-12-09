package com.example.learn.struts2.demo37;

import org.apache.struts2.boot.ActionRegistry;
import org.apache.struts2.boot.HttpMethods;
import org.apache.struts2.boot.StrutsBoot;
import org.apache.struts2.boot.StrutsBootApplication;

/**
 * Struts Boot 应用入口（WW-5791，7.5.0 引入，官方标注 <b>experimental</b>）。
 *
 * <p>与传统的 Struts web 应用最大的不同：
 * <ul>
 *   <li><b>没有 {@code web.xml}，没有 {@code struts.xml}</b> —— Action 用
 *       {@link ActionRegistry} 在代码里编程式注册；</li>
 *   <li><b>内嵌 Tomcat</b> —— 由 {@code struts2-boot-starter} 自带，
 *       不需要外部 Servlet 容器；</li>
 *   <li><b>从 {@code main()} 启动</b> —— 可以打成可执行 jar；</li>
 *   <li><b>视图只有 FreeMarker</b> —— classpath {@code templates/} 下的 {@code .ftl}。</li>
 * </ul>
 *
 * <h3>⚠️ Windows 上的已知限制</h3>
 * <p>{@code StrutsBootServer.createBaseDir()} 在非 POSIX 平台（Windows）上会调用
 * {@code File.setWritable(true, true)}，而该方法<b>对目录恒返回 false</b>
 * （实测 Windows 11 + JDK 21），于是抛出
 * {@code ConfigurationException: Cannot restrict the Tomcat base directory to its owner}。
 * ⇒ <b>Windows 上无法用 Struts Boot 启动内嵌容器</b>（上游 CI 只跑 ubuntu，未覆盖此路径）。
 * 本 demo 的纯 Java API 用例可在任何平台运行；启动内嵌容器的用例仅在 Linux/macOS 生效。
 *
 * <h3>运行方式</h3>
 * <pre>{@code
 * # 默认 8080 端口
 * mvn -pl demo-37-boot exec:java
 *
 * # 指定端口与监听地址
 * mvn -pl demo-37-boot exec:java -Dexec.args="--struts.boot.port=9090 --struts.boot.address=127.0.0.1"
 *
 * # 然后访问 http://localhost:8080/hello.action
 * }</pre>
 */
public class GreeterApp implements StrutsBootApplication {

    public static void main(String[] args) {
        // 阻塞式启动，直到进程被终止
        StrutsBoot.run(GreeterApp.class, args);
    }

    @Override
    public void actions(ActionRegistry registry) {
        // 根命名空间下的 hello action
        registry.action("hello", GreeterAction.class)
                .success("hello.ftl");

        // 命名空间 + 限定 HTTP 方法 + 多个结果
        // 注意：NamespaceActions.action(...) 返回的是 ActionDefinition 而不是
        // NamespaceActions，所以同一个命名空间里注册多个 action 必须用【块 lambda】，
        // 不能像 ActionRegistry.action(...) 那样链式写下去。
        registry.namespace("/orders", orders -> {
            orders.action("list", OrderListAction.class)
                    .httpMethods(HttpMethods.GET)
                    .success("orders/list.ftl");
            orders.action("save", OrderSaveAction.class)
                    .method("execute")
                    .httpMethods(HttpMethods.POST)
                    .result("input", "orders/edit.ftl")
                    .redirectAction("success", "list");
        });
    }
}
