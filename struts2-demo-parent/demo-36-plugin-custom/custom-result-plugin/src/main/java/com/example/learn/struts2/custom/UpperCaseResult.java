package com.example.learn.struts2.custom;

import org.apache.struts2.ActionInvocation;
import org.apache.struts2.ServletActionContext;
import org.apache.struts2.result.StrutsResultSupport;

import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;

/**
 * 自定义 Result 示例：把目标位置（location）以大写形式写进响应体。
 *
 * <p>⚠️ {@code doExecute} 的签名必须是 <b>2 参</b>：
 * {@code protected abstract void doExecute(String, ActionInvocation)}。
 * 实测 Struts 2.5.30 / 7.0.0 / 7.3.0 / 7.5.1 的 {@code StrutsResultSupport}
 * 里都只有这一个抽象方法（没有 3 参的 {@code (String, HttpServletRequest, HttpServletResponse)} 版本）。
 *
 * <p>另外 {@code ActionInvocation} <b>没有</b> {@code getRequest()} / {@code getResponse()}，
 * 要拿响应对象得用 {@code ServletActionContext.getResponse()}。
 */
public class UpperCaseResult extends StrutsResultSupport {

    @Override
    protected void doExecute(String finalLocation, ActionInvocation invocation) throws Exception {
        HttpServletResponse response = ServletActionContext.getResponse();
        response.setContentType("text/plain;charset=UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            String upper = finalLocation == null ? "" : finalLocation.toUpperCase();
            writer.write(upper);
        }
    }
}
