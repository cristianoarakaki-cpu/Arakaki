# Prisma PDF

Edição independente autorizada pelo proprietário após perda da chave da edição antiga. Pacote `com.arakaki.prismapdf.next`, rótulo Android **Prisma PDF**, versão 1.16.2/code23. Pode coexistir com `com.arakaki.prismapdf`; as bibliotecas são separadas e não são migradas automaticamente. Não desinstale a edição antiga antes de guardar fora dela os documentos que deseja manter.

O motor Office (DOCX/XLSX) e todas as ferramentas vêm da implementação na branch `prisma-pdf-v1.15.0-docx`. `tools/prepare.py` monta uma cópia temporária da árvore PrismaPDF com application ID, provider, rótulo e canal independentes. Classes Java/JNI mantêm seu namespace técnico. Arquivos, preferências, distribuição e canal da versão antiga não são substituídos.

Compilação padrão ARM64. Android 8+ com WebView atualizado. A imagem de teste API26 tem WebView69 e testa somente a Activity nativa; os testes completos da interface ocorrem em API35. Documentos com fontes ausentes reportadas pelo motor são recusados. Não há garantia universal de fidelidade ao Word/Excel para OLE/fontes/layout arbitrários.

## Identidade e recuperação

Certificado permanente novo: `signing/certificate.sha256`. `signing/key.enc.json` contém somente um backup AES-GCM/scrypt criptografado; a senha e o material de recuperação ficam em registro privado do proprietário, cujo acesso exclusivo foi verificado. A chave/senha em texto claro não ficam no APK, repositório, logs ou artifacts públicos. Não gere outra chave quando o backup existir. O certificado antigo permanece preservado.

## Publicação

1. A Action **Prisma PDF Novo - compilar e testar** compila/verifica o candidato e executa DOCX/XLSX, fontes, biblioteca, cancelamento e reconversão.
2. `release-request.json` fixa uma execução aprovada e seu commit. O publicador exige sucesso dessa execução e valida hashes das partes do APK.
3. O runner gera um par RSA efêmero. Somente a chave pública sai dele. O coordenador cifra o material de assinatura com AES-GCM e RSA-OAEP para aquela execução; o Git recebe somente o envelope cifrado associado ao run ID e ao hash do APK. A chave privada efêmera permanece no runner e é removida ao finalizar.
4. A chave recuperada precisa corresponder ao certificado fixado. O APK é assinado, verificado e testado novamente em emulador usando o APK real de release e instrumentação com o mesmo certificado.
5. O APK é publicado em GitHub Releases com prefixo `prisma-next-v`. O download público é conferido por SHA-256 antes de criar/atualizar **somente** `main/PrismaPDFNext/update.json`.

A confirmação de instalação continua sendo feita pelo Android. A edição antiga não recebe este canal. Publicação pode ser coordenada pelo assistente com o backup privado; não se promete assinatura completamente autônoma sem acesso autorizado a esse backup.


## Arquivos grandes na 1.15.2

Removidos os limites fixos de 25/60 MB para PDF/DOCX na entrada, na biblioteca, na continuidade entre ferramentas e nos resultados. Importação nativa de PDF passa por cache privado e URL local temporária; salvamento/compartilhamento usam blocos em arquivo, sem Base64 do documento inteiro na ponte. Temporários são removidos ao concluir, falhar ou cancelar.

A capacidade efetiva depende de memória e espaço livres. Continuam as validações de formato, proteção contra expansão anormal de ZIP e limites de páginas/quantidade por operação. A atualização renova somente o cache de recursos do WebView, preservando IndexedDB e preferências; a preservação foi testada no APK.

Evidência executada: docs/large-files-1.15.2.json. DOCX acima de 25 MiB, PDF válido acima de 60 MiB e transferência binária nativa de 108 MiB passaram nos testes. A transferência binária não é um teste de renderização de PDF de 108 MiB. O APK ARM64 assinado foi testado sob tradução ARM no Android 15 x86_64; não se declara execução física em todos os aparelhos.


## Excel na 1.16.0

**Excel para PDF — Extrair páginas** aceita XLSX e usa o LibreOfficeKit embarcado, sem envio de planilhas a servidores. A conversão segue áreas de impressão e paginação das abas. Miniaturas, ampliação, seis modos de seleção, PDF único/individual, leitura, salvamento, compartilhamento e biblioteca usam o fluxo já existente do Word. Abas extensas podem gerar várias páginas. XLS antigo, macros e arquivos cifrados não são aceitos.

Auditoria e evidências: `docs/excel-1.16.0.md` e `docs/excel-1.16.0.json`. O fixture contém três abas, tabela, fórmula SUM, gráfico, imagem, cabeçalhos/rodapés e orientação mista. Não se declara comparação universal com o Microsoft Excel nem teste em aparelho físico.


## Vínculos de planilhas na 1.16.1

Planilhas XLSX com vínculos a outras pastas de trabalho podem usar os valores de fórmulas já salvos, sem abrir os arquivos vinculados. Uma cópia temporária remove os vínculos e conserva os valores para impressão; o original permanece intacto. O app avisa que os vínculos não foram atualizados. Fórmulas sem valores salvos exigem calcular/salvar no Excel antes de converter. Outros conteúdos externos continuam recusados.

Detalhes e testes executados: `docs/cached-workbooks-1.16.1.md` e `docs/cached-workbooks-1.16.1.json`.


## Motor após atualização na 1.16.2

Corrigido `symlink failed: EEXIST` quando o vínculo das bibliotecas nativas aponta para uma instalação antiga. O reparo usa identificação do próprio link e substituição atômica, preservando documentos, preferências e biblioteca. A publicação inclui atualização do APK assinado anterior para o novo APK e testes reais de Word/Excel após a troca. Detalhes e resultados: `docs/native-link-1.16.2.md` e `docs/native-link-1.16.2.json`.
