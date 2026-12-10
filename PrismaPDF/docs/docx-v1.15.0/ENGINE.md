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

O repositório Prisma não contém essa biblioteca nativa, JNI, recursos do LibreOffice ou conjunto de fontes equivalente ao documento. O ambiente possui um LibreOffice Linux, que não pode ser empacotado como biblioteca Android. NDK/SDK Android não estão instalados neste computador; a compilação do APK existente ocorre no CI. A primeira tentativa Git HTTPS falhou na conexão com o proxy; uma verificação posterior com permissão de rede confirmou acesso à referência oficial. As fontes de avaliação foram lidas pelo conector GitHub. Isso não produziu os artefatos nativos Android necessários.

Não foi encontrado um AAR/port Android integrado e validado neste projeto. Não há prova em ARM64/ARMv7 ou Android API 26. A mera existência da API `saveAs` não valida um port Android. Não foram incorporados binários de terceiros, conversão HTML, serviços remotos nem extração de texto apresentada como conversão fiel.

## Contrato de integração reservado

`window.PrismaDocxEngine` precisa expor `available: true` e `convert(file, {signal})`, retornando `{pdf: Uint8Array, fontSubstitutions: string[]}`. Não há implementação desse motor nesta branch. Ausência gera erro explícito e não produz PDF. Substituições de fontes relatadas pelo adaptador bloqueiam exportação. A integração futura deverá registrar versões/ABIs/licenças, proibir atualização de links externos e rede, executar em processo/thread isolado, limitar memória/tempo, respeitar cancelamento, usar temporários privados e removê-los em erro/cancelamento. Esses itens ainda não foram validados com um motor real no Android.

## Assinatura: impedimento independente

A chave privada de `com.arakaki.prismapdf` não está no ambiente recriado. Busca por `.p12`, `.jks` e `.keystore` em workspace/temporários não encontrou cópia. O certificado público fixado é `d18f4521fca495304f05a12303eebeb23454cc112b4f8d82ba6c8ce32e62fa0e`. Um APK público contém o certificado, não a chave privada necessária para assinar a atualização.

Não foi criada outra identidade. `update.json`, distribuições assinadas e Releases permanecem na 1.14.0. Restaurar a chave original é necessário para entregar atualização instalável; gerar uma chave nova não resolve compatibilidade da instalação existente.
