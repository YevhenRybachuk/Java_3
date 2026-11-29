<html lang="uk">
<head><meta charset="UTF-8" /><title>${title}</title><#include "styles.ftlh"></head>
<body>
  <h1>${title}</h1>
  <p class="muted">Сформовано: ${generatedAt}. Кількість записів: ${recordCount}.</p>
  <table>
    <thead><tr><th>ID</th><th>Назва</th><th>Користувач</th><th>Категорія</th><th>Створено</th><th>Наступне списання</th><th>Ціна</th></tr></thead>
    <tbody>
      <#list rows as row>
      <tr><td>${row.id}</td><td>${row.name}</td><td>${row.owner}</td><td>${row.category}</td><td>${row.createdAt}</td><td>${row.billingDate}</td><td>${row.price} ${currency}</td></tr>
      </#list>
    </tbody>
  </table>
  <table class="summary"><tr class="total"><td>Сума за списком</td><td>${total} ${currency}</td></tr></table>
</body>
</html>
