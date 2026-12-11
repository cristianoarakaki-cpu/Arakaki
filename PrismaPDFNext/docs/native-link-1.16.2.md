# Recuperação do motor após atualização — 1.16.2/code23

A pasta privada `lib` usada pelo motor pode conter um link simbólico para o diretório de bibliotecas da instalação anterior do APK. Quando o Android remove essa instalação, `File.exists()` segue o link quebrado e retorna falso, mas o link ainda ocupa o nome. A tentativa de `symlink` retorna EEXIST.

`NativeLibraryLink.ensure` usa `lstat`, reconhece links quebrados e compara o destino com o `nativeLibraryDir` da instalação atual. Um link temporário no mesmo diretório substitui o antigo via rename atômico. Um vínculo já correto é reutilizado. Arquivos e diretórios reais não relacionados não são apagados. O reparo não altera documentos, biblioteca ou preferências. A proteção de rede do conversor permanece obrigatória.

Testes executáveis: criação inicial, repetição, link quebrado, destino antigo ainda existente, preservação de arquivo real e preservação de diretório real. Os emuladores instalam/reinstalam o APK e preparam um link obsoleto. A publicação testa também atualização real do APK assinado da versão atualmente no canal para o novo APK, com preservação de um PDF na biblioteca, tema, preferências e arquivo marcador. Em seguida roda conversões reais de Word e Excel e confere o destino final do vínculo.

A etapa de publicação verifica hash e certificado do APK anterior antes de instalá-lo. O novo APK de release usa a mesma chave. A ativação do canal continua ocorrendo somente depois de testar, publicar e verificar o download público. Evidências efetivamente executadas: `native-link-1.16.2.json`.

O teste de upgrade do APK ARM64 ocorre no Android15 x86_64 com tradução ARM. Na API26, a imagem WebView69 testa somente a conversão nativa e preservação de preferências/arquivo; a interface completa é verificada na API35. Não se declara teste em aparelho físico nem da planilha particular mostrada na captura.
