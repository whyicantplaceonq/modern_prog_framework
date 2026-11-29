<!doctype html>
<html lang="uk"><head><meta charset="utf-8"><title>Нова книга в каталозі</title></head>
<body style="margin:0;background:#f5f5ed;color:#18392f;font:16px/1.6 Arial,sans-serif">
<div style="max-width:580px;margin:24px auto;padding:28px;background:#fff;border:1px solid #d4dfd3;border-radius:8px">
  <#include "layout/header.ftl">
  <h1 style="font:700 28px/1.2 Georgia,serif;color:#174936">Нова книга в каталозі</h1>
  <p style="margin:12px 0">Назва: <strong>${title}</strong><br>Автор: <strong>${author}</strong><br>Рік видання: ${year?c}</p>
  <#if year lt 2000><p style="background:#fff3cf;color:#735711;padding:8px 12px"><strong>Раритетне видання!</strong></p></#if>
  <#if comments?? && comments?has_content>
    <p>Коментарі:</p><ul><#list comments as comment><li>${comment}</li></#list></ul>
  </#if>
  <p>Дата додавання: ${added}</p>
  <#if bookUrl?has_content><p><a href="${bookUrl}" style="display:inline-block;background:#21513e;color:white;padding:8px 14px;border-radius:4px;text-decoration:none">Переглянути книгу</a></p></#if>
  <#include "layout/footer.ftl">
</div></body></html>