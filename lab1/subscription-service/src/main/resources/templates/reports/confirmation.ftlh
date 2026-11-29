<html lang="uk">
<head><meta charset="UTF-8" /><title>${title}</title><#include "styles.ftlh"></head>
<body>
  <h1>${title}</h1>
  <p><strong>Номер підтвердження:</strong> ${documentNumber}</p>
  <p><strong>Сформовано:</strong> ${issuedAt} (${timezone})</p>
  <p>Цим документом підтверджується наявність підписки користувача <strong>${customer}</strong>.</p>
  <table>
    <thead><tr><th>Назва</th><th>Категорія</th><th>Наступне списання</th><th>Вартість</th></tr></thead>
    <tbody>
      <#list rows as row>
      <tr><td>${row.name}</td><td>${row.category}</td><td>${row.billingDate}</td><td>${row.price} ${currency}</td></tr>
      </#list>
    </tbody>
  </table>
  <p class="muted">Документ збережено для повторного отримання за ключем Idempotency-Key.</p>
</body>
</html>
