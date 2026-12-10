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
   de redstone, bancada de trabalho e prancheta do engenheiro e plantas.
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

### Fatia 2 — coqueria e alto-forno bruto ✅

- **Estruturas de pedra** (`steelworks/multiblock/StoneMultiblock`): a caixa de tijolos, a casa do mestre e a de
  gatilho, como no `TemplateMultiblock` do IE. O martelo do Craft Energy no meio de uma face lateral forma a
  estrutura com a frente para esse lado (`UseBlockCallback`). Cada casa vira o bloco formado
  (`StoneMultiblockBlock`) com `facing`, `part` e `active`; só o mestre tem block entity. Quebrar uma casa
  devolve as outras a tijolos (sem avisar os vizinhos, para não desmontar de novo a cada uma) e o mestre derruba
  o que tinha dentro; a casa quebrada dá o tijolo. Tubos e canos chegam ao mestre por qualquer casa.
- **Desenho:** o gerador corta a malha `cube_three.obj` do IE em 27 modelos, uma casa cada, só com as faces de
  fora e o pedaço certo da textura de 48×48. A frente troca de textura acesa e apagada. Em cima a malha do IE
  põe a textura de ponta-cabeça; os modelos repetem isso com rotação de 180.
- **Coqueria** (`CokeOvenBlockEntity`, porte do `CokeOvenLogic`): sem combustível, assa em lotes (até 16 carvões,
  8 toras ou 2 blocos de carvão de cada vez), com creosoto no tanque de 12 000 mB e o par de espaços que enche
  baldes e células (`MachineFluids.fillFromTank` do Core). Um desvio do original: o IE contava o espaço da saída
  pelo que já havia nela, o que deixava passar de 64; aqui conta o que falta para encher a pilha.
- **Alto-forno bruto** (`CrudeBlastFurnaceBlockEntity`, porte do `FurnaceHandler`): coque, bloco de coque ou
  carvão vegetal como combustível; ferro vira aço com escória.
- **Receitas** em `data/industrialnexus/steelworks/{coke_oven,blast_furnace,blast_furnace_fuel}/`, convertidas
  do IE pelo gerador e lidas por `SWRecipes` a cada recarga.
- **Telas** com as texturas do IE e os títulos em laranja do `IEContainerScreen`.
- **Livro:** aba **Steel** com nove capítulos (começo, metais, coqueria, cânhamo, chapas, alto-forno, madeira
  tratada, fios e aço) e as plantas da coqueria e do alto-forno em 3D; capítulo do Steelworks na aba de
  boas-vindas.
- Provas: `steelworks/test/StoneMultiblockGameTest` (martelo de verdade, lote, creosoto no balde, aço, desmonte),
  as plantas em `GuideStructureGameTest` e as fotos em `steelworks/test/client/SteelworksClientTest`.

### Fatia 3a — forno de liga ✅

- **Forno de liga** (`AlloyKilnBlockEntity`, porte do `AlloySmelterLogic`): cubo de 2×2×2 tijolos de forno de liga,
  malha `cube_two` do IE com textura própria em cima, embaixo e dos lados. Duas entradas em qualquer ordem, qualquer
  combustível de fornalha (`nexus.Fuel`). Ligas do IE que valem no Nexus: constantã, eletro e bronze (latão, invar,
  ouro rosé e manyullyn ficam de fora porque o Nexus não tem os metais; o vidro isolante espera a fatia 4).
- **Forno genérico** (`StoneFurnaceBlockEntity`, porte do `FurnaceHandler`): várias entradas com quantidade, uma saída
  por espaço, velocidade e desligar por cima (para os pré-aquecedores). O alto-forno bruto passou a herdar dele.
- **Estruturas:** o molde aceita casas de ar e de outro bloco (o funil do aprimorado). O martelo tenta primeiro a casa
  de gatilho do IE e depois qualquer outra da frente — no IE só vale o gatilho, o que obrigava a acertar um bloco
  certo numa parede de tijolos iguais.
- **Fidelidade corrigida:** no IE só a coqueria aceita tubos; o alto-forno bruto e o forno de liga trabalham só pela
  tela (a automação é do aprimorado). A fatia 2 tinha dado tubos aos dois.
- Livro: capítulo do forno de liga com a planta; mapa da aba Steel reorganizado.

### Fatia 3b — alto-forno aprimorado e pré-aquecedor ✅

- **Alto-forno aprimorado** (`ImprovedBlastFurnaceBlockEntity`, porte do `AdvBlastFurnaceLogic`): 27 tijolos
  refratários reforçados e um funil em cima, no meio; o resto da camada de cima é ar e não faz parte. Herda do bruto
  (mesmas receitas e combustíveis). Velocidade = 1 + um por pré-aquecedor aceso nas casas (-1, 0, 1) e (3, 0, 1);
  parado, apaga os dois. Fumaça `CAMPFIRE_COSY_SMOKE` no funil enquanto trabalha (ticker de cliente no mestre).
- **Tubos, como no IE:** entrada só por cima do funil (minério e combustível); aço sai pela casa (1, 0, 0) pela face
  de trás, escória pela (1, 0, 2) pela face da frente; a cada 8 batidas o forno empurra os dois para o inventário
  encostado nessas saídas.
- **Desenho:** a malha `blastfurnace_advanced.obj` tem rampas e não cabe num modelo de bloco; vai copiada para
  `models/steelworks/` e um renderizador do mestre a lê (`ObjMesh`, com o `flip_v` do IE). As casas só têm a
  partícula e as formas de colisão do `AdvBlastFurnaceShapes`. O saque da casa 31 é o funil (`match_block`).
- **Pré-aquecedor** (`PreheaterBlock`, porte do `BlastFurnacePreheaterBlockEntity`): três blocos de altura, a boca
  para onde o jogador olhava. Guarda 8.000 Flux (800.000 CW·tick) e gasta 32 Flux por batida (3.200 CW a 220 MV);
  energia só pela face de cima do bloco de cima. O corpo (faces retas) foi convertido do `.obj` do IE em três
  modelos de bloco pelo gerador; a hélice gira 20° por batida num renderizador. Som `preheater` do IE em laço,
  a meio volume, até 16 blocos.
- **Tela** com o painel dos aquecedores (luzes esquerda/direita), como a `BlastFurnaceScreen.Advanced`.
- **Pendente:** a receita do pré-aquecedor pede o aquecedor de fornalha e o cano de fluido, que ainda não existem
  no porte; o bloco está só no criativo até lá (o livro diz isso).
- Livro: capítulo do alto-forno aprimorado com a planta (o funil vanilla na lista de materiais).

### Fatia 4a — componentes, blocos de engenharia e vidro isolante ✅

- Componentes mecânicos de ferro e de aço; blocos de engenharia leve, pesada, de redstone (a receita
  `turn_and_copy` do IE vira uma receita com forma comum: o desenho é simétrico) e básica, de madeira tratada.
- Vidro isolante e a laje dele: o forno de liga faz dois com dois vidros e um pó de ferro. Na 26.4 a camada de
  desenho sai da textura, então o modelo usa `force_translucent` como o vidro vanilla; o bloco é um
  `TransparentBlock` (não desenha a face entre dois vidros).
- Livro: capítulo "Componentes" com as receitas.

### Fatia 4b — bancada de trabalho, prancheta e plantas ✅

- **Bancada de trabalho do engenheiro** (`CraftingTableBlock`, porte do `CraftingTableBlockEntity`): grade 3×3 que
  fica no bloco ao fechar a tela e 18 espaços de guardar, abertos aos canos por qualquer face. Malha convertida do
  `.obj` do IE em modelo de bloco pelo gerador. Desvio: com Shift, o resultado vai para o inventário do jogador (no
  IE os índices do `quickMoveStack` o mandavam para os espaços de guardar).
- **Prancheta do engenheiro** (`WorkbenchBlock`, porte do `ModWorkbenchBlockEntity` e do `DeskBlock`): dois
  blocos, de frente para onde o jogador olhava; a outra metade vai para o lado do bloco em que se clicou. O IE
  compara a coordenada absoluta do clique com 0,5 (erro dele); aqui vale a relativa. A mesa inteira é desenhada
  pelo mestre (`WorkbenchRenderer`, malha `workbench.obj.ie` com o papel da planta quando há uma), e as entradas
  deitadas no tampo nas posições do IE. O item usa só as faces retas da mesa.
- **Desenho da planta** (`BlueprintDrawing`, porte do `BlueprintRenderer`): contorno e hachuras de cada saída,
  tirados das bordas de cor da textura, em linhas brancas sobre o papel, só a menos de 11 blocos. As cores são
  lidas trocadas (vermelho↔azul) como o `getPixelRGBA` do IE, para as hachuras saírem iguais. A textura vem do
  arquivo (a 26.4 não dá os pixels do atlas) e só a de partícula do modelo.
- **Tela da prancheta:** planta à esquerda, seis entradas, uma saída por receita (9 por página, setas acima). As que
  ainda não dão ficam apagadas, e o balão diz o que pedem (rótulos mostram um item por vez). Pegar gasta as
  entradas, como `getMaxCrafted`/`consumeInputs` do IE. Desvio: os espaços de saída são fixos e se escondem, em
  vez de o IE refazer os espaços a cada troca.
- **Plantas:** item `engineers_blueprint` (o `blueprint` já era o do BuildWorks) com a categoria num componente.
  Só a categoria `components` por enquanto: componentes mecânicos, tubo de vácuo, placa de circuito e componentes
  eletrônicos. As receitas ficam em `data/industrialnexus/steelworks/blueprint/` e vão do servidor ao cliente num
  pacote ao entrar e a cada `/reload` (o cliente da 26.4 não recebe dados do servidor). O plástico do Following
  Machines entra no rótulo `c:plates/plastic`. As outras categorias (moldes, munição, componentes de armas) chegam
  com as fatias que trazem o que elas fazem.
- O gerador recusa id que outra parte do Nexus já usa com outro nome (a planta sobrescreveu o modelo e o nome da
  do BuildWorks antes da trava).
- Livro: capítulo "Prancheta e plantas", com as receitas de planta numa grade marcada "Prancheta".
