package com.example.learn.struts2.demo38;

import org.apache.struts2.StrutsJUnit5Test;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 验证 Struts 7.5.x 三个资源隔离拦截器的【实测行为】。
 *
 * <p>断言依据来自 Struts 7.5.1 源码（不是官方页措辞）：
 * <ul>
 *   <li>{@code CoepInterceptor.beforeResult} —— 非豁免路径时
 *       {@code response.setHeader(header, "require-corp")}，
 *       header 默认 {@code Cross-Origin-Embedder-Policy}，
 *       enforcingMode=true 时改用 {@code Cross-Origin-Embedder-Policy-Report-Only}。</li>
 *   <li>{@code CoopInterceptor.beforeResult} —— 非豁免路径时
 *       {@code response.setHeader("Cross-Origin-Opener-Policy", mode)}，mode 默认 same-origin。</li>
 *   <li>{@code StrutsResourceIsolationPolicy.isRequestAllowed} ——
 *       无 {@code Sec-Fetch-Site} 头 ⇒ 放行；
 *       {@code same-origin} / {@code same-site} / {@code none} ⇒ 放行；
 *       否则仅当「简单顶层导航」（mode=navigate 且方法为 GET/HEAD 且 dest 不是 embed/object）才放行，
 *       ���余一律拒绝（拦截器返回 403）。</li>
 * </ul>
 */
public class IsolationActionTest extends StrutsJUnit5Test<IsolationAction> {

    @Override
    protected String getConfigPath() {
        return "struts.xml";
    }

    /** 无 Fetch Metadata 头 ⇒ 放行（老浏览器不发送该头）。 */
    @Test
    public void testNoFetchMetadataHeaderIsAllowed() throws Exception {
        String result = executeAction("/isolation.action");
        assertEquals("success", result);
        assertNotNull(getAction().getMessage());
    }

    /** Sec-Fetch-Site: same-origin ⇒ 放行。 */
    @Test
    public void testSameOriginIsAllowed() throws Exception {
        request.addHeader("Sec-Fetch-Site", "same-origin");
        request.addHeader("Sec-Fetch-Mode", "navigate");
        request.addHeader("Sec-Fetch-Dest", "document");

        assertEquals("success", executeAction("/isolation.action"));
    }

    /** Sec-Fetch-Site: same-site ⇒ 放行。 */
    @Test
    public void testSameSiteIsAllowed() throws Exception {
        request.addHeader("Sec-Fetch-Site", "same-site");
        request.addHeader("Sec-Fetch-Mode", "navigate");
        request.addHeader("Sec-Fetch-Dest", "document");

        assertEquals("success", executeAction("/isolation.action"));
    }

    /** Sec-Fetch-Site: none（用户直接输入地址栏）⇒ 放行。 */
    @Test
    public void testNoneSiteIsAllowed() throws Exception {
        request.addHeader("Sec-Fetch-Site", "none");

        assertEquals("success", executeAction("/isolation.action"));
    }

    /**
     * 跨站 + POST ⇒ 拒绝。
     *
     * <p>这里的头部与 {@link #testCrossSiteTopLevelNavigationIsAllowed()}【完全相同】
     * （cross-site + navigate + document），唯一差别是请求方法：
     * 源码 {@code isAllowedTopLevelNavigation} 要求 method 必须是 GET 或 HEAD 才算
     * 「简单顶层导航」，POST 不满足 ⇒ 被拒。
     *
     * <p>这样两条用例构成对照，证明拒绝是由【请求方法】触发的，
     * 而不是被 mode/dest 之类的其它条件误伤。
     */
    @Test
    public void testCrossSitePostIsRejected() throws Exception {
        request.addHeader("Sec-Fetch-Site", "cross-site");
        request.addHeader("Sec-Fetch-Mode", "navigate");
        request.addHeader("Sec-Fetch-Dest", "document");
        request.setMethod("POST");

        assertEquals("403", executeAction("/isolation.action"));
    }

    /** 跨站 + GET + navigate + dest=document ⇒ 简单顶层导航，放行。 */
    @Test
    public void testCrossSiteTopLevelNavigationIsAllowed() throws Exception {
        request.addHeader("Sec-Fetch-Site", "cross-site");
        request.addHeader("Sec-Fetch-Mode", "navigate");
        request.addHeader("Sec-Fetch-Dest", "document");
        request.setMethod("GET");

        assertEquals("success", executeAction("/isolation.action"));
    }

    /** 跨站 + GET + navigate 但 dest=embed ⇒ 不是简单顶层导航，拒绝。 */
    @Test
    public void testCrossSiteEmbedIsRejected() throws Exception {
        request.addHeader("Sec-Fetch-Site", "cross-site");
        request.addHeader("Sec-Fetch-Mode", "navigate");
        request.addHeader("Sec-Fetch-Dest", "embed");
        request.setMethod("GET");

        assertEquals("403", executeAction("/isolation.action"));
    }

    /** 跨站 + GET 但 mode=cors（非 navigate）⇒ 拒绝。 */
    @Test
    public void testCrossSiteCorsModeIsRejected() throws Exception {
        request.addHeader("Sec-Fetch-Site", "cross-site");
        request.addHeader("Sec-Fetch-Mode", "cors");
        request.addHeader("Sec-Fetch-Dest", "empty");
        request.setMethod("GET");

        assertEquals("403", executeAction("/isolation.action"));
    }
}
