package com.example.learn.struts2.demo37;

import org.apache.struts2.StrutsJUnit5Test;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 Struts 7.5.x FreeMarker 视图的 <b>HTML 转义行为</b>与 <b>模板目录约定</b>。
 *
 * <p>为什么需要这个测试：Boot 应用里 Action 的字段常常来自请求参数
 * （本 demo 的 {@code name} 就是），而模板里既有 Struts 标签
 * （{@code <@s.property value="greeting"/>}）也有裸 FreeMarker 插值
 * （{@code ${name!"World"}}）。两者是否转义，是安全边界问题。
 *
 * <p>实测结论（Struts 7.5.1）：
 * <ul>
 *   <li>Struts 的 {@code FreemarkerManager} 会设
 *       {@code Configuration.setOutputFormat(HTMLOutputFormat.INSTANCE)}
 *       并开启 auto-escaping ⇒ <b>裸插值 {@code ${x}} 也会被转义</b>；</li>
 *   <li>{@code <s:property>} 的 {@code escapeHtml} 默认就是 {@code true}；</li>
 *   <li>因此模板里<b>不能</b>写 {@code ?html} —— FreeMarker 会直接报错：
 *       “Using ?html (legacy escaping) is not allowed when auto-escaping is on
 *       with a markup output format (HTML)”。</li>
 * </ul>
 */
// GreeterAction 是 Boot 风格的纯 POJO（不实现 Action 接口），所以这里不能用泛型参数
public class FreemarkerEscapingTest extends StrutsJUnit5Test {

    private static final String XSS = "<script>alert(1)</script>";

    @Override
    protected String getConfigPath() {
        return "struts.xml";
    }

    /**
     * 模板目录约定成立：location 写 {@code hello.ftl}，
     * 模板文件放在 classpath 的 {@code templates/} 下就能被找到。
     *
     * <p>（Boot 的 {@code ActionRegistry.success("hello.ftl")} 用的就是这个约定，
     * 上游 {@code apps/boot-hello} 示例也是这个布局。）
     */
    @Test
    public void testTemplateIsFoundUnderTemplatesDirectory() throws Exception {
        request.setParameter("name", "World");
        String body = render("/greet.action");

        assertTrue(body.contains("Hello, World!"),
                "模板应能被找到并渲染，实际输出: " + body);
    }

    /** {@code <@s:property>} 渲染的字段被 HTML 转义。 */
    @Test
    public void testStrutsPropertyTagIsEscaped() throws Exception {
        request.setParameter("name", XSS);
        String body = render("/greet.action");

        assertFalse(body.contains(XSS), "s:property 输出不应包含未转义的脚本: " + body);
        assertTrue(body.contains("&lt;script&gt;"),
                "s:property 输出应包含转义后的内容: " + body);
    }

    /** 裸 FreeMarker 插值 {@code ${name}} 同样被自动转义（Struts 开了 HTML auto-escaping）。 */
    @Test
    public void testRawInterpolationIsAutoEscaped() throws Exception {
        request.setParameter("name", XSS);
        String body = render("/greet.action");

        assertFalse(body.contains(XSS), "裸插值不应包含未转义的脚本: " + body);
        assertTrue(body.contains("&lt;script&gt;"),
                "裸插值应被自动转义: " + body);
    }

    /** 对照组：没有用户输入时，模板正常渲染（证明上面的断言不是因为模板没渲染）。 */
    @Test
    public void testControlGroupWithoutUserInput() throws Exception {
        request.setParameter("name", "Alice");
        String body = render("/greet.action");

        assertTrue(body.contains("Hello, Alice!"), "实际输出: " + body);
    }

    /**
     * 执行 action 并返回【渲染后的响应体】。
     *
     * <p>注意：共享基类的 executeAction 返回的是结果码（"success"），
     * 真正的 HTML 在 mock response 里 —— 所以这里读 response.getContentAsString()。
     */
    private String render(String uri) throws java.io.UnsupportedEncodingException {
        try {
            executeAction(uri);
        } catch (Exception e) {
            throw new IllegalStateException("渲染失败: " + uri, e);
        }
        return response.getContentAsString();
    }
}
