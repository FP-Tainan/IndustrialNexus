# Steelworks — porte do Immersive Engineering

Quarta parte do Industrial Nexus, pedida pelo usuário em 2026-12-09. Na aba do livro: **Steel**.

- **Original:** Immersive Engineering 12.4.2-194 para Minecraft 1.21.1 (NeoForge), de BluSunrize e
  Damien A.W. Hazard. Jar em `Downloads/Base Extras/Engenharia Imersiva`, descompilado com o Vineflower.
- **Licença:** *Blu's License of Common Sense*. Ela deixa modificar, mas **proíbe redistribuir** sem
  permissão. O usuário decidiu: o porte é feito, o repositório vira privado, nada é distribuído, e depois
  ele tenta falar com os autores. Por isso o trabalho fica no branch local `steelworks`, que **não é
  enviado** ao GitHub enquanto o repositório não for privado.
- **Texturas do IE:** ficam em pastas `steelworks/` dentro de `textures/` (`block/steelworks`,
  `item/steelworks`, `gui/steelworks`), para dar para separar tudo de uma vez se for preciso.

## Regras do porte

- **Um prefixo só** (`industrialnexus:`), como nas outras partes. O que já existe no Nexus **funde**: o
  chumbo, a prata, o aço e o urânio do Industrial Core, as placas e os pós que já havia, o coque, a escória,
  o enxofre, o creosoto, o martelo e o cortador. O que é novo ganha id no estilo do Nexus
  (`ingot_aluminum`, `aluminum_ore`, `aluminum_block`…).
- **Nome igual, coisa diferente, ganha nome distinto.** O *Coke Oven* do IE vira **Coqueria**, porque o
  Industrial Core já tem um Forno de Coque. O *Crude Blast Furnace* vira **Alto-forno Bruto**, e o
  *Improved Blast Furnace* vira **Alto-forno Aprimorado** (o do Core continua Alto-forno).
- **Energia:** o Flux do IE entra no Craft Energy na mesma conta do Following Machines:
  1 IF/t = 100 CW e 1 IF = 0,1 CWh.
- **Português do Brasil em tudo**, como no jogo em pt-BR: lingote, pepita, laje, chapa…
- **Receitas:** saem das receitas do próprio IE, convertidas para o formato da 26.4 e com os ids trocados
  pelos do Nexus. Receita que produz uma coisa que o Nexus já fazia fica de fora quando repete a do Nexus.

## Fatias

Cada fatia é um commit (ou alguns) no branch `steelworks`, com a suíte passando.

1. **Fundação.** Minérios novos (bauxita, prata, níquel) com a geração do IE, minérios e blocos brutos,
   lingotes, pepitas, placas, pós, blocos de metal, chapas (de metal e tingidas, com lajes), varetas,
   fios, madeira tratada (tábuas, lajes, escadas, cerca), cânhamo (planta, semente, fibra, tecido),
   bloco de coque, pó de coque, tijolos (de coqueria, refratário, refratário reforçado, de forno). Aba
   do Steelworks no modo criativo. Martelo e cortador do Nexus passam a valer nas receitas do IE.
2. **Coqueria e Alto-forno Bruto.** Os primeiros multiblocos: montar com o martelo, desmontar ao quebrar,
   telas, creosoto, aço e escória. Capítulos na aba **Steel** do livro.
3. **Forno de Liga** (*Alloy Kiln*), com o constantã, o eletro e o bronze; Alto-forno Aprimorado e
   pré-aquecedor.
4. **Componentes e blocos de engenharia:** componentes mecânicos, blocos de engenharia leve, pesada e
   de redstone, bancada do engenheiro e plantas.
5. **Fios e conectores** de baixa, média e alta tensão no Craft Energy, com os rolos de fio, os
   relés e os transformadores.
6. **Energia cinética:** roda d'água, moinho de vento e dínamo; capacitores.
7. **Máquinas de metal:** prensa, triturador, serraria e o resto dos multiblocos, um por vez.
8. **Ferramentas e armas:** furadeira, ferramentas e armadura de aço e o resto.

A ordem pode mudar quando uma fatia depender da outra; o que foi feito fica marcado aqui.

## Feito

### Fatia 1 — fundação ✅

- 90 blocos e 41 itens novos, registrados em `steelworks/registry/SWBlocks` e `SWItems`; aba **Steelworks** no
  modo criativo.
- Os recursos saem do gerador `docs/ferramentas/steelworks.mjs` (rodar com a pasta do IE extraído e, de
  preferência, a pasta `assets`+`data` do Minecraft 26.4, para ele conferir os itens do jogo). Ele escreve:
  estados de bloco, modelos, definições de item, saques no formato novo da 26.4, as etiquetas `c:` e
  `minecraft:` do IE (só com o que existe no Nexus), a geração dos minérios e os nomes. O relatório do que
  ficou de fora vai para `build/steelworks-relatorio.txt`.
- **Receitas:** 239 receitas de bancada, fornalha e cortador vêm do IE, em `recipe/steelworks/`. 13 repetiam
  receitas do Nexus e ficaram de fora. Duas colidiam:
  - o bloco de urânio continua dando urânio 238, como no Core;
  - o fio de cobre do IE (placa + cortador) é a receita do cabo de cobre do Core, então o fio sai do cabo
    desencapado (cabo + cortador).
- **Minérios:** bauxita, prata e níquel nascem com os números do IE (`IEServerConfig.Ores.VeinType`): bauxita
  16 veios de 6 entre 32 e 112; prata 10 de 9 entre −48 e 32; níquel 7 de 5 entre −64 e 24, mais 11 de 6
  entre −120 e −8. O chumbo e o urânio continuam os do Core.
- **Cânhamo:** planta de cinco idades com metade de cima; a semente cai da grama em 10% das vezes (menos com
  tesoura). A regra entra pelo `LootTableEvents.MODIFY` do Fabric.
- Provas: `steelworks/test/FoundationGameTest` (saques, nomes e modelos, minérios, receitas, cânhamo).
