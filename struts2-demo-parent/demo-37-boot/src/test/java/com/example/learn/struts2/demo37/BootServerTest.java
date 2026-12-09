package com.example.learn.struts2.demo37;

import org.apache.struts2.boot.StrutsBoot;
import org.apache.struts2.boot.StrutsBootServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Struts Boot 的<b>服务端启动</b>用例。
 *
 * <h3>⚠️ 只在 POSIX 平台（Linux / macOS）运行</h3>
 * <p>{@code StrutsBootServer.createBaseDir()} 在非 POSIX 平台会走这段：
 * <pre>{@code
 * File dir = Files.createTempDirectory(prefix).toFile();
 * if (!dir.setReadable(true, true) || !dir.setWritable(true, true) || !dir.setExecutable(true, true)) {
 *     Files.delete(dir.toPath());
 *     throw new ConfigurationException("Cannot restrict the Tomcat base directory to its owner: " + dir);
 * }
 * }</pre>
 *
 * <p>实测（Windows 11 + JDK 21）：{@code File.setWritable(true, true)}
 * <b>对目录恒返回 false</b>（对文件返回 true），于是必然抛异常。
 * 上游 CI（{@code maven.yml}）的矩阵是 {@code runs-on: ubuntu-latest}，未覆盖 Windows。
 *
 * <p>⇒ Windows 上本用例被 {@link EnabledOnOs} 跳过，这是**已知限制**而非缺陷。
 * 纯 Java API 部分见 {@link BootApiTest}，那里跨平台都能跑。
 */
@EnabledOnOs({OS.LINUX, OS.MAC})
public class BootServerTest {

    @Test
    public void testHelloEndpointRendersFreemarkerView() throws Exception {
        try (StrutsBootServer server = StrutsBoot.start(GreeterApp.class, "--struts.boot.port=0")) {
            assertTrue(server.port() > 0, "端口 0 表示随机分配，实际端口应 > 0");
            assertTrue(server.baseUrl().startsWith("http://"));

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(server.baseUrl() + "/hello.action"))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("Hello, World!"),
                    "视图应渲染出 greeting，实际 body: " + response.body());
        }
    }
}
