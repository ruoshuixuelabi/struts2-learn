<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="s" uri="/struts-tags" %>
<html>
<head><title>Demo 39 - HTTP 方法限制</title></head>
<body>
<h1>HTTP 方法限制</h1>
<p>结果：<s:property value="message"/></p>
<p>用 GET / POST 分别访问本页，可以观察方法不允许时返回的
   <code>405 Method Not Allowed</code> 与 <code>Allow</code> 响应头。</p>
</body>
</html>
