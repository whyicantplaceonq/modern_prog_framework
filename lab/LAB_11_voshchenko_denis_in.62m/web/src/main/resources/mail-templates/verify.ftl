<!doctype html>
<html lang="uk"><head><meta charset="utf-8"><title>Підтвердження акаунту</title></head>
<body style="margin:0;background:#f5f5ed;color:#18392f;font:16px/1.6 Arial,sans-serif">
<div style="max-width:580px;margin:24px auto;padding:28px;background:#fff;border:1px solid #d4dfd3;border-radius:8px">
  <#include "layout/header.ftl">
  <h1 style="font:700 28px/1.2 Georgia,serif;color:#174936">Підтвердження акаунту</h1>
  <p style="margin:12px 0">Адресу <strong>${email}</strong> вказано при реєстрації в BookApp. Щоб активувати обліковий запис, натисніть кнопку нижче.</p>
  <p><a href="${confirmUrl}" style="display:inline-block;background:#21513e;color:white;padding:8px 14px;border-radius:4px;text-decoration:none">Підтвердити акаунт</a></p>
  <p style="color:#537062;font-size:14px">Якщо кнопка не працює, скопіюйте посилання в браузер:<br>${confirmUrl}</p>
  <p style="color:#537062;font-size:14px">Якщо ви не реєструвалися, просто проігноруйте цей лист.</p>
  <#include "layout/footer.ftl">
</div></body></html>
