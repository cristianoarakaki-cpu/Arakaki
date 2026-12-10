> Desenvolvimento 1.15.0 DOCX (#6): **não liberado**. Validação de entrada e seleção/exportação de páginas PDF implementadas e testadas. Motor offline conectado ao aplicativo, com validação nativa e testes completos em Android 15. Fidelidade universal, outros dispositivos e assinatura original continuam pendentes. Veja [auditoria de 20 grupos](docs/docx-v1.15.0/AUDIT.md) e [avaliação do motor](docs/docx-v1.15.0/ENGINE.md). A versão estável continua 1.14.0.

# Prisma PDF — Android, offline primeiro

Aplicativo novo, com interface e implementação próprias. Pacote `com.arakaki.prismapdf`, separado dos apps Folha anteriores.

## Instalar sem cadastrar senha

[Baixar versão estável 1.14.0](https://github.com/cristianoarakaki-cpu/Arakaki/releases/download/prisma-v1.14.0/Prisma-PDF.apk) · [Página da versão](https://github.com/cristianoarakaki-cpu/Arakaki/releases/tag/prisma-v1.14.0)

O Android pede autorização para instalar o APK. O usuário não precisa de conta no app, senha, GitHub Secrets ou chave de assinatura. A instalação em aparelho ainda deve ser validada pelo proprietário. O código, os testes em navegador e a compilação já foram verificados.

## Ferramentas locais

Leitor PDF com pesquisa; OCR em português, inglês e espanhol; boletos por texto, barras ITF e OCR com verificação de dígitos; juntar, extrair e girar páginas; otimizar estrutura; JPG/PNG para PDF; PDF para PNG e TXT. Salvamento e compartilhamento usam o Android. A biblioteca só guarda cópias quando o usuário toca Guardar.

Bibliotecas e modelos vêm no APK. Não há conta, telemetria, upload automático ou CDN durante o uso. Os arquivos não são enviados a um servidor para serem processados.

## Ações online opcionais

O controle Permitir ações online começa desligado. Quando ativado, permite importar PDFs de links HTTPS públicos e consultar/baixar novas versões no GitHub. O WebView bloqueia destinos externos; as requisições escolhidas pelo usuário usam a camada nativa. Não há conversão remota; a candidata 1.15.0 inclui Word para PDF offline. Excel não está incluído.

## Assinatura e publicação sem secrets do usuário

O APK é assinado fora do repositório, com uma chave privada mantida em armazenamento protegido do ambiente de execução. A chave e a credencial gerada automaticamente não são incluídas no APK, no repositório ou em artifacts públicos. O certificado público está em `signing/certificate.sha256`.

A preservação dessa chave privada é indispensável para assinar versões futuras que atualizem a mesma instalação. O workspace privado não substitui um cofre durável ou um backup privado permanente; se esse ambiente for substituído sem preservar a chave, não será possível recriá-la a partir do APK. Não anuncie assinatura automática na nuvem: a Action de compilação apenas valida; a assinatura precisa ocorrer no ambiente que possui essa chave.

`distribution/` preserva o APK já assinado, dividido em partes com hashes. A Action **Publicar Prisma PDF assinado** reúne as partes, verifica SHA-256, assinatura, certificado fixado, alinhamento, pacote e versão, publica o arquivo e baixa novamente a release para conferir a integridade antes de atualizar `PrismaPDF/update.json`. Não substitui releases públicas existentes nem rebaixa versões. Não requer senha ou secret do usuário.

Para uma atualização, compile as mudanças, use `tools/sign_private_local.py` no ambiente privado que contém `/workspace/.prisma-signing/active` para assinar com a mesma chave privada, aumente versão/código e substitua todas as partes e os metadados de distribuição no mesmo commit. O app verifica pacote, versão, assinatura e hash antes de abrir o instalador. O Android solicita confirmação; não há instalação silenciosa.

Os scripts experimentais de chave criptografada permanecem como infraestrutura e testes, mas não são invocados pelas Actions ativas. Não gere outra chave para esta identidade. O fluxo anterior de PRISMA_SIGNING_PASSWORD foi retirado da automação de compilação.

## Desenvolvimento e dependências

JDK 17, Android SDK plataforma/build-tools 35, NDK 27.2.12479018, Python 3 e Node.js. `bash PrismaPDF/build.sh verify` valida uma compilação sem assinatura. `tools/vendor.py` reconstitui bibliotecas empacotadas e verifica todos os hashes, sem internet. Configure as ferramentas de desenvolvimento uma vez; o app usa os arquivos locais.

PDF-lib 1.17.1 (MIT), PDF.js 3.11.174, Tesseract.js/core 5.1.1 e modelos @tesseract.js-data por/eng/spa 1.0.0 (Apache-2.0). Os avisos completos acompanham o APK em `assets/THIRD-PARTY-NOTICES.txt` e os arquivos vendor. PDF.js usa sempre `isEvalSupported: false`.

## Limites e validação

Android 8+ com WebView atualizado. 25 MB por arquivo, 20 entradas e 60 MB no total; OCR/boletos até 12 páginas; PNG até 20 páginas. PDFs com senha devem ser desbloqueados antes. OCR pode errar e rasteriza páginas; revise o resultado. Regravar arquivos pode invalidar assinaturas digitais. Otimizar a estrutura não garante redução de tamanho.

A leitura de boletos não verifica autenticidade ou beneficiário. Confira os dados no banco antes de pagar. Barras ITF devem estar horizontais e nítidas. A biblioteca local é apagada ao desinstalar ou limpar os dados do app.

Passaram testes de regras, ITF sintético, operações PDF, leitor, busca, biblioteca e OCR português em navegador com solicitações externas bloqueadas, além da compilação Android. A importação HTTPS nativa real, a instalação e a atualização devem ser verificadas em aparelho.

## Versão 1.1.0

Três novas ferramentas locais: dividir até 20 páginas em PDFs individuais, numerar páginas com início entre 1 e 1.000.000 e aplicar marca d’água de texto com três intensidades. Todas aceitam seleção e ordem de páginas. Os originais não são sobrescritos. Numeração e marca consideram rotação e área visível (CropBox). Texto latino e pontuação são aceitos; emojis são recusados antes de produzir o arquivo. Uma marca visual não impede edição posterior.

## Versão 1.2.0

Remoção de páginas com seleção obrigatória e preservação de ao menos uma página; inserção de até 20 páginas em branco no início, fim ou entre páginas, em A4 retrato/paisagem e Carta. Consulta de dados básicos e limpeza do Info e XMP do catálogo: não é anonimização e não remove conteúdo, comentários, anexos ou metadados de páginas. Busca de ferramentas na tela inicial. Os resultados continuam sendo cópias que o usuário escolhe salvar.

## Versão 1.3.0

Modo claro, escuro ou conforme o sistema, com seletor em Sobre e atalho no cabeçalho. Preferência salva no aparelho, aplicada antes da renderização da interface e sincronizada às barras Android. O PDF conserva as cores originais. Favoritas locais por ferramenta, filtro e busca sem acentos. Leitor com zoom de ajuste à largura até 200% e salto para página validado. PDFs e biblioteca não são enviados à rede.

## Versão 1.3.1

Correção de texto saindo dos botões: cartões em duas colunas no celular (uma em telas até 340px), títulos e descrições com quebra segura e crescimento vertical. Alinhamento no topo e espaço próprio para favoritas. Cabeçalho adaptável e margem inferior calculada pela altura real da navegação. Validação visual com larguras de 320 a 960px e simulação de fonte ampliada de 100% a 200%.

## Versão 1.4.0 — Ocultar dados

Análise local de até 12 páginas, com texto + OCR (padrão) ou só texto selecionável. Detecta possíveis CPF/RG/CNPJ, e-mails, telefones, CEP, nomes por campos e heurística, registros CRM/Coren/CRO/CRP/CREA/OAB e outros. Termos personalizados (até 100, um por linha) permitem localizar nomes, registros ou expressões específicas sem diferenciar acentos e maiúsculas. Sem lista de termos persistente nem upload. Nomes encontrados em campos são procurados nas outras páginas. Números são candidatos mesmo com checksum inválido: possíveis erros de OCR também exigem revisão.

Revisão por página com lista selecionável, prévia e retângulos manuais. Geração exige visualizar todas as páginas e confirmar a revisão; nenhum resultado é criado na análise. A cópia é um PDF novo somente com PNGs dos pixels já cobertos de preto, sem copiar páginas, texto, Info/XMP, formulários, anexos ou assinaturas do original. Não existe opção de retângulo reversível sobre o PDF original. O original permanece no aparelho; resultados só são salvos ou compartilhados quando solicitados.

Limitações: a detecção é heurística e pode omitir dados ou ter falsos positivos; imagens, escrita à mão, conteúdo mal posicionado, nomes sem padrão, QR codes e contexto exigem revisão. Texto/PDF e OCR podem reconhecer os mesmos dados e gerar marcações sobrepostas. Para evitar expor letras de um mesmo objeto textual, a máscara automática cobre o item/trecho inteiro que intersecta o dado; pode esconder conteúdo além do necessário. A cópia rasterizada perde pesquisa, acessibilidade textual, formulários e validade de assinaturas digitais. O recurso auxilia a minimização de dados, mas não certifica conformidade com a LGPD nem anonimização do documento.

## Versão 1.5.0 — Interfaces

Galeria em Sobre → Aparência, com atalho Escolher interface na tela inicial. Estilos Prisma, Neon, Aurora, Terminal e Essencial: variações de cores, bordas, fundos, tipografia e apresentação das ferramentas (cartões ou listas). Aplicação imediata, opção de restaurar Prisma e preferência local independente do modo claro/escuro/automático. Não afeta documentos, cores de PDFs, marcações de ocultação nem recursos offline. Todos os recursos visuais são arquivos locais, sem fontes, imagens ou estilos remotos.

## Versão 1.6.0 — Conferência da cópia final

Após gerar o PDF ocultado, o app reabre os bytes da cópia final e executa OCR offline em cada página. Procura as categorias escolhidas, os termos adicionais e os valores das marcações selecionadas. Alerta por página sem exibir os valores no resumo. Verifica também a ausência de texto, anexos/catálogo Names, formulários, XMP e anotações na cópia produzida.

Sem achados: disponibiliza o resultado com aviso de limitações do OCR. Com achados: permite voltar à página e acrescentar marcações ou disponibilizar a cópia com alertas após confirmação explícita; o estado no resumo não muda. Falha/interrupção: mostra conferência incompleta, bloqueia a disponibilização e permite repetir. Alterações nas marcações invalidam a conferência e retiram resultados anteriores.

Resumo opcional TXT: versão, data UTC, SHA-256 do PDF de saída, contagens de páginas/marcações e categorias de alertas, sem nomes, documentos, termos pesquisados ou nome do arquivo original. Não é certificado de anonimização ou de LGPD. Nenhum alerta significa apenas que o OCR não reconheceu os padrões procurados.

## Versão 1.7.0 — OCR reforçado

Módulo OCR compartilhado por PDF pesquisável, boletos, ocultação e conferência. Imagens pequenas são ampliadas em até 2× e limitadas a 2600px no maior lado; renderização de PDFs para OCR passa a até 2600px. Giro manual para reconhecimento (0/90/180/270) com caixas mapeadas de volta à imagem original. Modo reforçado (padrão) faz duas leituras: original e luminância com contraste por percentis, sem binarização agressiva. Se a primeira leitura é vazia ou de baixa confiança, a segunda tenta segmentação de texto esparso. Modo rápido mantém uma leitura.

PDF pesquisável escolhe uma leitura com critérios de confiança e cobertura, apresenta índices e texto para conferência/exportação TXT. Os índices do mecanismo não são taxas reais de acerto. A aparência original é preservada. Nenhuma substituição automática O/0/I/1 é feita. Boletos continuam passando por verificadores. Ocultação procura candidatos em ambas as leituras, sem descartar palavras de baixa confiança. A conferência sempre usa duas leituras, mantém achados de qualquer uma, deduplica ocorrências equivalentes entre passagens e sinaliza divergência/baixa confiança por página no resumo sem expor palavras.

Limitações: preparação e seleção são heurísticas; fotos desfocadas, sombras, escrita à mão e inclinação ainda podem exigir nova captura e revisão. Giro é manual, sem modelo de orientação adicional. Recursos e modelos continuam totalmente locais.

## Versão 1.8.0 — Organizar e comprimir

Organizador offline com miniaturas (até 100 páginas), arraste por botão dedicado no celular/computador, setas acessíveis, rotação por página, remoção com proteção contra documento vazio, desfazer até 30 alterações e restauração completa. Exporta as páginas na ordem escolhida sem rasterizar o texto. Formulários interativos, marcadores e assinaturas podem ser afetados pela criação de uma nova cópia.

Compressão preservando texto e estrutura das páginas: recomprime XObjects JPEG RGB/cinza sem metadados EXIF/ICC, e Flate RGB/cinza de 8 bits sem preditores, transparência ou máscaras. Perfis suave (até 2400px/.85), equilibrado (1800px/.72), forte (1200px/.5). Não amplia imagens. Imagens incompatíveis/complexas, ícones pequenos e imagens acima de 16MP são mantidos. Decodificação Flate limitada ao tamanho esperado mais um byte para rejeitar dados incompatíveis. Só substitui o stream se a imagem comprimida ficar menor; só oferece resultado se o PDF final ficar menor que a entrada. Mostra antes/depois e redução real, sem garantir um percentual fixo. Não é uma ferramenta de ocultação; conteúdo e metadados do PDF não são removidos.

## Versão 1.8.1

Preserva o estado do organizador e da ocultação quando o usuário abre a cópia gerada no leitor e volta à ferramenta. Ordem, giros, marcações e resultados só são descartados ao sair para outra seção ou mudar o arquivo/ferramenta. Teste de abrir a prévia e retornar ao organizador incluído.

## Versão 1.9.0 — Assinatura desenhada

Assinatura visual offline com dedo ou caneta, desfazer traço e apagar. Seletor de página, ajuste de tamanho e posição por controles ou toque na prévia. O desenho usa PNG transparente e é inserido na página existente, sem rasterizar seu texto. Coordenadas da prévia são convertidas para o espaço PDF, respeitando rotação e origem do recorte. Até 100 páginas no arquivo. Uma página recebe a assinatura por geração; o usuário pode repetir com a cópia para outras páginas.

O desenho permanece somente na memória da sessão, não é salvo como modelo e é descartado ao sair da ferramenta ou trocar o arquivo. Abrir a cópia no leitor e voltar preserva a edição. Mudanças no desenho, página ou posição retiram resultados anteriores para evitar compartilhar cópia desatualizada. Exportar, compartilhar ou guardar é uma ação explícita. Assinatura visual não usa certificado nem comprova identidade; alterações invalidam assinaturas digitais existentes.

Teste de navegador offline: ponteiros reais, desfazer/apagar, seleção de página, quatro rotações com CropBox deslocado, comparação de pixels da cópia com a prévia, texto selecionável preservado, retorno do leitor e descarte do desenho ao sair.

## Versão 1.10.0 — Scanner offline

Câmera por ACTION_IMAGE_CAPTURE com URI content privada e permissões temporárias de leitura/escrita somente para o arquivo de captura. Provider mantém exportações anteriores somente para leitura. Não solicita acesso direto à câmera nem à galeria: usa a câmera instalada e o seletor Android. Cancelar mantém seleção e ajustes. Falha/ausência de câmera oferece selecionar uma foto. Cache privado temporário; fotos não são adicionadas à galeria pelo Prisma, e capturas antigas são limpas na próxima abertura da câmera após 24 horas. O aplicativo de câmera é escolhido pelo Android; seu comportamento externo depende do aparelho.

Até 20 JPG/PNG, 25 MB por imagem e 60 MB na seleção. Imagens preparadas até 2600 px, uma por vez. Revisão por foto: giro em 90°, recorte retangular manual, colorido, cinza ou limiar preto/branco. Giro restaura recorte; modificar seleção reinicia ajustes. PDF com JPEG qualidade .9, A4 retrato/paisagem conforme proporção e margem de 12 pontos, sem distorção. Não há correção de perspectiva, detecção de bordas nem OCR automático nesta ferramenta. Use PDF pesquisável depois. Filtros e redução de resolução podem perder detalhes; conferir visualmente.

Testes de navegador offline verificam entrada de captura, cancelamento, seleção de duas imagens, gesto de recorte, rotação, filtros independentes, dimensões dos XObjects, cores e proporções das páginas A4, retorno do leitor e invalidação da cópia ao editar. Compilação Android verifica a ponte nativa; abertura física da câmera depende de teste no aparelho.

## Versão 1.11.0 — Correção de perspectiva por quatro cantos

No scanner, cada foto permite recorte retangular ou perspectiva com quatro cantos manuais (superior esquerdo, superior direito, inferior direito, inferior esquerdo). Arraste os círculos, selecione um canto e toque na imagem, ou informe coordenadas em porcentagem. Prévia da imagem corrigida antes da exportação. Cantos convexos em ordem, arestas mínimas e área mínima são validados; cruzamentos e configurações degeneradas/extremas são recusados. Girar restaura cantos/recorte. Editar retira a prévia e a cópia anterior.

Transformação projetiva (homografia) do retângulo de destino para a área escolhida, reamostragem bilinear e limite de 2600 px no maior lado, sem dependência externa ou internet. A proporção é estimada pela média dos lados opostos; não é uma calibração métrica nem restaura a proporção física com precisão garantida. Não detecta cantos automaticamente, não corrige curvatura de livro nem recupera foco perdido. Foto de papel plano e boa iluminação continua recomendada. Filtros e OCR existentes permanecem disponíveis.

Testes: referência analítica de trapézio independente para validar mapa, centro e cores retificadas; rejeição de geometrias inválidas e limites. Navegador: coordenadas e arraste reais, prévia e pixels do PDF final, recorte retangular anterior, rejeição sem perder a edição válida, giro e invalidação de resultados.

## Versão 1.12.0 — Sugestão de cantos offline

Botão Sugerir cantos no scanner. Análise local da foto em cores, na rotação escolhida, reduzida a até 480 px. Luminância, limiares de Otsu/alternativos, componentes conectados, envoltória convexa e simplificação quadrilateral. Candidatos precisam de área, preenchimento, geometria convexa, contraste ao longo das quatro bordas e margem dentro da foto. Formas curvas e duas regiões concorrentes semelhantes são recusadas. Busca papel claro sobre fundo contrastante: não é um detector geral e pode confundir outros objetos retangulares. Papel escuro, sombras, fundos claros, objetos sobrepostos ou bordas fora da foto podem exigir marcação manual.

A proposta é mostrada sobre a foto, com Usar estes cantos e Descartar. Enquanto aguarda revisão, os controles de edição/geração ficam bloqueados. Aceitar muda para perspectiva, aplica os cantos e invalida prévia/cópia anteriores; pode ajustar antes de gerar. Descartar ou falhar mantém os ajustes e a cópia anteriores. Sem exportação automática nem índice apresentado como taxa de acerto. Nenhuma imagem vai para servidor.

Testes puros: folhas com texto, ruído e rotação; precisão dos cantos sintéticos, foto uniforme, pouco contraste, folha cortada, círculo e ambiguidade entre duas folhas. Testes de navegador: proposta, bloqueio de edição, descartar/aceitar, manutenção/invalidação dos resultados, prévia e PDF final, falha sem perda de edição e nenhuma requisição externa.

## Versão 1.13.0 — Continuar com o PDF gerado

Cada resultado PDF inclui a seção Continuar com este PDF, com atalhos para OCR/ocultação e seletor de outras ferramentas que aceitam PDF. Scanner, imagens em PDF e leitor são excluídos do seletor (leitura já existe no resultado). A próxima ferramenta recebe exatamente a cópia gerada, com o mesmo nome e bytes, sem salvar em disco, biblioteca, upload ou processamento automático. A transferência troca a tela de edição atual; o PDF transferido fica disponível como entrada na próxima ferramenta. O usuário revisa opções e inicia o processamento. Entradas PDF também têm botão Ler, preservando o estado ao retornar.

Mantém o limite de 25 MB por entrada. Uma cópia maior é recusada antes de mudar a ferramenta e continua disponível para salvar/compartilhar. Verifica o cabeçalho antes da troca, evita cliques simultâneos e confere se o resultado/tela continuam atuais antes de transferir. TXT e PNG não oferecem ações incompatíveis de PDF. Não há histórico persistente de etapas.

Teste de navegador offline: imagem em PDF → OCR real → análise de ocultação, igualdade de bytes e nome da entrada, ausência de salvamento/biblioteca/processamento automático, leitura da entrada e retorno, seletor para giro, recusa de cópia acima de 25 MB sem perder resultado, saída TXT e layout de 320 px.

## Versão 1.14.0 — Interface essencial

Removidos slogans e parágrafos explicativos repetidos. Orientações necessárias ficam em frases curtas junto aos controles: revisão da ocultação/OCR, ausência de certificado na assinatura visual, limites de páginas/tamanho e perda da biblioteca ao desinstalar. Controles e ações são mantidos, com nomes específicos por ferramenta e espaçamento compacto. A revisão de todas as páginas e a conferência de ocultação continuam obrigatórias.

Tela inicial com Abrir PDF (selecionar → leitor direto, sem segundo comando) e atalho Scanner para a câmera existente. Cancelar o seletor de PDF não altera a ferramenta atual. Fechar a leitura iniciada pela tela inicial retorna às ferramentas. Aparência e interfaces permanecem acessíveis, e a transferência entre ferramentas continua em memória.

Verificação: mesmos testes de PDFs, OCR, ocultação, scanner, assinaturas e layout com fonte 100–200%; nova cobertura dos atalhos de leitura/câmera e cancelamento, sem salvamento automático.


## Motor DOCX da candidata 1.15.0

LibreOfficeKit 26.2.7.3 fixado por hash, pacote ARM64 por padrão (x86_64 para testes), sem upload de documentos. O build baixa a distribuição oficial F-Droid; o app inclui o motor e funciona offline. Classes JNI com cabeçalhos MPL e modificações de callback disponíveis em engine/probe/src; avisos completos, licenças de terceiros e fontes correspondentes acompanham assets/legal/libreoffice. Não inclui fontes proprietárias da Microsoft. Fontes ausentes reportadas pelo motor bloqueiam a exportação; isso não garante identidade visual universal com Microsoft Word. Gráficos OLE e comparação visual de referência continuam pendentes. Build/testes não autorizam assinatura substituta nem publicação antecipada de update.json.
