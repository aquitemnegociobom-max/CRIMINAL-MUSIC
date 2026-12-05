# Criminal Music

Player de música para Android, gratuito e sem anúncios, com identidade visual black & red.

## Estado do projeto

MVP inicial em desenvolvimento na branch `feature/android-mvp`.

### Implementado
- Interface Android com Jetpack Compose.
- Leitura da biblioteca musical local via MediaStore.
- Solicitação de permissão de áudio conforme a versão do Android.
- Reprodução e pausa de faixas locais com AndroidX Media3 / ExoPlayer.
- Identidade visual preta e vermelha, sem anúncios.

### Próximas etapas
- Testar e corrigir o build Android.
- Adicionar controles de faixa anterior/próxima e barra de progresso.
- Adicionar busca, favoritos e playlists.
- Preparar APK de instalação e validar em aparelho real.

## Gerar APK de teste

O workflow em `.github/workflows/build-apk.yml` prepara o ambiente Android e executa `gradle assembleDebug`. Quando o workflow for executado com sucesso, o APK ficará disponível como artefato `criminal-music-debug-apk` na execução do GitHub Actions.

Package: `com.criminalmusic.app`


Build workflow updated: Android SDK packages are installed explicitly before Gradle compilation.

APK workflow is also registered on the default branch so pushes can trigger CI.
