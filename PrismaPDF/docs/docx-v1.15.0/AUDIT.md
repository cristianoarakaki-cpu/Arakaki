# Auditoria — 20 grupos

Estado: motor conectado ao Prisma na candidata 1.15.0/code 18. Conversão completa pelo aplicativo passou no Android 15 x86_64; Activity nativa de produção passou no Android 8 x86_64, cuja UI não foi aprovada na imagem de CI com WebView69. Compilação ARM64 e regressão executadas; APK ainda sem assinatura original. As evidências e seus limites estão nos complementos abaixo. Os 20 grupos são uma auditoria com estados distintos, não uma declaração de 20 aprovações.

| # | Grupo | Estado e evidência executada |
|---|---|---|
| 1 | Motor LibreOfficeKit | Integrado: DOCX → adaptador JS → ponte → Activity no processo :docx → PDF → miniaturas. Fluxo completo real passou API35; Activity nativa API26. ARM64 compilado, execução física pendente. |
| 2 | Licenças e dependências | APKs F-Droid fixados por SHA-256; inventário de recursos/binários. COPYING/MPL/LGPL, NOTICE, avisos completos de terceiros/fontes e links das fontes correspondentes incluídos. Modificações JNI documentadas. |
| 3 | DOCX válido/inválido | Passaram 10 casos de contêiner local/CI e conversão real do sintético. Validação adicional nativa de ZIP e relacionamentos implementada. Não é fuzzing do parser. |
| 4 | Senha/macros/arquivos grandes | Triagem executada: senha/envelope OLE/macros/tamanho/expansão recusados. Não foi testado todo formato de documento protegido no motor real. |
| 5 | Gráfico Word nativo | Categorias conferidas em PDFs Android; barras inspecionadas na renderização do sintético nativo. Não garante todos os tipos de gráfico. |
| 6 | Gráficos OLE incorporados | Pendente: sem fixture OLE e sem referência Word; não aprovado. |
| 7 | Tabelas e imagens | Valores de tabela e imagem incorporada verificados no sintético Android. Igualdade pixel a pixel com Word pendente. |
| 8 | Fontes | Bloqueio real de fonte inexistente passou no aplicativo. Callback 57 é registrado antes do carregamento para preservar o aviso inicial. Não comprova identidade universal de todas as fontes com Word; fontes proprietárias não são incluídas. |
| 9 | Margens/orientação | Retrato e última paisagem conferidos nas conversões/exportações reais. Igualdade de margens com referência Word pendente. |
| 10 | Paginação/cabeçalho/rodapé | Três marcadores nas páginas esperadas, cabeçalho/rodapé verificados no sintético Android. Não generaliza para todos os documentos. |
| 11 | Miniaturas | Três miniaturas produzidas pelo fluxo DOCX completo no Prisma API35. Também passou seleção de PDFs nativos em navegador. |
| 12 | Ampliação | Leitor abriu a página 3 no APK; zoom 200% e retorno foram testados anteriormente no navegador. |
| 13 | Primeira/última página | Passou no APK: texto e orientação das páginas exportadas conferidos. |
| 14 | Todas/páginas específicas | Passou no APK: três páginas e seleção 1,3 com texto/orientação conferidos. |
| 15 | Intervalos/erros | Intervalo 2–3 passou no APK; recusas de números e limites executadas no core/navegador. |
| 16 | Seleção pelas miniaturas | Páginas 1 e 3 passaram no APK, com texto dos PDFs exportados conferido. |
| 17 | Único/individuais e destinos | APK gerou único e três individuais; biblioteca real preservada. Salvar/compartilhar pela ponte simulada passaram no navegador; SAF/compartilhamento físico ainda não executados. |
| 18 | Original/offline/cancelamento | Hash original intacto, guard nativo confirmou IPv4/IPv6 recusados antes de iniciar; temporários removidos em sucesso/erro. Cancelamento nativo e reconversão passaram na rodada final indicada abaixo. |
| 19 | Regressão/temas/preferências | Regressão completa das ferramentas no CI passou; cinco interfaces claro/escuro e persistência no navegador. Cinco interfaces passaram no APK. Sem migração da biblioteca/preferências. Atualização física sobre 1.14.0 não executada. |
| 20 | APK/assinatura/atualização | Compilação ARM64 1.15.0/code18 realizada. Chave original ausente; assinador recusou a operação. Release, instalação sobre 1.14.0 e ativação de update.json bloqueadas. Sem chave substituta ou mudança no canal estável. |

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

**Decisão: NÃO LIBERAR.** O motor está integrado e testado com escopo acima. Permanecem chave original, validações de fidelidade (incluindo OLE/referência Word) e execução em outros dispositivos/ABIs. Nenhuma liberação, assinatura original ou atualização interna é declarada como concluída.


## Complemento: conversão nativa Android executada

Execução [48649300249](https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48649300249), commit `013c513f975ad7dec0941811c7177bf7b9a457f9`: sucesso nas APIs 26 e 35, emuladores x86_64. `native-evidence.json` registra relatórios e hashes dos dois artifacts baixados e conferidos. Este complemento atualiza o escopo dos grupos 3–10 e 18; não transforma os demais requisitos pendentes em aprovados.

Foi compilado e executado um app separado (`com.arakaki.prismapdf.engineprobe`), sem permissão INTERNET. LibreOfficeKit 26.2.7.3 converteu um DOCX sintético real em PDF de três páginas. Passaram nove verificações: três marcadores de página, tabela, categorias do gráfico, cabeçalho/rodapé, orientação retrato/paisagem, imagem incorporada e presença da fonte explicitamente definida. O hash do DOCX permaneceu idêntico. Não houve envio a servidor por esse processo sem permissão de rede.

Limites: não é o aplicativo principal; o adaptador `PrismaDocxEngine` continua ausente em produção. A presença de Liberation Serif não prova preservação de todas as fontes: os PDFs também contêm Carlito e Caladea. Não foram aprovados fidelidade contra Microsoft Word, OLE, fontes arbitrárias ausentes, execução ARM64 física, serviço isolado de produção, cancelamento JNI e atualização com assinatura original. A chave original continua ausente; nenhuma release ou alteração de update.json foi realizada.

Correções antes do sucesso: removido contexto inválido no workflow; corrigidos PATH do adb e perfil AVD explícito; delimitados comandos de diagnóstico; corrigida leitura prematura do relatório, pois adb exec-out podia retornar código zero com mensagem de arquivo inexistente. Os ciclos falhos/cancelados não são contados como testes aprovados. A execução acima repetiu compilação, inicialização, conversão e verificação nos dois Androids.


## Complemento: seleção com PDFs nativos reais

Execução [48651132728](https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48651132728), commit `37286dfba615324fe5791230d38770f69a1b0a5e`: ambas APIs 26 e 35 passaram novamente a conversão e a etapa posterior de seleção. Artifacts baixados, SHA-256 conferidos e relatórios inspecionados em `selection-evidence.json`.

Atualiza o escopo dos grupos 11–19: cada PDF convertido no Android alimentou explicitamente `PrismaWord.openPdf` no navegador. Passaram miniaturas das três páginas, seis formas de seleção, texto das páginas exportadas, orientação da última página, ampliação, PDF único/três individuais e respectivos nomes, biblioteca IndexedDB persistente após recarregar, cinco interfaces claro/escuro em 320px e ausência de solicitações externas/erros JavaScript. Os hashes dos arquivos originais permaneceram idênticos. Salvar e compartilhar usaram ponte simulada, sem testar SAF/compartilhamento físico. Regressão completa anterior continua documentada na execução 48639123764; nenhuma ferramenta de produção foi modificada neste complemento.

Este teste não implementa o adaptador DOCX do app principal. Não declara atualização instalável, assinatura original ou fidelidade universal concluídas. A árvore `main/PrismaPDF` foi reconferida e permanece `6cff9f175cc27d568be10ebcb8a5505662d8d623`.


## Integração no aplicativo — execuções e correções

- 48653659311: regressão completa e compilação ARM64 aprovadas, commit 89dae6cd70bd3c37421fb10e49000ad5b99c4068.
- 48653659502: fluxo completo aprovado API35; UI API26 falhou antes da conversão devido ao WebView69 da imagem. Os artifacts foram baixados e conferidos, incluindo o diagnóstico de falha. Não se declara UI API26 aprovada.
- 48655659801: fluxo completo API35 e Activity nativa de produção API26 aprovados. O relatório API26 declara expressamente o escopo nativo.
- 48656416285: conversão normal e recusa de fonte ausente aprovadas no app API35; Activity nativa API26 aprovada. Corrigida a ordem de registro do callback para não perder o primeiro aviso de fontes.
- Corrigida também a recriação da Activity da prova antiga durante mudanças de configuração, que podia iniciar dois workers sobre o mesmo arquivo e causar FileNotFoundException. Essa falha ocorreu na execução 48652024348; não é registrada como sucesso.

A assinatura foi novamente tentada pelo script oficial: operação recusada porque credentials.json/private.p12 originais não existem no armazenamento privado. O teste não gerou chave nova. Pacotes com certificado temporário servem exclusivamente ao emulador e não são publicados como atualização.


## Rodada final executada — candidata sem assinatura

Código `0fdb0dc1f2da808acc8726fe48cb6aa155cbc90e`:

- [48657297554](https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48657297554): sucesso nas duas APIs, com escopos distintos. API35 executou todo o fluxo DOCX dentro do Prisma, incluindo bloqueio de fontes ausentes, cancelamento pelo botão Voltar nativo e conversão seguinte, sem perder a biblioteca. API26 executou a Activity de produção e guard nativo; UI permanece não aprovada nessa imagem antiga de WebView.
- [48657297707](https://github.com/cristianoarakaki-cpu/Arakaki/actions/runs/48657297707): regressão completa e compilação ARM64 aprovadas; o verificador leu o APK real e conferiu manifesto, ausência de debug/assinatura, Activity privada em :docx, assets modificados, 100 arquivos do motor contra inventário, guard nativo, licenças e limite de tamanho do updater.
- APK 1.15.0/code18/minSdk26, 95.730.961 bytes, SHA-256 `61c799e190a517b83a90bd88855f3dc045d22136672b4b82dac1ff2d219f6e7a`. Sem assinatura e não instalável como atualização.
- Artifacts de evidência foram baixados e seus SHA-256/JSONs conferidos. PDF do APK aberto com pypdf: três páginas, marcadores corretos e última paisagem. Detalhes em final-integration-evidence.json.
- Main/PrismaPDF e update.json reconferidos: versão estável 1.14.0/code17, árvore 6cff9f175cc27d568be10ebcb8a5505662d8d623. Não houve publicação de release ou ativação de atualização.

**Entrega parcial verificável:** motor conectado, APK compilado, testes executados. Assinatura original/publicação/atualização não concluídas por ausência da chave privada. Os limites de fidelidade e plataforma dos grupos acima continuam explícitos; não há declaração de 20 grupos totalmente aprovados.
