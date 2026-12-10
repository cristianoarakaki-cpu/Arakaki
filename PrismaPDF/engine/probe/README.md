# Prova nativa Android — não é atualização do Prisma

Este diretório testa uma distribuição real de LibreOfficeKit no Android antes de integrá-la ao aplicativo principal. O APK de teste usa pacote `com.arakaki.prismapdf.engineprobe`, certificado temporário exclusivamente de CI e **nenhuma permissão INTERNET**. Não pode substituir `com.arakaki.prismapdf`, não recebe documentos de usuários e não é publicado como Release.

## Origem e integridade

LibreOffice Viewer 26.2.7.3, F-Droid oficial:

- x86_64: https://f-droid.org/repo/org.documentfoundation.libreoffice_133.apk — SHA-256 `4c1162398ce8d96ff9dad91165945892f7f57428f3a59a08085d9dd39c125469`.
- ARM64: https://f-droid.org/repo/org.documentfoundation.libreoffice_135.apk — SHA-256 `e921bfb14170824572eb1e33643538803681226427948c245084f5e6356c3775`.
- Valores conferidos com `index-v1.jar` obtido de https://f-droid.org/repo/index-v1.jar. O hash do APK e cada entrada nativa/asset são conferidos antes da preparação.
- Fontes correspondentes oferecidas pelo repositório F-Droid: `org.documentfoundation.libreoffice_133_src.tar.gz` / `_135_src.tar.gz` no mesmo diretório. Binários não são colocados no Git nem nos artifacts publicados pelo teste.
- Java JNI de `android/Bootstrap/src/org/libreoffice/kit/{LibreOfficeKit,Office,Document}.java`, tag oficial `libreoffice-26.2.7.3`, cabeçalhos MPL mantidos. Texto completo em `COPYING.MPL`; fontes: https://github.com/LibreOffice/core/tree/libreoffice-26.2.7.3/android/Bootstrap/src/org/libreoffice/kit.
- Ainda é necessário inventário/licenças de todas dependências e fontes antes de redistribuir um motor no produto. Esta prova não autoriza uma liberação comercial ou atesta fidelidade universal.

## O que executa

1. Baixa APK fixado e valida tamanho, SHA-256 e ZIP. Não o executa antes dessa conferência.
2. Reutiliza bibliotecas nativas e assets necessários no APK efêmero de prova, com as classes JNI da mesma versão.
3. Cria DOCX sintético com tabela, imagem, gráfico Word nativo, cabeçalho/rodapé e três páginas, sendo a última paisagem.
4. No Android, extrai recursos privados, ajusta o diretório de cache de fontes e inicializa o JNI; carrega o DOCX e chama `Document.saveAs(...,"pdf",...)`.
5. Compara o hash original, confirma permissão de rede negada, apaga a cópia temporária de entrada e grava PDF/relatório de prova.
6. O host verifica páginas, textos, tabela, categorias do gráfico, imagem, orientação e presença da fonte explícita. Executa em emuladores x86_64 API 26 e 35.

Sem simular conversão ou usar uma renderização HTML. Erros nativos, timeout, ausência da fonte explícita esperada e diferenças da paginação sintética falham o workflow. Não detecta todas as substituições de fonte. Os artifacts contêm somente relatórios, logs e PDF sintético, não APK assinado nem `.so`.

## Limites que permanecem

Este teste não integra ainda a conversão ao WebView do Prisma, não valida serviço de produção isolado/restrição de rede em app com INTERNET, ARM64 físico, gráficos OLE ou referência visual do Microsoft Word. Não restaura a chave original de assinatura. O app estável, suas preferências/biblioteca e update.json não são modificados.

## Seleção com o PDF nativo

`selection_test.cjs` entrega o PDF real da prova a `PrismaWord.openPdf` explicitamente. Não cria um adaptador DOCX fictício. Confere seis seleções pelo texto e orientação dos PDFs exportados, miniaturas, zoom, arquivos individuais, biblioteca IndexedDB, cinco interfaces e ausência de solicitações externas. Salvar/compartilhar usam ponte Android simulada no navegador. O relatório distingue esta passagem de dados da integração de produção, ainda pendente.
