package com.example.learn.struts2.demo39;

import org.apache.struts2.action.Action;
import org.apache.struts2.interceptor.httpmethod.HttpGet;
import org.apache.struts2.interceptor.httpmethod.HttpGetOrPost;
import org.apache.struts2.interceptor.httpmethod.HttpPost;

/**
 * 演示 Struts 7.5.x 的 HTTP 方法限制（{@code httpMethod} 拦截器）。
 *
 * <p>两条独立的限制途径：
 * <ol>
 *   <li><b>注解</b>：{@code @HttpGet} / {@code @HttpPost} / {@code @HttpPut} /
 *       {@code @HttpDelete} / {@code @HttpGetOrPost} / {@code @AllowedHttpMethod}。
 *       全部是 {@code @Target({METHOD, TYPE})} + {@code RUNTIME} 保留。</li>
 *   <li><b>struts.xml</b>：{@code <action http-method="POST,PUT">}（WW-3717）。
 *       解析入口是 {@code XmlDocConfigurationProvider.buildHttpMethods()}，
 *       读的就是 {@code http-method} 这个 XML 属性。</li>
 * </ol>
 *
 * <p>两者的关系（实测自 {@code HttpMethodInterceptor.doIntercept} 字节码）：
 * 先收集注解上声明的方法，再与 struts.xml 的 {@code http-method} 求【交集】
 * （{@code retainAll}）——两个都配时，以更严格的为准。
 * 配置了但方法不允许 ⇒ 走 {@code rejectRequest()}：写 {@code Allow} 响应头
 * 并 {@code sendError(405)}。
 */
public class HttpMethodAction implements Action {

    private String message = "ok";

    /**
     * 默认入口。无方法注解 ⇒ 由 struts.xml 的 http-method 属性决定。
     * 这里故意不加注解，好与 {@link #list()} 形成对照。
     */
    @Override
    public String execute() {
        message = "execute";
        return "success";
    }

    /** 无任何方法注解 ⇒ 由 struts.xml 的 http-method 属性决定。 */
    public String list() {
        message = "list";
        return "success";
    }

    /** {@code @HttpPost} ⇒ 只允许 POST。 */
    @HttpPost
    public String save() {
        message = "save";
        return "success";
    }

    /** {@code @HttpGet} ⇒ 只允许 GET。 */
    @HttpGet
    public String show() {
        message = "show";
        return "success";
    }

    /** {@code @HttpGetOrPost} ⇒ GET 或 POST 都行。 */
    @HttpGetOrPost
    public String toggle() {
        message = "toggle";
        return "success";
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
