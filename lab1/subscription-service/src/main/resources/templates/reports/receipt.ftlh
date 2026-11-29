<html lang="uk">
<head><meta charset="UTF-8" /><title>${title}</title><#include "styles.ftlh"></head>
<body>
  <h1>${title}</h1>
  <p><strong>Документ:</strong> ${documentNumber}</p>
  <p><strong>Дата формування:</strong> ${issuedAt} (${timezone})</p>
  <p><strong>Клієнт:</strong> ${customer}</p>
  <table>
    <thead><tr><th>Підписка</th><th>Категорія</th><th>Дата списання</th><th>Вартість</th></tr></thead>
    <tbody>
      <#list rows as row>
      <tr><td>${row.name}</td><td>${row.category}</td><td>${row.billingDate}</td><td>${row.price} ${currency}</td></tr>
      </#list>
    </tbody>
  </table>
  <table class="summary">
    <tr><td>Проміжний підсумок</td><td>${subtotal} ${currency}</td></tr>
    <tr><td>Знижка</td><td>${discount} ${currency}</td></tr>
    <tr class="total"><td>До сплати</td><td>${total} ${currency}</td></tr>
  </table>
</body>
</html>
