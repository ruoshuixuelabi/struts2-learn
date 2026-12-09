package com.example.learn.struts2.demo40;

import org.apache.struts2.StrutsJUnit5Test;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证 Struts 7.5.x 的两处收紧【实测行为】。
 *
 * <p>每条断言都有实测依据（不是照抄官方措辞）：
 * <ul>
 *   <li><b>OGNL 精确大小写匹配</b>（WW-5837）：7.5.1 的 OGNL 3.4.17 对属性式访问
 *       要求大小写完全一致。实测对照：同一份测试在 7.3.0 下
 *       {@code 'abc'.TOUPPERCASE} 返回 {@code ABC}，在 7.5.1 下返回 {@code null}。</li>
 *   <li><b>@StrutsParameter 强制</b>：{@code struts.parameters.requireAnnotations=true} 时，
 *       只有标注了 {@code @StrutsParameter} 的 setter 才会被参数绑定调用。</li>
 * </ul>
 */
public class OgnlStrictTest extends StrutsJUnit5Test<StrictAction> {

    @Override
    protected String getConfigPath() {
        return "struts.xml";
    }

    /**
     * 打开 {@code requireAnnotations}。
     *
     * <p>必须走这个钩子而不是在 struts.xml 里写 {@code <constant>}——
     * 实测 Dispatcher 的 initParam 优先级高于 XML 常量，
     * struts.xml 里的 constant <strong>盖不住</strong>基类默认的 {@code false}。
     */
    @Override
    protected void customizeDispatcherInitParams(Map<String, String> params) {
        params.put("struts.parameters.requireAnnotations", "true");
    }

    // ---------- ① OGNL 精确大小写匹配 ----------

    /** 正确大小写的属性式访问 ⇒ 命中 getter。 */
    @Test
    public void testExactCasePropertyResolves() {
        assertEquals("ABC", findValue("'abc'.toUpperCase"));
    }

    /**
     * 错误大小写的属性式访问 ⇒ <b>不命中</b>（7.5.1 精确匹配）。
     *
     * <p>对照组：同一表达式在 7.3.0 下返回 "ABC"。
     */
    @Test
    public void testWrongCasePropertyDoesNotResolve() {
        assertNull(findValue("'abc'.TOUPPERCASE"));
    }

    /**
     * 方法式调用（带括号）不受大小写收紧影响——
     * 两版都返回 null，说明变化只发生在「属性式访问」这条路径上。
     */
    @Test
    public void testMethodCallIsUnaffected() {
        assertNull(findValue("'abc'.TOUPPERCASE()"));
    }

    // ---------- ② @StrutsParameter 强制 ----------

    /** 带 {@code @StrutsParameter} 的 setter ⇒ 参数绑定生效。 */
    @Test
    public void testAnnotatedSetterIsBound() throws Exception {
        request.setParameter("name", "alice");
        assertEquals("success", executeAction("/strict.action"));
        assertEquals("alice", getAction().getName());
    }

    /** 不带注解的 setter ⇒ requireAnnotations=true 时不绑定。 */
    @Test
    public void testUnannotatedSetterIsNotBound() throws Exception {
        request.setParameter("note", "hello");
        request.setParameter("name", "bob");
        assertEquals("success", executeAction("/strict.action"));
        StrictAction action = getAction();
        assertEquals("bob", action.getName());
        assertNull(action.getNote(), "未标注 @StrutsParameter 的 setter 不应被绑定");
    }

    private Object findValue(String expr) {
        return org.apache.struts2.ActionContext.getContext().getValueStack().findValue(expr);
    }
}
