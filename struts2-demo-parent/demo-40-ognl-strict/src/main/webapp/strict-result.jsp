<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="s" uri="/struts-tags" %>
<html>
<head><title>Demo 40 - OGNL 与 @StrutsParameter</title></head>
<body>
<h1>OGNL 精确大小写匹配 / @StrutsParameter 强制</h1>
<p>name = <s:property value="name"/>（有 @StrutsParameter ⇒ 会绑定）</p>
<p>note = <s:property value="note"/>（无 @StrutsParameter ⇒ 不绑定）</p>
</body>
</html>
