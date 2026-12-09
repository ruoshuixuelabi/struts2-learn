package com.example.learn.struts2.demo40;

import org.apache.struts2.action.Action;
import org.apache.struts2.interceptor.parameter.StrutsParameter;

/**
 * 演示 Struts 7.5.x 的两处收紧：OGNL 精确大小写匹配 与 {@code @StrutsParameter} 强制。
 *
 * <h3>1. OGNL 精确大小写匹配（WW-5837，OGNL 3.4.17）</h3>
 * 属性式访问（不带括号）现在要求大小写完全一致。
 * 7.3.0 里 {@code 'abc'.TOUPPERCASE} 能命中 {@code getTOUPPERCASE} 之外的
 * 大小写不敏感匹配并返回 {@code ABC}；7.5.1 返回 {@code null}。
 *
 * <h3>2. {@code @StrutsParameter} 强制</h3>
 * 当 {@code struts.parameters.requireAnnotations=true} 时，
 * 只有标注了 {@code @StrutsParameter} 的 setter 才会被参数绑定调用。
 * 本类里 {@link #setName(String)} 有注解（可绑定），
 * {@link #setNote(String)} 没有注解（不绑定）。
 */
public class StrictAction implements Action {

    /** 带 {@code @StrutsParameter} ⇒ 参数绑定会调用下面的 setter。 */
    private String name;

    /** 不带注解 ⇒ 在 requireAnnotations=true 时不会被绑定。 */
    private String note;

    @Override
    public String execute() {
        return "success";
    }

    @StrutsParameter
    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** 故意【不加】{@code @StrutsParameter}，用于对照。 */
    public void setNote(String note) {
        this.note = note;
    }

    public String getNote() {
        return note;
    }
}
