package com.example.learn.struts2.custom;

import org.apache.struts2.ActionContext;
import org.apache.struts2.ActionInvocation;
import org.apache.struts2.ServletActionContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.HashMap;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自定义 Result 的单元测试 —— <b>真正调用 {@code UpperCaseResult.doExecute}</b>。
 *
 * <p>（旧版这个测试只是断言 {@code "hello world".toUpperCase()}，
 * 压根没碰 {@code UpperCaseResult}，等于什么都没测。）
 *
 * <p>{@code doExecute} 是 {@code protected}，但测试类与被测类同包
 * ⇒ 可以直接调用。{@code ActionInvocation} 是接口 ⇒ 用动态代理桩掉即可，
 * 不需要引入 Mockito。
 */
public class UpperCaseResultTest {

    private MockHttpServletResponse response;

    @BeforeEach
    public void setUp() {
        response = new MockHttpServletResponse();
        // ActionContext.getContext() 默认是 null —— 必须先 ActionContext.of(...) 建一个并 bind()
        ActionContext.of(new HashMap<>()).bind();
        // ServletActionContext.getResponse() 就是从这里取
        ServletActionContext.setResponse(response);
    }

    @AfterEach
    public void tearDown() {
        ServletActionContext.setResponse(null);
    }

    /** ActionInvocation 的空实现桩：本 Result 不需要 invocation 里的任何东西。 */
    private ActionInvocation stubInvocation() {
        return (ActionInvocation) Proxy.newProxyInstance(
                ActionInvocation.class.getClassLoader(),
                new Class<?>[]{ActionInvocation.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        return null;
                    }
                });
    }

    @Test
    public void testDoExecuteWritesUpperCaseLocation() throws Exception {
        UpperCaseResult result = new UpperCaseResult();
        result.doExecute("hello world", stubInvocation());

        assertEquals("text/plain;charset=UTF-8", response.getContentType());
        assertEquals("HELLO WORLD", response.getContentAsString());
    }

    /** location 为 null 时不应抛 NPE —— 写空串。 */
    @Test
    public void testDoExecuteHandlesNullLocation() throws Exception {
        UpperCaseResult result = new UpperCaseResult();
        result.doExecute(null, stubInvocation());

        assertEquals("", response.getContentAsString());
    }

    /** 已经是大写的 location 原样输出。 */
    @Test
    public void testDoExecuteKeepsUpperCaseAsIs() throws Exception {
        UpperCaseResult result = new UpperCaseResult();
        result.doExecute("ABC", stubInvocation());

        assertEquals("ABC", response.getContentAsString());
    }

    /**
     * 签名守卫：{@code doExecute} 必须是 2 参
     * {@code (String, ActionInvocation)}。
     *
     * <p>实测 Struts 2.5.30 / 7.0.0 / 7.3.0 / 7.5.1 的 {@code StrutsResultSupport}
     * 都只声明了这一个抽象方法，**没有** 3 参
     * {@code (String, HttpServletRequest, HttpServletResponse)} 版本。
     */
    @Test
    public void testDoExecuteSignatureIsTwoArg() throws Exception {
        Method method = org.apache.struts2.result.StrutsResultSupport.class
                .getDeclaredMethod("doExecute", String.class, ActionInvocation.class);
        assertTrue(java.lang.reflect.Modifier.isAbstract(method.getModifiers()));

        boolean hasThreeArgOverload = false;
        try {
            org.apache.struts2.result.StrutsResultSupport.class.getDeclaredMethod(
                    "doExecute", String.class,
                    jakarta.servlet.http.HttpServletRequest.class,
                    jakarta.servlet.http.HttpServletResponse.class);
            hasThreeArgOverload = true;
        } catch (NoSuchMethodException expected) {
            // 正确：不存在 3 参重载
        }
        assertTrue(!hasThreeArgOverload, "StrutsResultSupport 不应存在 3 参 doExecute");
    }
}
