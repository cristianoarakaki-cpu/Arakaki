# DOCX offline — avaliação executada

Escopo: tarefa #6, branch `prisma-pdf-v1.15.0-docx`. Não é uma versão instalável concluída.

## Resultado concreto

LibreOfficeDev Linux 26.8.0.0.alpha0 foi executado em um DOCX sintético de três páginas. O PDF gerado foi aberto/renderizado e inspecionado com pdfinfo, pdftotext, pdfimages e pdffonts. Marcadores das três páginas, tabela, imagem, categorias do gráfico nativo, cabeçalho/rodapé e última página em paisagem foram encontrados. SHA-256 do DOCX antes/depois permaneceu igual. Evidência: `desktop-evidence.json`; gerador/comando reproduzível: `tools/docx/desktop_probe.py`.

Isso demonstra exportação desktop de um documento sintético, **não conversão no Android nem fidelidade universal ao Microsoft Word**. Gráficos OLE não foram testados; não há comparação visual de referência produzida pelo Word. As fontes padrão de títulos foram substituídas por Carlito/Caladea. Portanto, o requisito de preservar todas as fontes/paginação não está aprovado.

## LibreOfficeKit no Android

Fontes oficiais consultadas:

- https://github.com/LibreOffice/core/blob/master/include/LibreOfficeKit/LibreOfficeKit.h — funções `documentLoad`, `documentLoadWithOptions`, `saveAs`, renderização de fontes; cabeçalho MPL 2.0.
- https://github.com/LibreOffice/core/blob/master/android/README.md — núcleo nativo `liblo-native-code.so`, JNI e execução separada da thread de UI.
- https://github.com/LibreOffice/core/blob/master/README.cross — toolchain Android NDK/SDK, componentes estáticos agrupados em biblioteca nativa específica do app.
- https://github.com/LibreOffice/core/blob/master/COPYING.MPL — texto da licença MPL 2.0. Dependências adicionais e licenças de fontes precisam de inventário próprio antes de redistribuir.

A prova `engine/probe` reutiliza LibreOfficeKit 26.2.7.3 da distribuição oficial F-Droid, com APKs fixados por SHA-256. As classes JNI da mesma versão e licença MPL estão no diretório de prova; os binários são baixados no CI e não incorporados ao Git. Inventário completo de licenças de dependências/fontes para redistribuição no produto permanece pendente.

A execução 48649300249 compilou um app separado e converteu DOCX realmente nos emuladores Android API 26 e 35 x86_64, sem permissão INTERNET. Os dois PDFs/artifacts foram baixados e seus hashes/relatórios conferidos. Passaram nove verificações no documento sintético, registradas em `native-evidence.json`. Não é integração com o aplicativo principal. ARM64 físico, OLE e fidelidade contra referência Word não foram aprovados. A checagem de uma fonte explícita não garante preservação de todas as fontes.

## Contrato de integração reservado

`window.PrismaDocxEngine` precisa expor `available: true` e `convert(file, {signal})`, retornando `{pdf: Uint8Array, fontSubstitutions: string[]}`. O adaptador está implementado em assets/docx-native.js e DocxBridge/DocxActivity, com transporte em blocos e execução no processo :docx. Ausência gera erro explícito e não produz PDF. Substituições de fontes relatadas pelo adaptador bloqueiam exportação. A conversão instala filtro seccomp no worker antes de carregar o LibreOffice; novos sockets de rede são recusados e os testes IPv4/IPv6 são obrigatórios para iniciar. O filtro é herdado pelos workers criados pelo motor. Recursos/documentos externos são recusados na validação de relacionamentos; hiperlinks passivos não são visitados. Limites: 25 MB de entrada, 60 MB de saída, 115 segundos na Activity e 120 segundos no adaptador; temporários privados são removidos em conclusão/erro/cancelamento e ao reiniciar. A Activity é privada e usa processo separado, reiniciado a cada conversão. Esses controles não constituem isolamento de UID do restante do app.

## Assinatura: impedimento independente

A chave privada de `com.arakaki.prismapdf` não está no ambiente recriado. Busca por `.p12`, `.jks` e `.keystore` em workspace/temporários não encontrou cópia. O certificado público fixado é `d18f4521fca495304f05a12303eebeb23454cc112b4f8d82ba6c8ce32e62fa0e`. Um APK público contém o certificado, não a chave privada necessária para assinar a atualização.

Não foi criada outra identidade. `update.json`, distribuições assinadas e Releases permanecem na 1.14.0. Restaurar a chave original é necessário para entregar atualização instalável; gerar uma chave nova não resolve compatibilidade da instalação existente.


## Integração executada no aplicativo principal

A execução 48653659502 converteu o DOCX pelo WebView, adaptador e Activity nativa reais no Android 15 x86_64. Não usou motor nem transporte simulados. Passaram seis seleções, miniaturas, ampliação, arquivos individuais, biblioteca, temas e original intacto; temporários removidos. A compilação ARM64 e regressão passaram em 48653659311. Evidência inicial: integration-evidence.json.

O Android 8 da imagem de CI possui WebView69, sem os recursos JavaScript já exigidos pelo aplicativo estável; a UI não abriu e seu teste falhou. Na rodada seguinte 48655659801 foram aprovados o fluxo completo API35 e a Activity nativa de produção API26, explicitamente sem declarar a UI API26 aprovada. Compatibilidade do app continua exigindo WebView atualizado, como antes.

O pacote de compilação padrão contém arm64-v8a; x86_64 é usado nos emuladores. ARMv7/32 bits e execução física ARM64 não estão aprovados nesta candidata. Não substituir o canal estável até resolver os requisitos de distribuição e assinatura original.


## Fontes ausentes e licenças

Callbacks JNI foram ajustados em Document.java/Office.java para receber o primeiro LOK_CALLBACK_FONTS_MISSING (57) durante o vínculo do documento. Se o motor reportar fonte ausente, o aplicativo recusa exportar e informa os nomes; o documento original permanece intacto. A execução 48656416285 aprovou o bloqueio com fonte sintética inexistente e preservação da biblioteca após erro. Ausência de callback não equivale a garantia de fidelidade universal de layout ou de todas as variantes tipográficas.

COPYING, COPYING.LGPL, COPYING.MPL, NOTICE e o documento upstream completo de licenças/avisos de terceiros acompanham assets/legal/libreoffice, junto aos links dos fontes correspondentes do F-Droid e das modificações Java do Prisma. Os 100 recursos/binários do motor no candidato ARM64 são comparados com o inventário fixado. O guard é compilado separadamente com o NDK; o motor nativo permanece sem modificações.
