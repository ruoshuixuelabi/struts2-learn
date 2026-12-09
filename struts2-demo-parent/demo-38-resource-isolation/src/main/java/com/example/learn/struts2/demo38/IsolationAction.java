package com.example.learn.struts2.demo38;

import org.apache.struts2.action.Action;

/**
 * 演示 Struts 7.5.x 的三个资源隔离拦截器（coep / coop / fetchMetadata）。
 *
 * <p>这三个拦截器在 Struts 7.x 的 {@code defaultStack} 里，默认行为：
 * <ul>
 *   <li>{@code coep}  —— 响应加 {@code Cross-Origin-Embedder-Policy: require-corp}（或
 *       {@code Cross-Origin-Embedder-Policy-Report-Only: require-corp}，取决于 enforcingMode）</li>
 *   <li>{@code coop}  —— 响应加 {@code Cross-Origin-Opener-Policy: same-origin}（mode 可配）</li>
 *   <li>{@code fetchMetadata} —— 依据浏览器的 Fetch Metadata 头（{@code Sec-Fetch-Site} 等）
 *       拒绝跨站请求，返回 403</li>
 * </ul>
 *
 * <p>本 Action 本身很朴素——重点在 {@code struts.xml} 里对拦截器的参数化，
 * 以及测试里对请求头（{@code Sec-Fetch-Site} 等）的构造。
 */
public class IsolationAction implements Action {

    private String message = "资源隔离拦截器演示";

    public String execute() {
        return "success";
    }

    /** 供 fetchMetadata 豁免路径使用的 action（不返回任何敏感数据）。 */
    public String publicEndpoint() {
        return "success";
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
