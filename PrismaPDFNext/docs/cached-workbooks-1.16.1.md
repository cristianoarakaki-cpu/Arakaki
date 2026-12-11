# Planilhas com vínculos externos — 1.16.1/code22

A 1.16.0 recusava qualquer relacionamento de conteúdo externo. Algumas planilhas Excel guardam referências a outras pastas de trabalho, inclusive caminhos Windows com barras invertidas, junto dos valores calculados já salvos. Esse caso não precisa de rede para impressão.

A 1.16.1 identifica os relacionamentos `externalLinkPath` de partes `xl/externalLinks`, valida o contêiner e cria uma cópia temporária exclusiva para impressão. Nessa cópia, remove referências/partes de pastas externas e a cadeia de cálculo; transforma as fórmulas das células em seus valores salvos. O original permanece intacto e a cópia passa novamente pela validação estrita antes de ser aberta pelo LibreOfficeKit. O bloqueio de sockets continua obrigatório antes de todo o processamento nativo.

O app informa que usou valores salvos e que não atualizou vínculos externos. Se uma fórmula não tiver valor salvo, recusa o PDF e orienta calcular/salvar a planilha no Excel. Conteúdos externos de outros tipos, como imagens vinculadas sem incorporação, continuam recusados. Não há tentativa de acessar caminhos locais ou remotos das relações removidas. Essa modalidade é uma impressão do estado salvo; não atualiza dados ou calcula fórmulas contra arquivos externos.

A evidência executada fica em `cached-workbooks-1.16.1.json`. O fixture sintético adiciona uma referência externa com caminho Windows, uma fórmula externa com valor salvo 77 e o valor salvo 30 da fórmula interna. Os testes verificam remoção dos vínculos, igualdade dos bytes do original, recusa e limpeza de cópia incompleta quando falta cache, aviso no aplicativo e o PDF real. Mantêm os testes de gráficos/imagens/áreas de impressão, seis modos de seleção, biblioteca, Word, arquivos grandes, cancelamento e preferências. O APK ARM64 de release passa novamente pelos testes sob tradução ARM no Android15 antes de publicar.

A planilha particular mostrada na captura não foi fornecida; o caso foi reproduzido com documento sintético. Não se declara teste desse arquivo particular nem comparação universal com o Microsoft Excel.
