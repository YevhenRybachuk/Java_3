<style>
  @page {
    size: A4;
    margin: 18mm 15mm 20mm 15mm;
    @bottom-right { content: "Сторінка " counter(page) " з " counter(pages); font-size: 9pt; color: #526174; }
  }
  body { font-family: Roboto, sans-serif; color: #172033; font-size: 10pt; }
  h1 { color: #174a7e; font-size: 20pt; margin-bottom: 4mm; }
  .muted { color: #526174; font-size: 9pt; }
  .summary { margin-top: 8mm; width: 55%; margin-left: auto; }
  .summary td { border: 0; padding: 2mm; }
  .total { font-size: 13pt; font-weight: bold; border-top: 1px solid #174a7e !important; }
  table { width: 100%; border-collapse: collapse; margin-top: 8mm; -fs-table-paginate: paginate; }
  thead { display: table-header-group !important; }
  tr { page-break-inside: avoid; }
  th { background: #174a7e; color: white; text-align: left; }
  th, td { border: 1px solid #d6deea; padding: 2.5mm; }
</style>
