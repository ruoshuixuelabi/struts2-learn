package com.example.learn.struts2.demo39;

import org.apache.struts2.StrutsJUnit5Test;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 验证 Struts 7.5.x {@code httpMethod} 拦截器的【实测行为】。
 *
 * <p>断言依据（来自 Struts 7.5.1 字节码与源码）：
 * <ul>
 *   <li>{@code HttpMethodInterceptor.doIntercept()} 收集注解方法后，
 *       与 {@code ActionConfig.getHttpMethods()} 求交集；结果为空表示「不限制」。</li>
 *   <li>方法不被允许 ⇒ {@code rejectRequest()}：设置 {@code Allow} 响应头，
 *       再 {@code response.sendError(405)}，返回结果码 {@code "none"}。</li>
 * </ul>
 */
public class HttpMethodActionTest extends StrutsJUnit5Test<HttpMethodAction> {

    @Override
    protected String getConfigPath() {
        return "struts.xml";
    }

    // ---------- struts.xml 的 http-method 属性（WW-3717） ----------

    /** struts.xml 声明 http-method="GET" ⇒ GET 放行。 */
    @Test
    public void testListAllowsGet() throws Exception {
        request.setMethod("GET");
        assertEquals("success", executeAction("/list.action"));
        assertEquals("list", getAction().getMessage());
    }

    /**
     * struts.xml 声明 http-method="GET" ⇒ POST 被拒。
     *
     * <p>default 包配置了 {@code bad-request} 这个 global-result，
     * 而 {@code badRequestResultName} 的默认值恰好就是字符串 {@code "bad-request"}
     * ⇒ 拦截器走自定义 result 分支，返回结果码 {@code "bad-request"}（不返回 405）。
     */
    @Test
    public void testListRejectsPost() throws Exception {
        request.setMethod("POST");
        assertEquals("bad-request", executeAction("/list.action"));
    }

    // ---------- 注解 @HttpPost ----------

    /** {@code @HttpPost} ⇒ POST 放行。 */
    @Test
    public void testSaveAllowsPost() throws Exception {
        request.setMethod("POST");
        assertEquals("success", executeAction("/save.action"));
        assertEquals("save", getAction().getMessage());
    }

    /** {@code @HttpPost} ⇒ GET 被拒（走 bad-request result）。 */
    @Test
    public void testSaveRejectsGet() throws Exception {
        request.setMethod("GET");
        assertEquals("bad-request", executeAction("/save.action"));
    }

    // ---------- 注解 @HttpGet ----------

    /** {@code @HttpGet} ⇒ GET 放行。 */
    @Test
    public void testShowAllowsGet() throws Exception {
        request.setMethod("GET");
        assertEquals("success", executeAction("/show.action"));
        assertEquals("show", getAction().getMessage());
    }

    /** {@code @HttpGet} ⇒ POST 被拒（走 bad-request result）。 */
    @Test
    public void testShowRejectsPost() throws Exception {
        request.setMethod("POST");
        assertEquals("bad-request", executeAction("/show.action"));
    }

    // ---------- 注解 @HttpGetOrPost ----------

    /** {@code @HttpGetOrPost} ⇒ GET 放行。 */
    @Test
    public void testToggleAllowsGet() throws Exception {
        request.setMethod("GET");
        assertEquals("success", executeAction("/toggle.action"));
    }

    /** {@code @HttpGetOrPost} ⇒ POST 也放行。 */
    @Test
    public void testToggleAllowsPost() throws Exception {
        request.setMethod("POST");
        assertEquals("success", executeAction("/toggle.action"));
    }

    // ---------- 对照包：没有 bad-request result ⇒ 走 405 分支 ----------

    /**
     * {@code /strict} 包【没有】配置 {@code bad-request} result
     * ⇒ {@code ResultResolution.canResolve(...)} 为 false
     * ⇒ 走 405 分支：{@code response.setHeader("Allow", ...)} +
     * {@code response.sendError(405)}，拦截器返回结果码 {@code "none"}。
     */
    @Test
    public void testWithoutBadRequestResultReturns405Branch() throws Exception {
        request.setMethod("POST");
        assertEquals("none", executeAction("/strict/list.action"));
        assertEquals(405, response.getStatus());
        assertNotNull(response.getHeader("Allow"), "Allow 响应头应存在");
    }

    /** 对照组：同一个包里 GET 仍然放行，证明 405 只由请求方法触发。 */
    @Test
    public void testWithoutBadRequestResultAllowsGet() throws Exception {
        request.setMethod("GET");
        assertEquals("success", executeAction("/strict/list.action"));
    }
}
