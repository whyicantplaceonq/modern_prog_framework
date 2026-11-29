<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!doctype html><html lang="uk"><head><title><c:out value="${book.title()}"/></title><%@ include file="page-head.jspf" %></head>
<body><main><c:url var="catalogUrl" value="/books"/><c:url var="commentsUrl" value="/comments"/>
<a href="${catalogUrl}">← До каталогу</a><h1><c:out value="${book.title()}"/></h1>
<p><c:out value="${book.author()}"/> · ${book.pubYear()}</p><h2>Коментарі</h2>
<c:if test="${empty commentsPage.items()}"><p>Ще немає коментарів.</p></c:if>
<c:forEach var="comment" items="${commentsPage.items()}"><article>
  <b><c:out value="${comment.author()}"/></b> · <time><c:out value="${comment.createdAt()}"/></time>
  <p class="comment"><c:out value="${comment.text()}"/></p>
  <form method="post" action="${commentsUrl}"><input type="hidden" name="bookId" value="${book.id()}">
    <input type="hidden" name="commentId" value="${comment.id()}"><input type="hidden" name="_method" value="delete">
    <button>Видалити</button></form>
</article></c:forEach>
<c:set var="current" value="${commentsPage}"/><c:set var="pagePath" value="/books/${book.id()}"/><%@ include file="pagination.jspf" %>
<h2>Додати коментар</h2><form method="post" action="${commentsUrl}">
  <input type="hidden" name="bookId" value="${book.id()}"><label>Автор<input name="author" required maxlength="64"></label>
  <label>Текст<textarea name="text" required maxlength="1000"></textarea></label><button>Додати</button>
</form></main></body></html>