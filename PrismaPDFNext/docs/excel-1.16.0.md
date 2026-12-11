# Excel para PDF — Extrair páginas (1.16.0/code21)

Entrada XLSX; conversão inteiramente local com o mesmo LibreOfficeKit embarcado usado pelo Word. A cópia de entrada fica no cache privado e é removida após conversão, falha ou cancelamento. O processo de conversão aplica o bloqueio de sockets antes de carregar o motor. Macros, formatos antigos XLS e documentos protegidos não são aceitos; relacionamentos de conteúdo externo são recusados na fronteira nativa. Hiperlinks podem ser preservados, sem download durante a conversão.

A conversão usa a paginação do Calc, incluindo áreas de impressão e orientação. Abas podem ocupar mais de uma página. O usuário confere miniaturas e amplia páginas antes de gerar um PDF único ou PDFs individuais. Primeira, última, todas, páginas específicas, intervalo e seleção visual usam o controlador de páginas já existente no Word. Os resultados podem ser lidos, salvos, compartilhados e guardados na biblioteca local. As cinco interfaces e as preferências usam os mesmos componentes.

Não foi reintroduzido limite de tamanho em MB. Permanecem os limites de páginas/quantidade e proteções de formato/expansão anormal. A capacidade depende de memória e armazenamento. O motor pode diferir do Microsoft Excel em recursos e layouts particulares; fontes ausentes reportadas pelo motor bloqueiam a conversão para evitar substituições silenciosas.

## Auditoria executável

As verificações abaixo são implementadas no conjunto de testes; o resultado executado e os IDs das Actions ficam em `excel-1.16.0.json` após a validação, sem presumir sucesso.

1. Entrada XLSX válida e identificação de formato.
2. Recusa de DOCX na validação XLSX.
3. Recusa de arquivo truncado.
4. Recusa de formato antigo XLS e arquivo cifrado.
5. Recusa de macros.
6. Recusa de caminho de ZIP inseguro.
7. Conversão Calc real offline no Android.
8. Três abas em três miniaturas.
9. Fórmula SUM recalculada para 30.
10. Valores da tabela preservados.
11. Categorias do gráfico preservadas na renderização.
12. Imagem incorporada no PDF.
13. Cabeçalhos e rodapés das páginas.
14. Exclusão do conteúdo fora da área de impressão.
15. Orientação retrato/paisagem.
16. Primeira página.
17. Última página.
18. Todas as páginas.
19. Páginas específicas e intervalo.
20. Seleção pelas miniaturas e ampliação.
21. PDF único e três arquivos individuais com nomes Excel.
22. Biblioteca Excel sem perder o registro Word.
23. Hash da entrada XLSX inalterado.
24. Regressão Word, cancelamento, reconversão e fontes ausentes.
25. Regressão PDF grande, importação e transporte de exportação.
26. Biblioteca/tema preservados após limpar cache e recarregar.
27. Regressão OCR, boletos, ocultação de dados, câmera, assinatura, organização e demais ferramentas em navegador.
28. API26: conversão nativa Word/Excel e bloqueio de rede (interface não verificada no WebView69 dessa imagem).
29. APK ARM64 assinado executado no Android15 via tradução ARM.
30. Download público verificado antes de ativar o canal de atualização, mantendo pacote e certificado da 1.15.2.
