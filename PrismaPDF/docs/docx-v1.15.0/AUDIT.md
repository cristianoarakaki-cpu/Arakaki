# Auditoria — 20 grupos

Estado inicial: implementação parcial, antes da execução do CI da branch. Não há APK instalável liberado. Os grupos abaixo distinguem execução desktop, entrada ZIP, seleção sobre PDF de teste, revisão estática e impedimentos reais. Nenhum teste Android de conversão foi executado.

| # | Grupo | Estado e evidência executada |
|---|---|---|
| 1 | Motor LibreOfficeKit | Parcial: API oficial e port Android inspecionados; conversão Linux real executada. JNI/ABIs Android ausentes. |
| 2 | Licenças e dependências | Parcial: MPL 2.0 e documentação oficial lidas; inventário de binários/fontes para Android pendente. |
| 3 | DOCX válido/inválido | Passou local: 10 casos de contêiner ZIP, incluindo truncamento, ausência de partes e nomes perigosos. Não valida renderização. |
| 4 | Senha/macros/arquivos grandes | Passou local na triagem: flags de senha, envelope OLE, macros, tamanho e expansão recusados. Motor real com documentos protegidos não executado. |
| 5 | Gráfico Word nativo | Passou no sintético Linux: categorias CAT_A/CAT_B e barras no PDF renderizado. Android não testado. |
| 6 | Gráficos OLE incorporados | Bloqueado: sem fixture OLE comparada e sem motor Android. |
| 7 | Tabelas e imagens | Passou no sintético Linux: valores da tabela e imagem encontrada no PDF/renderização. Comparação pixel a pixel com Word pendente. |
| 8 | Fontes | Não aprovado: Calibri/Cambria padrão foram substituídas por Carlito/Caladea no Linux. Fontes equivalentes no Android ausentes. |
| 9 | Margens/orientação | Parcial: PDF de três páginas e última em paisagem inspecionados; igualdade visual de margens com Microsoft Word não comprovada. |
| 10 | Paginação/cabeçalho/rodapé | Passou no sintético Linux: três marcadores nas páginas esperadas, cabeçalho e rodapé presentes. Não generaliza para documentos reais/Android. |
| 11 | Miniaturas | Pendente CI: quatro páginas de PDF de teste. Não é teste de conversão DOCX. |
| 12 | Ampliação | Pendente CI: abrir página escolhida no leitor e usar zoom, preservando seleção ao voltar. |
| 13 | Primeira/última página | Passou core local; UI/exportação pendentes CI sobre PDF de teste. |
| 14 | Todas/páginas específicas | Passou core local; UI/exportação pendentes CI sobre PDF de teste. |
| 15 | Intervalos/erros | Passou core local: seis seleções e seis recusas. UI pendente CI. |
| 16 | Seleção pelas miniaturas | Pendente CI, sobre PDF de teste. |
| 17 | Único/individuais e destinos | Pendente CI: PDF real de teste com salvar/compartilhar simulados pela ponte do navegador e biblioteca IndexedDB real. Android SAF/compartilhamento físico não executado. |
| 18 | Original/offline/cancelamento | Original sintético Linux hash idêntico. Cancelamento/UI sem upload pendentes CI; adaptador simulado não comprova cancelamento JNI real. Nenhum conversor de rede foi implementado. |
| 19 | Regressão/temas/preferências | Pendente CI: ferramentas antigas, cinco interfaces claro/escuro, biblioteca e preferência existentes. Sem migração de schema ou mudança de chaves de preferência. |
| 20 | APK/assinatura/atualização | Pendente compilação CI. Assinatura/instalação sobre 1.14.0 bloqueadas: chave privada não encontrada no ambiente recriado. Releases/update.json não serão alterados. |

Evidências locais executadas: `desktop-evidence.json`, `tools/test_docx_container.py`, `tools/test_docx_core.cjs`, `tools/docx/desktop_probe.py`. Estados CI serão atualizados somente após execução e inspeção dos resultados. Não há autorização técnica para publicar DOCX como funcional no Android.
