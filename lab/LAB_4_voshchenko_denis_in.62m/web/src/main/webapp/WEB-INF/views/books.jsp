<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!doctype html><html lang="uk"><head><title>Каталог книг</title><%@ include file="page-head.jspf" %></head>
<body><main><h1>Каталог книг</h1><c:url var="catalogUrl" value="/books"/>
<form method="get" action="${catalogUrl}">
  <label>Назва або автор<input type="search" name="q" value="${fn:escapeXml(param.q)}"></label>
  <label>Сортування<select name="sort"><c:forEach var="field" items="${['id','title','author','pubYear']}">
    <c:forEach var="dir" items="${['asc','desc']}"><c:set var="choice" value="${field},${dir}"/>
      <option value="${choice}" ${choice == (empty param.sort ? 'id,desc' : param.sort) ? 'selected' : ''}>${{'id':'Номер','title':'Назва','author':'Автор','pubYear':'Рік'}[field]} ${dir == 'asc' ? '↑' : '↓'}</option>
    </c:forEach></c:forEach></select></label>
  <label>На сторінці<input name="size" type="number" min="1" max="100" value="${catalogPage.size()}"></label><button>Знайти</button>
</form>
<c:if test="${empty catalogPage.items()}"><p>Книг не знайдено.</p></c:if>
<c:forEach var="book" items="${catalogPage.items()}"><article>
  <c:url var="bookUrl" value="/books/${book.id()}"/>
  <h2><a href="${fn:escapeXml(bookUrl)}"><c:out value="${book.title()}"/></a></h2>
  <p><c:out value="${book.author()}"/> · ${book.pubYear()}</p>
</article></c:forEach>
<c:set var="current" value="${catalogPage}"/><c:set var="pagePath" value="/books"/><%@ include file="pagination.jspf" %>
</main></body></html>