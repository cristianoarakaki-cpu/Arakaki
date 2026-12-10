# Auditoria — 20 grupos

Estado após execução: implementação parcial. CI completo passou em https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48639123764, código `0269199da4722e7a8088052288c228227f67932f`. APK não assinado compilado e inspecionado; não há APK instalável liberado. Os grupos abaixo distinguem execução desktop, entrada ZIP, seleção sobre PDF de teste, revisão estática e impedimentos reais. A prova nativa Android posterior está registrada no complemento abaixo e em native-evidence.json; não equivale à integração no Prisma.

| # | Grupo | Estado e evidência executada |
|---|---|---|
| 1 | Motor LibreOfficeKit | Parcial: conversão real Linux e prova JNI Android x86_64 APIs 26/35 executadas. Integração no app principal pendente. |
| 2 | Licenças e dependências | Parcial: MPL 2.0 e documentação oficial lidas; inventário de binários/fontes para Android pendente. |
| 3 | DOCX válido/inválido | Passou local: 10 casos de contêiner ZIP, incluindo truncamento, ausência de partes e nomes perigosos. Não valida renderização. |
| 4 | Senha/macros/arquivos grandes | Passou local na triagem: flags de senha, envelope OLE, macros, tamanho e expansão recusados. Motor real com documentos protegidos não executado. |
| 5 | Gráfico Word nativo | Passou no sintético Linux: categorias CAT_A/CAT_B e barras no PDF renderizado. Categorias também verificadas no sintético Android APIs 26/35; fidelidade visual contra Word pendente. |
| 6 | Gráficos OLE incorporados | Bloqueado: sem fixture OLE comparada; prova Android não cobre OLE. |
| 7 | Tabelas e imagens | Passou no sintético Linux: valores da tabela e imagem encontrada no PDF/renderização. Comparação pixel a pixel com Word pendente. |
| 8 | Fontes | Não aprovado: Calibri/Cambria padrão foram substituídas por Carlito/Caladea no Linux. No Android, Liberation Serif explícita presente; PDFs também contêm Carlito/Caladea, sem prova de preservação universal. |
| 9 | Margens/orientação | Parcial: PDF de três páginas e última em paisagem inspecionados; igualdade visual de margens com Microsoft Word não comprovada. |
| 10 | Paginação/cabeçalho/rodapé | Passou no sintético Linux: três marcadores nas páginas esperadas, cabeçalho e rodapé presentes. Mesmo resultado no sintético Android APIs 26/35; não generaliza para documentos reais. |
| 11 | Miniaturas | Passou no CI: quatro miniaturas de PDF de teste. Não é teste de conversão DOCX. |
| 12 | Ampliação | Passou no CI: página 4 aberta no leitor, zoom 200% e seleção preservada ao voltar. |
| 13 | Primeira/última página | Passou core e CI: UI/exportação sobre PDF de teste, incluindo recorte e rotação da última página. |
| 14 | Todas/páginas específicas | Passou core e CI: UI/exportação sobre PDF de teste, incluindo recorte e rotação da última página. |
| 15 | Intervalos/erros | Passou core e CI: seis seleções, seis recusas e intervalo 2–4 sobre PDF de teste. |
| 16 | Seleção pelas miniaturas | Passou no CI: combinação das páginas 1 e 4 pelas miniaturas, sobre PDF de teste. |
| 17 | Único/individuais e destinos | Passou no CI: PDF único e quatro individuais, nomes/contagens conferidos; salvar/compartilhar pela ponte simulada e biblioteca IndexedDB real. Android SAF/compartilhamento físico não executado. |
| 18 | Original/offline/cancelamento | Original sintético Linux hash idêntico. CI sem solicitações externas/erros JavaScript; cancelamento funcionou com adaptador simulado, sem comprovar cancelamento JNI real. Nenhum conversor de rede foi implementado. |
| 19 | Regressão/temas/preferências | Passou no navegador CI: ferramentas antigas, cinco interfaces claro/escuro, biblioteca e preferências persistentes. Instalação física sobre versão antiga não executada. Sem migração de schema ou mudança de chaves de preferência. |
| 20 | APK/assinatura/atualização | Compilação CI passou; ZIP/manifesto/assets inspecionados: pacote original, 1.15.0/code 18, minSdk 26. Script oficial de assinatura recusou a operação. Assinatura/instalação sobre 1.14.0 bloqueadas: chave privada não encontrada no ambiente recriado. Releases/update.json não serão alterados. |

Evidências locais executadas: `desktop-evidence.json`, `tools/test_docx_container.py`, `tools/test_docx_core.cjs`, `tools/docx/desktop_probe.py`. CI foi executado e os resultados inspecionados. Os grupos com escopo limitado, bloqueados ou não aprovados não equivalem a testes Android concluídos. Os requisitos técnicos para liberar DOCX como funcional no Android ainda não foram atendidos.

## Correções e repetição

1. Ciclo 48638288425 falhou ao conferir arquivos individuais antes de terminarem os salvamentos assíncronos pela ponte do teste. Corrigida a espera de cada salvamento; os nomes e PDFs individuais foram conferidos no ciclo seguinte.
2. Ciclo 48638580724 passou os novos testes, mas a regressão encontrou seletor ambíguo entre Extrair páginas e Word para PDF — Extrair páginas. Corrigido o helper para o nome exato, sem renomear a ferramenta antiga.
3. Ciclo 48639123764 executou novamente toda a suíte e compilou o APK; conclusão success. Logs distinguem motor ausente, adaptador de cancelamento simulado e PDF de teste sem conversão Word.

## Artefato inspecionado

- Artifact CI: `16452079560`, ZIP SHA-256 `dcb068e3596e9c1fcc762ca2b48155e0dcc8c6827a0a4687a6a1de55ba023c19`.
- APK não assinado: SHA-256 `59f5e322b6c0d3cf8a7531f6dce4c1aeb1b3ff7116795e46a5bc0ac19a327018`, 14.727.043 bytes.
- `verify_candidate.py` leu o manifesto Android binário: `com.arakaki.prismapdf`, 1.15.0, versionCode 18, minSdk 26; comparou os assets modificados e integridade ZIP. Assinatura não existe, conforme esperado.
- Tentativa com `sign_private_local.py` recusada por ausência da chave privada original. Não foi gerada chave substituta.
- `main/PrismaPDF` foi comparado por hash da árvore Git com a base estável: ambos `6cff9f175cc27d568be10ebcb8a5505662d8d623`. A alteração JPEG anterior à definição de escopo foi revertida; nenhuma distribuição ou atualização foi publicada.

**Decisão: NÃO LIBERAR.** Faltam motor Android integrado/validado, fidelidade de fontes/layout (incluindo OLE e referência Word) e chave original. Nenhuma liberação, assinatura original ou atualização interna é declarada como concluída.


## Complemento: conversão nativa Android executada

Execução [48649300249](https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48649300249), commit `013c513f975ad7dec0941811c7177bf7b9a457f9`: sucesso nas APIs 26 e 35, emuladores x86_64. `native-evidence.json` registra relatórios e hashes dos dois artifacts baixados e conferidos. Este complemento atualiza o escopo dos grupos 3–10 e 18; não transforma os demais requisitos pendentes em aprovados.

Foi compilado e executado um app separado (`com.arakaki.prismapdf.engineprobe`), sem permissão INTERNET. LibreOfficeKit 26.2.7.3 converteu um DOCX sintético real em PDF de três páginas. Passaram nove verificações: três marcadores de página, tabela, categorias do gráfico, cabeçalho/rodapé, orientação retrato/paisagem, imagem incorporada e presença da fonte explicitamente definida. O hash do DOCX permaneceu idêntico. Não houve envio a servidor por esse processo sem permissão de rede.

Limites: não é o aplicativo principal; o adaptador `PrismaDocxEngine` continua ausente em produção. A presença de Liberation Serif não prova preservação de todas as fontes: os PDFs também contêm Carlito e Caladea. Não foram aprovados fidelidade contra Microsoft Word, OLE, fontes arbitrárias ausentes, execução ARM64 física, serviço isolado de produção, cancelamento JNI e atualização com assinatura original. A chave original continua ausente; nenhuma release ou alteração de update.json foi realizada.

Correções antes do sucesso: removido contexto inválido no workflow; corrigidos PATH do adb e perfil AVD explícito; delimitados comandos de diagnóstico; corrigida leitura prematura do relatório, pois adb exec-out podia retornar código zero com mensagem de arquivo inexistente. Os ciclos falhos/cancelados não são contados como testes aprovados. A execução acima repetiu compilação, inicialização, conversão e verificação nos dois Androids.


## Complemento: seleção com PDFs nativos reais

Execução [48651132728](https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48651132728), commit `37286dfba615324fe5791230d38770f69a1b0a5e`: ambas APIs 26 e 35 passaram novamente a conversão e a etapa posterior de seleção. Artifacts baixados, SHA-256 conferidos e relatórios inspecionados em `selection-evidence.json`.

Atualiza o escopo dos grupos 11–19: cada PDF convertido no Android alimentou explicitamente `PrismaWord.openPdf` no navegador. Passaram miniaturas das três páginas, seis formas de seleção, texto das páginas exportadas, orientação da última página, ampliação, PDF único/três individuais e respectivos nomes, biblioteca IndexedDB persistente após recarregar, cinco interfaces claro/escuro em 320px e ausência de solicitações externas/erros JavaScript. Os hashes dos arquivos originais permaneceram idênticos. Salvar e compartilhar usaram ponte simulada, sem testar SAF/compartilhamento físico. Regressão completa anterior continua documentada na execução 48639123764; nenhuma ferramenta de produção foi modificada neste complemento.

Este teste não implementa o adaptador DOCX do app principal. Não declara atualização instalável, assinatura original ou fidelidade universal concluídas. A árvore `main/PrismaPDF` foi reconferida e permanece `6cff9f175cc27d568be10ebcb8a5505662d8d623`.
