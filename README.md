# Brisa

App Android que usa o infravermelho do celular para controlar ventiladores de teto de soquete E27 com luz, daqueles sem marca que vêm com um controle branco de 14 teclas.

- Sliders de brilho e cor da luz, três velocidades de vento e modos de luz
- Atalho nas Configurações rápidas que abre um painel por cima de qualquer app
- Widget redimensionável, com escolha do que aparece
- Atualização pelo próprio app, a partir das [versões publicadas aqui](../../releases)

## Instalar

Baixe o `Brisa.apk` da [versão mais recente](../../releases/latest) no celular e abra. Precisa de Android 13 ou mais novo e de um celular com emissor infravermelho.

## Como o slider funciona

O ventilador só entende "sobe um" e "desce um", e nunca responde. São 13 toques de um extremo ao outro. O app guarda a posição e transmite os toques que faltam. Quando a posição é duvidosa (primeiro uso, botão M ou controle antigo), ele leva a luz até um limite e conta de lá.

Protocolo NEC, portadora de 38 kHz, endereço `0x01`:

| Tecla | Código | Tecla | Código |
|---|---|---|---|
| Power | `00` | Modo (M) | `06` |
| Luz | `01` | Vento médio | `07` |
| Brilho − | `02` | Vento liga/desliga | `09` |
| Vento fraco | `03` | Brilho + | `0A` |
| Luz mais quente | `04` | Vento forte | `0B` |
| Luz mais fria | `05` | | |

## Publicar uma versão

Todo push na `main` roda os testes, compila e publica uma versão nova. A primeira linha do commit vira o texto do aviso dentro do app. Para conferir antes, um push na branch `teste` percorre o app num emulador e guarda as capturas na branch `capturas`.

A chave em `app/assinatura.jks` é pública de propósito: ela só garante que o Android aceite uma versão por cima da outra. Quem atesta a origem é a release do GitHub, e o app confere o SHA-256 antes de instalar. Só instale APKs baixados daqui.

Fonte: [Figtree](https://github.com/erikdkennedy/figtree), licença OFL em `licencas/`.
