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
4. **Componentes e blocos de engenharia:** (a) componentes mecânicos e blocos de engenharia leve, pesada e
   de redstone; (b) bancada de trabalho, prancheta do engenheiro e plantas; (c) decoração de metal.
5. **Fios e conectores** de baixa, média e alta tensão no Craft Energy: (a) conectores, relés, rolos de fio
   e o desenho dos fios; (b) transformadores, disjuntores, choque do fio desencapado e o bloco que corta o fio
   posto no caminho.
6. **Energia cinética:** (a) capacitores; (b) roda d'água, moinho de vento e dínamo; (c) gerador termoelétrico e
   aquecedor externo.
7. **Máquinas de metal:** (a) britador; (b) tanque de chapa e silo; (c) esteiras; (d) prensa de metal; (e) serraria; (f) para-raios; (g) prancheta automática; (h) barris e cano de fluido; (i) espremedora e óleo vegetal; (j) fermentador de etanol; (k) refinaria; (l) gerador a diesel; (m) misturador; (n) bomba de pressão e saída de fluido; (o) envasadora; (p) forno a arco; (q) montadora; (r) veios minerais e sonda de testemunho; (s) escavadeira e roda de caçambas; (t) observador ressonante; (u) redoma de cultivo; (v) fios de redstone; (w) célula de estado e temporizador; (x) quadro de interruptores; (y) conector de interface, unidade lógica e bancada de circuitos; (z) interface de máquina; (aa) torre de rádio; (ab) caixotes; (ac) disfarce de caixote; (ad) passarelas; (ae) estante de caixotes; (af) isolador de passagem; (ag) carrinhos de carga; (ah) mesa giratória; (ai) roteador de itens; (aj) roteador de fluidos; (ak) loteador de itens; (al) calhas; (am) escotilha de itens; (an) válvula de cano; (ao) cortina de tiras; (ap) estação de carga; (aq) eletroímã; (ar) sirene de alerta; (as) lanterna elétrica; (at) holofote; (au) arame farpado; (av) bobina de Tesla; (aw) esteiras vertical e de divisão; (ax) esteira extratora; (ay) decoração de pedra; (az) madeira tratada; (ba) suportes de parede; (bb) postes; (bc) lajes de metal, almofada e vaso; (bd) placas; (be) barril de pólvora; (bf) estante de plantas; (bg) capacitor criativo; (bh) braços estruturais; (bi) transformador de poste; (bj) transformador de corrente; (bk) balão; (bl) esteiras tingidas;
   (bm) esteiras cobertas.
8. **Ferramentas e armas:** (a) ferramentas de aço; (b) armaduras de aço e de Faraday; (c) furadeira e pontas;
   (d) melhorias da furadeira; (e) serra circular e cortador de rocha; (f) revólver; (g) munição, carregador
   rápido e melhorias do revólver; (h) canhão elétrico; (i) lança-químicos e concreto projetado; (j) gancho de
   fio; (k) escudo; (l) mochila de energia; (m) miúdos (protetor de ouvido, planador, galão, kit de manutenção,
   lâmpada fluorescente, alvaiade, plantas de bala e de estandarte); (n) caixa de ferramentas; (o) torreta de
   bala; (p) torreta química; (q) aldeões do IE (engenheiro estrutural, mecânico, eletricista e espingardeiro: as
   trocas, as casas nas vilas e os presentes de herói; o alfaiate ficou de fora com os shaders); (r) lobos autômatos.
   Extras, pedidos depois do porte: (s) Fuzileiro; (t) Comando e Baluarte; (u) ataques às aldeias e livro.
   Para fechar a v1.0: (v) reciclagem no forno a arco; (w) poção líquida.

**Andamento:** conta-se por fatia (97 de 97 feitas depois da 8r; extras dos illagers: 3 de 3 depois da 8u; fechamento da v1.0: 2 de 2 depois da 8w). Com a 7bm e as 18 da fatia 8, o porte tem 97 fatias; cada uma vale
perto de 1%. Os aldeões e os lobos autômatos entraram depois de conferir no relatório do gerador o que
ainda falta do IE. Ficam de fora as receitas do IE para metais de outros mods (latão, invar, ósmio, cobalto…)
e o manual do IE, que o livro do Nexus substitui. Os shaders do IE (os sacos, o estandarte de shader, as pinturas
nas ferramentas e nas máquinas) e o Alfaiate que os vende também ficam de fora: decidido no fim do porte, em
2026-12-12. Os illagers do IE (o Fuzileiro, o Comando e o Baluarte, com os ovos, as peles e o saque), achados no fim
da 8q, entraram depois como três fatias extras (8s, 8t e 8u), pedidas no mesmo dia. A reciclagem do forno a arco
(8v) e a poção líquida (8w), que tinham ficado para depois, fecham a v1.0 do Nexus (feita em 2026-12-12).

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

### Fatia 5a — fios, rolos, conectores e relés ✅

- **Craft Energy:** a rede ganhou ligações à distância. Um `LinkProvider` registrado em `CraftEnergyApi` diz a
  que outros nós um nó se liga fora das seis faces, e o `NetworkBuilder` segue essas ligações como segue as faces.
  Condutor que não é bloco (`DetachedConductor`) esquenta por instância e, ao queimar, chama `burn()` em vez de
  quebrar um bloco. A mesma mudança foi feita no repositório próprio do Craft Energy (commit local, sem push).
- **Os fios na rede:** cada fio é um condutor anotado na posição da ponta A, ligado aos nós das duas pontas. O
  conector é um condutor sem resistência que o bloco de apoio vê só pela face presa; o relé não aparece por face
  nenhuma (só liga fios). BT, MT e AT ficam em 220, 2.400 e 13.800 MV (os degraus do Nexus). A taxa do IE vira
  corrente: 1 IF/t = 100 CW, então o fio de cobre leva 2.048 × 100 / 220 = 931 RA, o de eletro 341 RA e o de aço
  237 RA; o conector, um oitavo (o `connectorRate` do IE), e o relé, o que o fio desencapado leva. A resistência
  por bloco é a que dá a perda do IE (`lossRatio` no comprimento máximo) com o conector cheio; com mais corrente a
  perda cresce com o quadrado dela. Desvio: no IE o conector limita a taxa; aqui, como todo condutor do Craft
  Energy, ele esquenta e queima quando passa do limite. O fio sobrecarregado some sem devolver o rolo, com chamas
  ao longo dele, como no IE.
- **Conectores e relés** (`ConnectorBlock`, porte do `EnergyConnectorBlockEntity` e do
  `ConnectorStructuralBlockEntity`): a frente aponta para o bloco em que se clicou; forma e ponto do fio pelas
  contas do IE (`LENGTH`, `getConnectionOffset`, inclusive o relé de MT com 0,5 e a malha de 0,5625). O conector
  aceita um fio só; o relé e o estrutural, vários. Os de energia caem quando o apoio vira ar. Quebrar solta os fios
  e cada um cai como rolo. O cortador do Nexus usado num conector solta todos os fios e devolve os rolos ao
  jogador, gastando 1 de durabilidade. Modelos convertidos dos `.obj` do IE com as rotações dos estados de bloco
  dele; o relé de AT é translúcido. Desvio: o conector estrutural não gira com o martelo (o IE gira a malha de 22,5
  em 22,5°, o que um modelo de bloco não faz).
- **Rolos de fio** (`WireCoilItem`): o primeiro clique guarda a ponta no componente `wire_link`, o segundo estica
  o fio, com os avisos do IE na ordem dele (fio errado, outra dimensão, mesmo ponto, longe demais, ponto inválido,
  ligação que já existe, caminho barrado). O caminho é a catenária de folga 1,005 cortada nos inteiros
  (`CatenaryTracer` do IE) contra a colisão dos blocos. Gasta um rolo por fio; no criativo, nenhum. As receitas
  de descascar o fio isolado ficaram com nome de `wirecoil_*_strip`, para o livro mostrar primeiro a do rolo.
- **Salvamento e envio:** os fios de cada mundo ficam num `SavedData` (`steelworks_wires`). O servidor manda
  todos ao jogador ao entrar, ao trocar de mundo e ao renascer, e cada mudança a quem está no mundo. Desvio: o IE
  manda por chunk observado.
- **Desenho** (`WireRenderer`, porte do `ConnectionRenderer`): 16 pedaços pela catenária, duas fitas em cruz com
  frente e verso, cor do tipo sobre a textura `wire`, luz do bloco de cada ponta. Desvio: no IE é geometria do
  chunk; aqui é desenhado a cada quadro, com os pedaços guardados por fio, e a normal vai certa (o IE põe o y no z).
- Livro: capítulo "Fios e conectores" com os rolos, conectores e relés.

### Fatia 5b — transformadores de fios ✅

- **Bloco** (`TransformerBlock`, porte do `TransformerBlockEntity` e do `TransformerHVBlockEntity`): três de altura,
  virado para onde o jogador olhava, com o block entity só embaixo; quebrar qualquer casa leva as três. Os dois
  pontos de fio ficam no topo, um fio em cada, pelas contas do IE (`canAttach`, `getTargetedPoint`,
  `getConnectionOffset` com os isoladores de 0,5/0,5625 no de MT e 0,5625/0,75 no de AT). `mirrored` segue o
  `updateMirrorState`; o modelo espelhado é a malha do IE com x virado (o `mirror` dele), e a forma do topo é a do
  IE. O cortador usado no transformador solta os dois fios. Blocos de bobina de cobre, de eletro e de alta tensão
  (vão na receita). No jogo o nome leva "de Fios", para não se confundir com os transformadores do Industrial Core.
- **Na rede:** cada lado é de uma rede, como nos transformadores do Craft Energy. O transformador guarda a
  potência de um tique e a passa de um lado para o outro, limitada ao menor `transferRate` dos dois fios (× 100
  CW), sem perda, como a ligação interna do IE. Os nós ficam pela face de cima das casas 0 e 1, que dão para o
  próprio transformador: assim a rede acha os dois lados sem que se liguem a nada pelas faces (inclusive quando
  um fio vai direto de um transformador a outro). Desvio: no IE a energia passa nos dois sentidos ao mesmo tempo;
  aqui ela corre num sentido só, escolhido a cada segundo pelo lado que oferece (gerador vale mais que bateria
  com carga ou outro transformador; empate mantém o sentido). Sem fio dos dois lados, nada passa.
- Desvio: o transformador de poste (`post_transformer`) fica para quando houver os postes de madeira e de metal.
- Livro: capítulo "Transformadores de fios" com as receitas dos transformadores e das bobinas.

### Fatia 5b — choque e bloco no caminho ✅

- **Índice dos fios** (`WireCollisions`, o `WireCollisionData` do lado do servidor): os pedaços de cada fio dentro
  de cada casa, pelo mesmo traçador da colocação, e o caminho inteiro de cada fio no mundo com a caixa que o contém.
  Montado ao carregar o mundo e mantido a cada fio posto ou tirado.
- **Bloco no caminho** (`blocksBreakWires`): o mesmo gancho do IE, um mixin no começo do
  `ServerLevel.sendBlockUpdated`. Bloco com colisão posto com aviso aos vizinhos, numa casa por onde passa um fio
  que não tem ponta nela, e que barra o pedaço (o mesmo teste da colocação), corta o fio; o rolo cai no primeiro
  vizinho que é ar, se a regra de soltar itens de blocos estiver ligada.
- **Choque** (`enableWireDamage`): no IE o gancho é o `entityInside` de cada casa que a entidade ocupa; aqui é um
  passo por fio a cada tique, que procura os vivos na caixa do fio e testa a caixa de cada um, crescida pelo raio do
  fio (0,05 / 0,1 / 0,3), contra os pedaços. O dano é o do IE, `fator · energia / transferRate · 8` (cobre 2,
  eletro 5, aço 15), com a energia que os geradores da rede do fio oferecem naquele tique (× 100 CW por IF), até
  o que o fio leva; o choque tira essa energia dos geradores e empurra a vítima como o `knockbackNoSource`. Quem
  é invulnerável (criativo, espectador) não leva. Tipo de dano `industrialnexus:wire_shock` com as mensagens do IE.
  Desvio: sem a perda do caminho até cada gerador (o IE desconta), e sem os equipamentos que protegem do choque,
  que ainda não existem no porte.

### Fatia 5b — disjuntores ✅

- **Blocos** (`BreakerBlock`, porte do `BreakerSwitchBlockEntity` e do `RedstoneBreakerBlockEntity`): presos na face
  clicada, com o giro do `onDirectionalPlacement` (no chão ou no teto, o quarto da face em que se clicou). Dois
  pontos de fio, esquerda e direita, um fio em cada, todos da mesma categoria; o de alavanca não aceita alta
  tensão, o de redstone aceita. As caixas, os contatos (`getConnectionOffset`) e o ponto clicado
  (`getTargetedPoint`) saem das mesmas matrizes do IE (`BreakerGeometry`).
- **Na rede:** ligado, o nó de um ponto toca o do outro por dentro (`getInternalConnections`, aqui
  `WireConnectable.internalLinks`); desligado, os dois fios ficam em redes separadas. Os nós seguem a categoria
  dos fios presos, um par por categoria, para a rede não ver nós novos a cada leitura.
- **De alavanca:** a mão (ou qualquer item que não seja martelo, cortador ou rolo) liga e desliga, com o estalo do
  IE (`dire_switch`); ligado dá sinal 15 para todos os lados e sinal forte para o bloco em que está preso.
  **De redstone:** olha o sinal a cada tique, como o `tickServer` do IE; com sinal corta, sem sinal deixa passar,
  e não emite nada.
- **Martelo:** um quarto de volta para trás (`hammerUseSide`), e cada fio do disjuntor é refeito com os contatos
  novos (`WireNetwork.reattach`, no lugar do `updateCatenaryData`).
- **Modelos:** a malha do IE (`breaker_switch_off/on`, `redstone_breaker`) num modelo por giro, com o giro aplicado
  à malha antes do estado, como o `BreakerSwitchCallbacks`. As faces inclinadas (a alavanca desligada a 45°, os
  isoladores do de redstone a 15°) vão como elementos girados, que a 26.4 aceita com ângulo livre; as faces
  retas de arestas tortas (os lados da alavanca) também.
- Desvios: o giro, que no IE fica no block entity, aqui é estado do bloco (`rotation`), para o modelo e a forma
  saírem dele. A inversão com a chave de fenda (`inverted`) fica para a fatia 8, quando houver a chave; sem ela o
  de redstone corta com sinal e o de alavanca dá sinal quando ligado, que é o padrão do IE. Sem a leitura do
  voltímetro.
- Livro: capítulo "Disjuntores".
- Para depois: o aquecedor de forno (`furnace_heater`, que destrava a receita do pré-aquecedor) e o transformador
  de corrente (`current_transformer`, que pede o voltímetro) ficam com as máquinas de metal.

### Fatia 6a — capacitores ✅

- **Blocos** (`CapacitorBlock`, porte do `CapacitorBlockEntity`): BT, MT e AT com os números do IE (100.000,
  1.000.000 e 4.000.000 Flux; 256, 1.024 e 4.096 Flux/t de entrada e de saída), passados ao Craft Energy pelas
  contas do Nexus (1 Flux/t = 100 CW, 1 Flux = 100 CW·tique), na tensão do fio da mesma categoria (220, 2.400 e
  13.800 MV).
- **Faces:** cada uma é entrada, saída ou nada (`IOSideConfig`); de fábrica, só a de cima é entrada. O martelo troca
  a face clicada e, agachado, a oposta (pelo evento de uso, porque agachado o jogo vai direto ao item, como no
  `HammerItem`). As faces de entrada mostram à rede um só nó que recebe; as de saída, um só que entrega, como a
  BatBox do Industrial Core. Sem explosão por sobretensão (o IE não tem tensão): acima da dele, só não carrega.
- **Modelo:** a textura de cada face sai da configuração dela (o `conf_sides` do IE), num estado multipart com uma
  propriedade por face. Comparador a cada 32 tiques. Quebrado, o item leva a energia toda e as faces.
- Desvios: a configuração das faces é estado do bloco, e não do block entity. O capacitor criativo fica de fora: no
  Craft Energy a fonte impõe a tensão à rede, e uma fonte sem tensão própria não cabe. As receitas esperam o ácido
  de redstone (misturador) e o grafite do AT, que vêm com as máquinas de metal; até lá, só no criativo. (A fatia 7m
  trouxe o ácido: o BT e o MT já têm receita; a 7o trouxe o grafite, e o AT também.)
- Livro: capítulo "Capacitores", sem receita por enquanto.

### Fatia 6b — dínamo, roda d'água e moinho de vento ✅

- **Dínamo** (`DynamoBlock`, porte do `DynamoBlockEntity`): a frente, virada para quem o pôs, recebe a rotação
  (`IRotationAcceptor`); a energia sai pelas outras cinco faces, em baixa tensão (220 MV). A conta é a do IE:
  `dynamo_output` (3,0) ÷ 3 × rotação, arredondado para baixo, em Flux/t, passado a CW pela conta do Nexus. O que
  a rede não puxa naquele tique se perde, como no IE.
- **Roda d'água** (`WatermillBlock`, porte do `WatermillBlockEntity`): disco de 5×5 sem os cantos, posto pela face
  clicada (`HORIZONTAL_PREFER_SIDE` espelhado), só se as 21 casas estiverem livres; quebrada uma casa, sai inteira e
  dá um item só. As contas são as do IE, linha a linha: torque de queda (as 16 casas do aro) ou de peito (as 11 de
  baixo, com o empurrão acima de 3,25), resistência da água parada, travada por bloco cheio encostado no aro, até
  três rodas no mesmo eixo, recálculo quando a água em volta muda e a cada 1.024 tiques. O gancho
  `WaterwheelBoundsMixin` virou `FlowingFluidMixin`: a água em cima da roda não escorre ao longo do eixo.
- **Moinho de vento** (`WindmillBlock`, porte do `WindmillBlockEntity`): a cada 128 tiques conta o ar livre num
  tronco de 9×9×7 à frente, com o disco das pás livre; chuva, trovoada, oceano (o único `WindmillBiome` do IE, ×1,15)
  e velas (até oito, postas com a mão) mudam o giro. Quebrado, o item leva as velas (`WindmillLootFunction`).
- **Desenho:** a roda e o moinho são desenhados girando pelos renderizadores, com as malhas do IE como estão
  (`watermill.obj`, `windmill.obj.ie`, com as velas como grupos `sail_N`). O rangido (`mill_creaking`) toca em laço
  enquanto giram. O item de cada um é a malha inteira encolhida num modelo de bloco: o gerador gira de volta as faces
  tortas (giro de Euler, que a 26.4 aceita) e cobre os trapézios do aro com um retângulo.
- Desvios: na roda, a posição de cada casa vai no estado (`w`, `h`) e só o centro tem entidade (o IE põe uma em cada
  casa). O moinho conta os blocos das chunks não carregadas como ar, como o IE.
- Livro: capítulo "Dínamo, roda e moinho", com as seis receitas. Provas: `MillGameTest` (5), numa arena de 16×14×16
  (`industrialnexus-test:cinetica`) para caber o disco e o vento.

### Fatia 6c — gerador termoelétrico e aquecedor externo ✅

- **Gerador termoelétrico** (`ThermoelectricBlock`, porte do `ThermoelectricGenBlockEntity`): nos eixos com blocos
  dos dois lados, √|t₀ − t₁| ÷ 2 × `thermoelectric_output` (1,0) Flux/t, somando os três; recalcula quando um vizinho
  muda e a cada 1.024 tiques. Sai por todas as faces, em baixa tensão. As temperaturas: fluidos pela da Fabric
  (`FluidVariantAttributes`: água 300 K, lava 1.300 K) e os blocos da tabela do IE (`thermoelectric/*.json`: gelo
  azul 200, gelo compactado 240, gelo 260, `#minecraft:snow` 273, magma 1.300, `#c:storage_blocks/uranium` 2.000),
  escritos direto no código em vez de virar tipo de receita.
- **Aquecedor externo** (`FurnaceHeaterBlock`, porte do `FurnaceHeaterBlockEntity` com o `VanillaFurnaceHeater`):
  32.000 Flux guardados, entrada só pela tomada, até 256 Flux/t. Com mais de 3.200 guardados, aquece cada fornalha
  comum encostada: 8 Flux por tique de fogo, até quatro por tique até chegar a 200, e com o fogo cheio adianta o
  cozimento em um tique por 24 Flux. Só aquece fornalha com o que cozinhar e lugar na saída, ou com sinal de
  redstone. A frente segue o `PISTON_LIKE` do IE (agachado, ao contrário) e o martelo a passa para a face clicada.
  A capacidade do IE (`IExternalHeatable`) virou a interface `FurnaceHeaterBlockEntity.Heatable`, que as máquinas
  da fatia 7 podem implementar; a fornalha vanilla é lida pelo acessor `AbstractFurnaceBlockEntityAccessor`
  (`FurnaceTEAccess` no IE).
- Desenho: o termoelétrico é um `cube_bottom_top`; o aquecedor põe o `ie_six_sides_overlay_all_but_one` do IE direto
  no modelo (base e sobreposição no mesmo cubo, tomada na frente), aceso e apagado.
- Pendente: a receita do pré-aquecedor do alto-forno pede o aquecedor e o cano de fluido do IE, que ainda não existe.
- Livro: capítulo "Calor: termoelétrico e aquecedor", com as duas receitas. Provas: `HeatGameTest` (4).

### Fatia 4c — decoração de metal ✅

- 58 blocos e um item do `IEBlocks.MetalDecoration`: blocos gerador, radiador e de engenharia ressonante; cercas e
  portões de aço e de alumínio; as três escadas de metal; andaimes de aço e de alumínio (comum, gradeado e tratado,
  cada um com laje e escada); janelas de moldura de aço, de alumínio e de vidro blindado; porta e alçapão de aço; as
  23 placas de aviso; lanterna e luminária de gaiola; e a chave de fenda do engenheiro.
- **Modelos:** o que no IE já é JSON comum vem copiado pelo gerador (`ieCopyModels`): estado de bloco, modelos com os
  pais do IE e texturas, para `models/block/steelworks/` e `models/item/steelworks/` (o "generator" do Core tem o
  mesmo nome). A lanterna e a luminária saem das malhas: a lanterna com a haste da face onde foi posta
  (`LanternCallbacks`), a luminária com as faces `emissive` sem sombra e, acesa, com `light_emission`.
- **Comportamento**, linha a linha do IE: o andaime colide um pixel para dentro e quem encosta sobe
  (`IELadderBlock.applyLadderLogic`), deixa passar a luz e esconde as faces encostadas noutro andaime; a laje de
  andaime sobe pela metade dela. A escada coberta fica de pé sozinha, vira de costas para quem a põe, e o martelo
  agachado abre a frente (sem agachar, gira). A porta e o alçapão de aço abrem com a mão e a redstone os tranca
  (`setLockedByRedstone`). A placa de aviso vai na face para onde se olha e brilha (luz 9) com tinta brilhante. A
  chave de fenda troca a luz das lâmpadas; na luminária, agachado, inverte o sinal.
- Desvios: o IE mostra o nível de luz na mira com a chave de fenda; aqui aparece na barra de ação ao trocar. O martelo
  e a chave de fenda vão pelo `UseBlockCallback` (`DecoTools`), como o martelo do capacitor. Os ids de alumínio
  seguem o Nexus (`aluminum_*`, não `alu_*`), e os blocos gerador e radiador ganharam `_block` no id.
- Receitas: as do IE, convertidas; a das placas vem da prancheta, com a nova categoria de planta `warning_sign`. O
  ingrediente `neoforge:intersection` (vidro ∩ vermelho) vira o vidro tingido. Pendentes: a janela blindada pede
  varetas de netherita e plástico do IE.
- Ficam para depois: passarelas (`steel_catwalk`), postes, suportes de parede e rampas (`StructuralArmBlock`), placas
  de escrever de aço e de alumínio, e a lanterna elétrica.
- Livro: capítulo "Decoração de metal". Provas: `DecoGameTest` (6).

### Fatia 7a — britador ✅

- **Nome:** o *Crusher* do IE vira **Britador**, porque o Industrial Core já tem um Triturador (o macerador do IC2).
- **Estrutura de metal** (`SWMultiblocks.CRUSHER`): a mesma `StoneMultiblock` das de pedra, com o molde
  `crusher.nbt` do IE lido casa por casa — andaimes de aço, engenharia leve, cercas de aço, a caixa de redstone e
  nove funis; o martelo vai na cerca do meio da frente (ou em qualquer casa da frente). 42 casas e 3 de ar. Ao
  desmontar, cada casa volta ao bloco dela (saque com `match_block` por casa) e as cercas voltam ligadas.
- **Desenho:** a malha `crusher.obj` desenhada pelo mestre, agora material por material (`ObjMesh.loadMaterials`,
  três texturas), e os dois tambores girando 18° por tick em sentidos opostos (`CrusherRenderer`). As formas
  (`CrusherShapes`) são as do IE e agora giram com a estrutura (`StoneMultiblock.rotate`) — antes as casas só
  tinham a forma certa com a frente para o sul, o que também valia para o alto-forno aprimorado.
- **Lógica** (`CrusherBlockEntity`, porte do `CrusherLogic` com o `MultiblockProcessor`): fila de até 2.048 lotes,
  um anda por tick; cada receita leva 50 ticks e gasta a energia dela por igual; com a média de energia que entra
  acima da que sai, até 4 ticks extras por tick. O resultado sai na casa (2, 0, 3) — o inventário encostado ali, ou
  solto no chão. Itens entram pelo funil (o que cai na caixa de dentro) e por canos só nas casas do funil, direto
  para a fila, empilhando lotes iguais. Bichos nos tambores levam 80 Flux por golpe (4 de dano, dano
  `industrialnexus:crusher`). Partículas do item e o som `crusher` do IE em laço.
- **Energia:** 32.000 Flux guardados, entrada só por cima da casa (4, 1, 1), a 220 MV (conector de baixa tensão).
- **Redstone:** sinal na caixa de redstone desliga; a chave de fenda nela inverte (`RedstoneControl`).
- **Receitas:** 71 das 106 do IE, convertidas pelo gerador para `steelworks/crusher/`; as secundárias com condição
  (níquel do ferro etc.) só entram quando o item existe. Pós de estanho, carvão e bronze do Core ganharam as etiquetas
  `c:dusts/*`. Ficam de fora os metais que o Nexus não tem, o estanho bruto e a escória.
- Desvios: sem espelhamento da estrutura (o IE aceita o molde espelhado); sem comparador na caixa de redstone; o
  que o bicho morto derruba cai dentro do britador em vez de ir direto para a saída (`crusherMap`); lotes da mesma
  receita com itens diferentes não se somam (no IE os itens novos sumiam).
- Livro: capítulo "Britador" com a planta em 3D. Provas: `CrusherGameTest` (6), que monta a planta do livro.

### Fatia 7b — tanque de chapa e silo ✅

- **Estruturas** (`SWMultiblocks.SHEETMETAL_TANK` e `SILO`): chapa de ferro de 3×5×3 e 3×7×3, oca, sobre quatro pernas
  de cerca de madeira tratada nos cantos de baixo, com um bloco de chapa no meio delas; o martelo vai no meio da frente,
  logo acima das pernas. 38 e 54 casas. Ao desmontar, as pernas voltam cerca e o resto chapa de ferro.
- **Tanque** (`SheetmetalTankBlockEntity`, porte do `SheetmetalTankLogic`): 512.000 mB de um fluido só. Entra e sai pelo
  bloco do meio de baixo, só entra pelo do meio de cima; balde em qualquer casa enche ou esvazia. Com sinal de redstone
  no bloco de baixo, empurra até 1.000 mB por tick para cada vizinho dele (quatro lados e embaixo).
- **Silo** (`SiloBlockEntity`, porte do `SiloLogic`): 41.472 itens de um tipo só, com componentes. Canos põem e tiram
  pelo meio de baixo e pelo meio de cima; com sinal, um item a cada 8 ticks para cada vizinho do bloco de baixo. Ao
  quebrar, derruba tudo.
- **Redstone:** os dois só soltam com sinal (`RSState.disabledByDefault`); a chave de fenda no bloco de baixo inverte.
  A chave passou a valer para qualquer mestre `RedstoneControlled` (o britador também).
- **Comparador** (`LayeredComparator`, porte do `LayeredComparatorOutput.makeForSiloLike`): o bloco do meio de baixo dá o
  total; os de fora de cada camada dão quanto daquela altura está cheio. Agora toda estrutura responde ao comparador
  (`StoneMultiblockBlockEntity.comparator`; as outras dão 0).
- **Desenho:** as malhas `tank.obj` e `silo.obj` pelo mestre; no tanque, o mostrador das quatro faces (quadro escuro e o
  fluido subindo); no silo, o ícone do item e a quantidade nas quatro faces (`SheetmetalTankRenderer`, `SiloRenderer`).
  Formas do IE (`SiloTankShapes`): pernas finas e borda de cima em degrau.
- Desvios: só chapa de ferro (o IE aceita chapa de qualquer metal ou cor e lembra qual era para devolver); sem o texto do
  fluido ao mirar com um balde na mão.
- Livro: capítulo "Tanque de Chapa e Silo" com as duas plantas. Provas: `TankSiloGameTest` (6).

### Fatia 7c — esteiras ✅

- **Três esteiras** (`ConveyorBlock`, porte de `IConveyorBelt`, `ConveyorBase`, `RedstoneConveyor` e `DropConveyor`):
  a básica, a controlada por redstone (para com sinal; painel com lâmpada de um lado, o martelo agachado o troca de
  lado) e a soltadora (sem sinal, larga pelo meio no inventário de baixo ou pelo vão). Receitas do IE: 8 da básica com
  couro, ferro e redstone; as outras de uma básica com tocha de redstone ou placa de ferro (ou de aço).
- **Movimento:** o mesmo do IE — 0,115 bloco por tick para a frente, puxando para o meio, nada para quem está agachado
  ou voando; rampa de subida e de descida com o mesmo empurrão vertical; no fim, o item entra no inventário da frente
  (um acima ou abaixo na rampa); os itens em cima não somem (`ItemEntityAccessor` segura a idade, como o
  `ItemAgeAccessor` do IE). A rampa sobe o item que entra por trás; largado no meio dela, ele empaca debaixo da esteira
  de cima — também no IE.
- **Estado em vez de entidade de bloco:** frente, rampa, paredes, sinal e lado do painel ficam no estado. As paredes se
  abrem do lado em que outra esteira despeja (`connectsToConveyor`); posta diante de uma esteira um bloco acima, a nova
  já nasce rampa. Canos e funis põem itens pelo `ItemStorage.SIDED`: viram item no meio da esteira.
- **Modelo:** o `ModelConveyor` do IE faz a malha em código; aqui ela vira elementos JSON no gerador (base de 2 px com a
  correia, cantos e paredes de 1 px; a rampa é a mesma base girada 45°); o painel da de redstone sai da malha
  `conveyor_redstone.obj.ie`.
- Desvios: "entupida" conta os itens em cima agora (o IE conta colisões em 10 ticks); a vertical e a divisora vieram
  na fatia 7aw, a extratora na 7ax; sem coberturas de andaime e sem tingir (as receitas cobertas ficam de fora).
- Livro: capítulo "Esteiras" com a planta de uma linha de esteiras com rampa. Provas: `ConveyorGameTest` (7).

### Fatia 7d — prensa de metal ✅

- **Estrutura** (`MetalPressMultiblock`, molde `metal_press.nbt`): 3×3×1 — andaimes de aço e a engenharia de redstone
  embaixo, o pistão virado para baixo entre duas esteiras básicas, a engenharia pesada em cima. O martelo vai no
  pistão. As esteiras têm de correr para a direita de quem olha a frente: é a regra de estado nova do
  `StoneMultiblock` (`rule`), que também devolve o pistão para baixo e as esteiras na mesma direção ao desmontar.
- **Trabalho** (`MetalPressLogic`): fila de até três itens, cada um 60 ticks (20 andando, 3,75 descendo o pistão,
  prensado, 20 saindo), e outro só entra quando o último já passou do golpe. A energia da receita é gasta por igual
  a cada tick; 16.000 Flux guardados, entrando só por cima da engenharia pesada, na tensão baixa. O item entra pela
  esteira da esquerda (a entidade que toca a casa) ou por cano nessa casa; a saída vai ao inventário (ou esteira)
  encostado à direita, ou cai seguindo para a direita. Sinal de redstone na engenharia de baixo desliga; a chave de
  fenda inverte.
- **Moldes:** placa, engrenagem, vareta, fio, compactar 2×2, compactar 3×3 e descompactar, da prancheta com a planta
  de moldes (3 placas de aço e o cortador). Clique com molde prende (o velho volta à mão); agachado com a mão vazia,
  tira. As 23 receitas do IE saem do gerador para `steelworks/metal_press`; as de compactar não têm arquivo — seguem
  a bancada na hora (`MetalPressPackingRecipes`), a 3.200 Flux.
- **Desenho** (`MetalPressRenderer`): a malha `metal_press.obj` com a correia animada (quadro do tempo do mundo
  na tira de 16), o pistão `metal_press_piston.obj` descendo 11 pixels, o molde deitado embaixo dele e os itens da
  fila andando deitados. Sons do pistão e do golpe tocados pelo cliente nos mesmos ticks do IE.
- Desvios: sem o molde de cápsula de munição (vem com as balas) e sem as receitas de bala.
- Livro: capítulo "Prensa de Metal" com as plantas dos moldes e a planta da estrutura. Provas: `MetalPressGameTest`
  (7).

### Fatia 7e — serraria ✅

- **Estrutura** (`SawmillMultiblock`, molde `sawmill.nbt`): 5×2×3 — o molde do IE tem uma terceira camada só de
  ar, que aqui não entra. Andaimes de aço nos cantos e embaixo do meio, engenharia leve atrás, chapa de ferro na
  frente; em cima, a fila de esteiras (que, como na prensa, tem de correr para a direita) com a engenharia pesada na
  segunda casa, e a engenharia de redstone com uma chapa na frente à esquerda. O martelo vai na chapa do meio da frente.
- **Trabalho** (`SawmillLogic`, `SawmillProcess`): fila de até seis toras de 80 ticks; uma por vez, e a seguinte
  entra quando a última andou 10% (mesmo item, até três seguidas) ou metade. Aos 31% descasca (sobras do descascador),
  aos 86% serra (sobras da lâmina, só com lâmina). A tábua sai à direita; as sobras, pela frente da quarta casa de
  baixo. Sem lâmina sai o descascado; sem receita, o item passa inteiro a 40 Flux por tick. 32.000 Flux guardados,
  entrando só por cima da engenharia leve do meio de trás.
- **Lâmina de serra** (`SawbladeItem`): 10.000 de vida, 5 por tora (`sawmill_bladeDamage`); receita de bancada do IE.
  Clique com ela prende; com a serraria ligada nada se troca, e agachado com a mão vazia a lâmina corta a mão;
  desligada pela redstone, sai. O comparador na engenharia de redstone mostra a vida que resta. Quem encosta na lâmina
  apanha 7 de dano por 80 Flux (tipo de dano `sawmill`).
- **Receitas:** as 72 do IE saem do gerador para `steelworks/sawmill`; a entrada pode ser lista (tronco e madeira
  descascados), lida como alternativa.
- **Desenho** (`SawmillRenderer`): a malha `sawmill.obj` com os quatro materiais (a correia animada), a lâmina
  `sawmill_animated.obj` girando 36° por tick e as toras em pé andando, já descascadas ou serradas. Cliente: serragem
  saindo da lâmina e os sons em laço do IE (`SawmillSound`).
- Desvios: a serra circular (ferramenta) veio na fatia 8e; o piso de serragem fica para depois; as toras na fila se perdem ao
  desmontar, como no IE.
- Livro: capítulo "Serraria" com a receita da lâmina e a planta. Provas: `SawmillGameTest` (6).

### Fatia 7f — para-raios ✅

- **Estrutura** (`LightningRodMultiblock`, molde `lightning_rod.nbt`): 3×3×3 — andaimes de aço nos cantos de baixo e
  capacitores de alta tensão entre eles; cercas de madeira tratada nos cantos do meio e engenharia leve entre elas;
  bobinas de cobre em cima; a coluna do meio é de bobinas de alta tensão. O martelo vai na engenharia leve da frente.
- **Torre** (`LightningRodLogic.getFenceNet`): da segunda casa acima do mestre para cima, cercas de aço seguidas e
  depois só ar até o teto do mundo (qualquer outro bloco desfaz a torre); da última cerca, a rede de cercas ligadas
  para os lados e para cima, até 256. Refeita a cada 256 ticks.
- **Raio:** a cada 128 ticks, em tempestade (ou em chuva, uma vez em dez), cai com chance
  `i·(y + i) / (4096·altura do mundo)`, com `i` = altura + cercas da rede e `y` a casa de baixo da estrutura, numa
  cerca qualquer da rede. O raio é só de efeito e enche o para-raios com 16 milhões de Flux (`lightning_output`).
- **Energia:** sai em alta tensão pelos meios dos quatro lados da camada do meio, para quem estiver encostado.
- **Desenho** (`LightningRodRenderer`): a malha `lightningrod.obj`, parada.
- Livro: capítulo "Para-raios" ao lado dos capacitores, com a planta e uma torre de três cercas. Provas:
  `LightningRodGameTest` (4).

### Fatia 7g — prancheta automática ✅

- **Estrutura** (`AutoWorkbenchMultiblock`, molde `auto_workbench.nbt`): 3×2×3 — andaimes de aço embaixo, engenharia
  pesada atrás à direita nas duas camadas, engenharia leve à esquerda na frente e no meio nas duas, engenharia de
  redstone no meio da frente embaixo; em cima, as esteiras de trás (a da esquerda para a direita, a do meio para a
  frente) e a do meio para a direita, e duas lajes de madeira tratada na frente. O martelo vai na laje do meio. O id é
  `automated_workbench`, porque `auto_workbench` já é a Bancada Automática do BuildWorks.
- **Trabalho** (`AutoWorkbenchLogic`): planta na mesa e receita escolhida na tela (botões com o item, três por linha;
  clicar na escolhida desmarca). A cada 16 ticks, se as 16 casas de materiais dão para uma peça, os materiais vão para
  a esteira, numa fila de até três; a próxima entra quando a última andou 43,75%. Cada peça leva 180 ticks e 23.040
  Flux, e sai pela direita da última esteira, num inventário encostado ou solta.
- **Energia, canos, redstone:** guarda 32.000 Flux; energia (por cima) e canos só na engenharia leve da frente, e os
  canos só põem nas casas de materiais. Um sinal na engenharia de redstone desliga (a chave de fenda inverte); o
  comparador ali mostra o quanto as casas de materiais estão cheias.
- **Desenho** (`AutomatedWorkbenchRenderer`): a malha `auto_workbench.obj` com as esteiras animadas e as peças de
  `auto_workbench_animated.obj.ie` — planta, elevador, broca, braço da prensa e chapa — movidas nos tempos do IE, as
  peças andando pelas esteiras e o desenho da receita escolhida na planta. Sons `process_1`/`process_2` do IE.
- De passagem: a planta de moldes, que já tinha receita, passou a aparecer na aba do criativo.
- Livro: capítulo "Prancheta Automática" com a planta. Provas: `AutomatedWorkbenchGameTest` (5).

### Fatia 7h — barris e cano de fluido ✅

Os multiblocos de fluido do IE (espremedora, fermentador, refinaria, gerador a diesel, misturador) pedem o cano de
fluido na planta, e a espremedora pede também o barril de madeira; por isso eles vêm antes.

- **Barris** (`WoodenBarrelBlockEntity`/`MetalBarrelBlockEntity`): 12 baldes de um fluido só. Em cima e embaixo, cada
  face é entrada, saída ou nada (no estado do bloco, com as texturas `barrel_up_in/out/none` do IE); de fábrica entra
  por cima e sai por baixo; pelos lados não passa nada. Pela saída, até um balde por tique para quem está encostado. O
  martelo troca a face clicada (agachado, a oposta). O de madeira recusa gás e fluido a 573 K ou mais (lava); o de metal
  aceita tudo e para de despejar com sinal de redstone. O comparador lê o quanto está cheio; quebrado, o fluido vai no
  item (o mesmo componente `stored_fluid` dos tanques do IC2, que já mostra a dica).
- **Cano** (`FluidPipeBlockEntity`): não guarda nada. Cada lado aberto liga a quem tem tanque; o que entra é repartido
  entre os tanques da rede (busca de até 1024 canos, guardada até algum cano mudar), na proporção do que cada um aceita,
  até 50 mB por tanque de cada vez — sem a bomba não há pressão. O desenho de cada lado (nada, liso, flange) fica no
  estado do bloco, calculado como o `getConnectionStyle` do IE; os 729 estados usam 73 modelos gerados da malha
  `fluid_pipe.obj.ie` com as peças e giros do `PipeCallbacks` (giros de 90°, então as faces seguem alinhadas). O
  martelo num braço desliga aquele lado nos dois canos; no miolo, religa o lado da face clicada. Quem puxa do cano (a
  bomba, desde a fatia 7n) tira de um tanque da rede sorteado, como o `drain` do IE.
- **Ficou para depois:** as coberturas de andaime e as cores de tinta do cano (o IE não liga canos de cores
  diferentes) e a vista do martelo com os lados desligados. A bomba e a pressão de 1000 mB vieram na fatia 7n.
- Livro: capítulo "Barris e canos" com as três receitas. Provas: `FluidPipeGameTest` (6).

### Fatia 7i — espremedora e óleo vegetal ✅

- **Óleo vegetal** (`IC2Fluids.PLANT_OIL`): fluido novo do Nexus com as texturas do IE e balde no estilo da lata do
  IC2 (a do creosoto recolorida). É o combustível de partida do biodiesel do fermentador e da refinaria.
- **Espremedora** (`SqueezerBlockEntity`, molde `squeezer.nbt`, 3×3×3, martelo no barril do meio): oito casas de
  entrada; cada item com receita vira um processo de 80 tiques, até oito ao mesmo tempo, cada um gastando a energia
  da receita aos poucos (`SqueezerLogic`). O fluido vai para o tanque de 24 baldes e o item, para a casa de saída.
  Receitas convertidas das do IE (`data/industrialnexus/steelworks/squeezer/`): sementes de trigo 80 mB, beterraba 60,
  cânhamo 120, abóbora 40, melancia 20, todas a 6.400 Flux; a do pó de grafite ficou de fora (o Nexus não tem o pó
  de grafite do lúpulo).
- Canos põem sementes no barril do canto de trás (qualquer lado) e tiram o item pela direita do barril do meio; a cada
  8 tiques a máquina empurra um item para quem estiver no vão à direita dos barris. O óleo sai só pela direita do cano
  de baixo, até um balde por tique para quem estiver ali, e um balde vazio na tela sai cheio. Energia por cima da
  engenharia leve da frente; a de redstone desliga (ou liga, invertida pelo martelo) e dá o comparador das entradas.
- Desenho: `squeezer.obj` parado nas três texturas e `squeezer_piston.obj` subindo e descendo 1/32 por tique com a
  suavização do IE (`SqueezerRenderer`); formas por casa portadas de `SqueezerShapes`. Tela com a textura do IE, o
  tanque com a régua por cima e a barra de energia.
- Livro: capítulo "Espremedora" com a planta 3D. Provas: `SqueezerGameTest` (4).

### Fatia 7j — fermentador de etanol ✅

- **Etanol** (`IC2Fluids.ETHANOL`): fluido novo com as texturas do IE (que não o pinta, por isso o balde é claro).
- **Fermentador de etanol** (`FermenterBlockEntity`, molde `fermenter.nbt`): o id `fermenter` já é o fermentador
  de biogás do IC2, por isso este é `ethanol_fermenter` ("Fermentador de Etanol"). O corpo é o da espremedora,
  agora numa base comum (`FluidProcessBlockEntity`, `FluidProcessMenu`, `FluidProcessScreen`,
  `FluidProcessRenderer`); as diferenças do IE: com a redstone desligando ele também não enfileira nem despeja
  (`FermenterLogic.tickServer`), as entradas da tela ficam 16 pixels acima, e ele borbulha em laço a um quarto do
  volume (`fermenter.ogg`). Receitas: maçã, batata e cana 80 mB, baga brilhante 100, baga doce 50, beterraba 40,
  fatia de melancia 20, garrafa de mel 250 com a garrafa de vidro de volta.
- Corrigido de passagem na espremedora: as três caixas do cano do meio não são espelhadas no IE.
- O gerador escreveu por cima do blockstate, do modelo e do saque do `fermenter` do IC2 na primeira rodada; foram
  restaurados, e o id da máquina mudou antes de rodar de novo.
- Livro: capítulo "Fermentador de etanol" com a planta 3D. Provas: `FermenterGameTest` (4).

### Fatia 7k — refinaria ✅

- **Fluidos novos:** biodiesel, acetaldeído e resina fenólica, com as texturas do IE e baldes no estilo da lata do IC2.
- **Pó de salitre** (`dust_saltpeter`): sai do arenito no britador (50%, a receita do IE agora converte inteira) e é
  o catalisador do biodiesel.
- **Refinaria** (`RefineryBlockEntity`, molde `refinery.nbt`, 5×3×3, martelo na engenharia pesada de cima): dois
  tanques de entrada e um de saída, de 24 baldes. A cada tique, com uma receita que case os tanques (em qualquer
  ordem) e o catalisador da tela, gasta os fluidos e a energia e enche a saída; o catalisador não se gasta
  (`RefineryRecipe.findRecipe`). Biodiesel: 8 + 8 mB de óleo e etanol com salitre dão 16 mB por 80 Flux; acetaldeído:
  8 mB de etanol com chapa de prata, 120 Flux; resina fenólica: 12 mB de acetaldeído e 8 de creosoto, 240 Flux. O
  biodiesel de alto cetano (com poção de força) veio na 8w.
- Canos põem fluido pelos canos das pontas, de fora (o primeiro tanque que aceitar); com balde, o cano da esquerda
  é o tanque da esquerda, o da direita o da direita, e a engenharia pesada de baixo é a saída. A saída despeja até um
  balde por tique pela frente da engenharia pesada de baixo e enche um balde vazio na tela. Energia por cima da
  engenharia leve de trás; a de redstone desliga. Ronca em laço enquanto trabalha (`refinery.ogg`).
- Referencial: no molde do IE a face FRONT aponta para −z e a RIGHT para −x (`RelativeBlockFace.offsetRelative`); os
  textos do livro chamam de frente a fileira z 2, a de quem forma a máquina, e de direita o +x visto dali.
- Livro: capítulo "Refinaria" com a planta 3D. Provas: `RefineryGameTest` (5).

### Fatia 7l — gerador a diesel ✅

- **Gerador a diesel** (`DieselGeneratorBlockEntity`, molde `diesel_generator.nbt`, 3×3×5, martelo no gerador de cima
  do meio): parede de radiadores numa ponta, corpo de engenharia pesada, geradores na outra ponta. Tanque de 24 baldes
  que só aceita combustível (`generator_fuel`: biodiesel 250 tiques por balde, creosoto 20; o biodiesel forte ficou
  de fora, como na refinaria), enchido só por cano, pelos canos das pontas do lado dos geradores, de fora (no IE o
  gerador também não aceita balde).
- Energia: oferece 4.096 FE por tique (`dieselGen_output`) em alta tensão por cima dos três geradores de cima. Como no
  IE, só queima nos tiques em que alguém puxou: a fonte conta o que a rede tirou e o tique seguinte gasta
  `10000 / burnTime` mB a cada 10 tiques (o que faltar encurta a espera). Sem consumidor não gasta nada; a
  engenharia de redstone desliga.
- Cliente: a malha parada e a hélice `diesel_generator_fan.obj` girando em volta do eixo da frente (a frente do IE é
  o oposto do nosso `facing`), ganhando e perdendo a velocidade em 80 tiques; fumaça de fogueira no escapamento a
  cada 2 tiques; ronco em laço a meio volume (`diesel_generator.ogg`).
- Livro: capítulo "Gerador a Diesel" com a planta 3D. Provas: `DieselGeneratorGameTest` (5).
- Rede de energia: uma fonte que aparece em várias faces da mesma rede (os três geradores de cima, os quatro meios do
  para-raios) entra em cada face como ponta de caminho, mas a oferta e a puxada contam uma vez só (`EnergyNetwork`,
  `repeatedSource`); antes um cabo por cima dos três geradores via o triplo.

### Fatia 7m — misturador ✅

- **Fluidos novos:** concreto líquido (`liquid_concrete`, o `concrete` do IE, com outro nome porque `concrete` é o
  bloco) e ácido de redstone, com as texturas do IE e baldes no estilo da lata do IC2. O herbicida do IE é o
  `weed_ex` do Industrial Core: o que já existe funde.
- **Concreto e laje de concreto** (pedra do IE: dureza 2, resistência 10), com as receitas de bancada, de cortador e
  de laje para bloco do IE. O resto da decoração de pedra (tijolos, ladrilhos, escadas, muros, cânhamo-concreto) fica
  para depois.
- **Concreto líquido** (`ConcreteFluid`): escorre a cada 20 tiques e guarda uma idade de 0 a 31 no estado
  (`IEProperties.INT_32`). O que escorre herda a idade do vizinho de lado mais velho, mais um (o que cai, também a de
  cima), e cada tique soma um. Com 31 endurece: laje se era lâmina fina (nível 5 a 7), bloco nos outros casos; a fonte
  só depois que o que escorreu dela à volta endureceu. Quem estava dentro ganha **Pés de Concreto**, sem prazo:
  velocidade e salto −200% e o campo de visão parado; o efeito some quando o bloco dos pés deixa de ser concreto
  (`concrete_for_concrete_feet`).
- **Misturador** (`MixerBlockEntity`, molde `mixer.nbt`, 3×3×3, martelo na chapa do meio): oito casas, 16.000 Flux e
  um tanque de 8 baldes de vários fluidos em camadas (`MultiFluidTank`: o que entra de fora fica em cima, o que a
  receita faz fica embaixo).
  - A cada tique, com energia e lugar na fila (até oito), cada fluido que faça receita com os itens das casas livres
    põe um processo, que prende as casas dele.
  - O processo dura, em tiques, a quantidade de fluido da receita e troca 1 mB por tique. Com energia sobrando anda
    até 8 tiques de uma vez (`getMultipleProcessTicks`), pela média do que foi oferecido e do que saiu, como no
    `AveragingEnergyStorage`, que conta o oferecido mesmo com o buffer cheio.
  - Receitas: concreto (500 mB de água, duas areias, cascalho e argila; 3.200 Flux), herbicida (500 mB de etanol, pó
    de enxofre e pó de cobre; 3.200) e ácido de redstone (250 mB de água e pó de redstone; 1.600). Dois processos
    podem dividir o mesmo fluido, como no IE: 500 mB de água com areia, cascalho, argila e redstone fazem os 250 mB de
    ácido e só metade do concreto, que fica parado esperando mais água.
- Saída: até um balde por tique pela frente do cano da frente, no que estiver encostado ali. Sai o fluido de baixo,
  quando há mais de um fluido ou nenhuma receita; com o botão da tela, saem todos, a partir do de cima.
- Entradas: fluido pelo cano da esquerda, de fora (o balde também enche ali); o balde tira o de baixo pelo cano da
  frente. Itens pelas chapas de trás, em qualquer casa. Energia por cima da engenharia leve da frente; a de redstone
  desliga, e o comparador nela lê quanto as casas estão cheias.
- Tela: a barrinha do que falta ao lado de cada casa presa, o tanque em camadas com a dica de cada uma, o botão de
  saída e a energia.
- Cliente: a malha parada, a pá `mixer_agitator.obj` girando 9° por tique no meio da cuba e o fluido de cada camada
  como um quadro na altura dela; ronco baixinho em laço (`mixer.ogg`).
- Os capacitores de BT e MT ganham receita, com o ácido de redstone; o de AT espera o grafite (fatia 7o).
- Desvios:
  - partículas do Minecraft (bolha estourando e pedaços do fluido) no lugar das do IE;
  - canos não tiram itens das casas presas (no IE tiram, e o processo acabaria sem os itens);
  - o salto preso pelo atributo, e não pelo evento de pulo;
  - o campo de visão parado por um mixin no cliente;
  - a receita de bancada do ácido do IE (balde d'água e redstone) fica de fora: quem faz é o misturador.
- Livro: capítulo "Misturador" com a planta 3D e as receitas do concreto; o capítulo dos capacitores mostra as
  receitas. Provas: `MixerGameTest` (7) e `ConcreteGameTest` (4).

### Fatia 7n — bomba de pressão e saída de fluido ✅

A envasadora pede a bomba na planta, e a bomba dá ao cano a pressão que faltava; por isso ela vem antes.

- **Bomba de pressão** (`pressure_pump`, a `fluid_pump` do IE; o id e o nome "Bomba de Fluido" já eram do Following
  Machines): dois blocos de altura (`dummy` no estado). Pôr a de baixo põe a coluna; quebrar qualquer das duas leva a
  outra junto, com um item só.
  - As faces de baixo e dos lados da parte de baixo são entrada, saída ou nada (texturas `fluid_pump_up/side_*` do
    IE); de fábrica, entrada por baixo. O martelo troca a face clicada (agachado, a oposta); agachado na coluna, liga e
    desliga o pedregulho. A chave de fenda inverte o redstone.
  - A cada tique o tanque (4 baldes) sai pelas faces de saída, repartido pelo que cada vizinho aceita. Com sinal de
    redstone (em qualquer das duas partes, `XOR` o invertido), cada face de entrada puxa do tanque encostado e manda
    direto para as saídas: 50 mB, ou 1000 mB com pressão.
  - **Pressão:** com 5 Flux (`pump_consumption_accelerate`), o cano encostado leva e devolve até 1000 mB por tanque
    em vez de 50; o custo é cobrado só quando a transação fecha com mais de 50 mB. Guarda 8000 Flux, que entram por
    cima da coluna (baixa tensão).
  - **Fluido no mundo:** se refaz fonte (a água), tira um balde a cada 20 tiques de uma fonte com mais de uma fonte
    vizinha, sem mexer nela; se não (a lava), procura as fontes ligadas (até 2048, 64 casas por tique, a cada 40
    tiques) e tira a última achada, com pedregulho no lugar se ligado. Cada balde do mundo custa 250 Flux.
- **Cano:** agora também dá fluido (`extract`, o `drain` do IE): quem puxa tira de uma saída da rede sorteada pela
  hora do mundo, que não seja o lado de onde se puxa; a bomba recebe e puxa sob pressão.
- **Saída de fluido** (`fluid_placer`): tanque de 4 baldes, as seis faces configuráveis (de fábrica, entra por cima
  e sai pelas outras). A cada 16 tiques, com um balde, põe uma fonte (pelo `emptyContents` do balde) na casa vazia
  mais baixa ligada às faces de saída, até 64 blocos, nunca acima de si; atravessa o fluido que ela mesma pôs. A cada
  512 tiques refaz a busca; o martelo também. Um sinal de redstone desliga (a chave de fenda inverte).
- Desvios:
  - a casa da lista que já não tem fonte só sai dela, sem pedregulho (o IE esperava um `null` que nunca vem);
  - `FlowingFluid.canConvertToSource` é protegido na 26.4: um invocador (`FlowingFluidAccessor`) o chama.
- Livro: capítulo "Bomba de pressão" com as duas receitas; o capítulo dos canos fala do cano que dá fluido. Provas:
  `FluidPumpGameTest` (7).

### Fatia 7o — envasadora ✅

- **Envasadora** (`BottlingMachineBlockEntity`, molde `bottling_machine.nbt`, 3×3×2, martelo na esteira do meio):
  atrás, chapas de ferro à esquerda, a bomba de pressão no meio sobre um andaime e engenharia leve à direita; na
  frente, a de redstone entre andaimes e três esteiras para a direita. Ao desmontar, a bomba volta inteira; quebrar
  qualquer das duas casas dela dá uma bomba só (a metade que sobra some sozinha: `FluidPumpBlock.updateShape`).
  - Fila de dois na esteira (`InWorldProcessor`): entra pela esteira da esquerda (item solto ou de cano e esteira pela
    face esquerda) quando o último já andou 60% do caminho; cada um dura 60 tiques e gasta 8 Flux por tique; 20 tiques
    de ida, o elevador sobe em 3,75, e no ponto de troca (45%) recebe o fluido; sai pela direita, no inventário
    encostado ou solto ali.
  - Com receita, tira o fluido da receita do tanque e o item vira o resultado; sem receita, qualquer recipiente de
    fluido (`FluidStorage.ITEM`) é enchido com o que houver. Até encher, ele volta um tique e espera debaixo do bico,
    enquanto houver fluido; o martelo troca isso para deixar passar meio cheio (aviso na barra).
  - Tanque de 8 baldes de um fluido só, que só entra (as faces de fora da chapa de baixo: a de trás e a do lado);
    16.000 Flux por cima da engenharia leve de cima, na baixa tensão; um sinal na de redstone desliga, a chave de
    fenda inverte.
  - Receitas (26): concreto dos 16 pós (125 mB de água), lama (250), esponja molhada (1000), o envelhecimento do cobre
    em três passos (125 mB de ácido de redstone), couro sintético (125 mB de óleo vegetal, molde de placa e tecido de
    cânhamo), chapa de duroplástico (250 mB de resina fenólica, molde de placa), quatro blocos de duroplástico (4000,
    molde de compactar 2×2), placa de grafite (250 mB de creosoto, molde de placa e um pó) e eletrodo de grafite
    (1000, molde de haste e quatro pós). Ficam de fora o cartucho vazio e o disco de corte, que esperam os itens deles.
  - Cliente: a malha parada separada por objeto e material (`ObjMesh.loadObjectMaterials`: o vidro usa a textura do
    corpo e vai translúcido), a esteira animada, o elevador subindo debaixo de cada item, o fluido numa caixa de 7
    pixels no vidro, os itens de pé andando e trocados pelo resultado no ponto de troca; o som do bico.
- **Grafite pirolítico:** o pó sai da espremedora (oito pós de coque, 19.200 Flux); o britador mói a placa e o lingote
  de volta. O lingote existe só para isso, como no IE. A placa entra no capacitor de AT, que ganha receita.
- **Eletrodo de grafite** (`GraphiteElectrodeItem`): 96.000 de vida (um por tique de trabalho do forno a arco), com a
  integridade na dica.
- **Duroplástico** (chapa e bloco) e **couro sintético**, que também sai na bancada (oito tecidos de cânhamo em volta
  de um favo de mel) e entra no rótulo `c:leathers`.
- Desvios:
  - a envasadora não espelha (como as outras máquinas do porte);
  - sem stencil: o recipiente aparece inteiro, sem o enchimento subindo (o que o IE faz quando o stencil falta);
  - pela face de entrada entra um item por vez (o IE copiava a pilha inteira no processo, um item a mais por cano);
  - o eletrodo empilha um só (a 26.4 não deixa empilhar item que se gasta; no IE, 16).
- Livro: capítulo "Envasadora" com a planta 3D e as receitas do couro sintético e do capacitor de AT; o capítulo dos
  capacitores mostra o de AT. Provas: `BottlingMachineGameTest` (9).

### Fatia 7p — forno a arco ✅

- **Forno a arco** (`ArcFurnaceBlockEntity`, molde `arcfurnace.nbt`, 5×5×5 com 77 casas, martelo no caldeirão da
  frente): a cuba 3×3×3 de tijolos de alto-forno reforçados sobre lajes de chapa de aço (só a de baixo serve); atrás, a
  parede de chapa com seis engenharias leves e a torre dos eletrodos; dos lados, pernas de chapa, bloco de aço e
  engenharia pesada; na frente, o caldeirão, o andaime no canto esquerdo e a engenharia de redstone em cima dele. Ao
  desmontar volta tudo, o caldeirão inclusive.
  - 26 casas: 12 entradas, 4 aditivos, 6 saídas, a escória e 3 eletrodos. Fila de até 12, uma por entrada, todas
    andando juntas; cada processo reserva a entrada e os aditivos que gasta, e os outros só veem o que sobrou. Cada um
    gasta por tique a energia da receita dividida pelo tempo, e só anda com os três eletrodos, lugar para as saídas
    (as da semente dele) e para a escória; se a entrada ou os aditivos somem, o processo some.
  - Cada tique de trabalho gasta um ponto de cada eletrodo (96.000 de vida); com sorte de 1 em 10, um trovão.
  - 64.000 Flux pelas costas das três engenharias leves de baixo da parede, na baixa tensão. Entradas pelo tijolo do
    meio da borda esquerda do alto da cuba (casa vazia recebe a pilha toda; senão enche as do mesmo item, das menores
    para as maiores), aditivos pelo da direita; de 8 em 8 tiques uma unidade de cada saída vai para o inventário em
    frente ao caldeirão e até 16 de escória para o de trás da chapa do meio. Um sinal na de redstone desliga, a chave
    de fenda inverte. Comparadores: na de redstone, as entradas; no topo da torre, o eletrodo mais gasto.
  - Receitas (44): minérios (2 lingotes e escória), minérios brutos (1 e meia chance de outro), blocos brutos, pós,
    aço (lingote de ferro e pó de coque, com escória), bronze, electrum, constantan, vidro isolante e sucata de
    netherita. Ficam de fora as de metais que o Nexus não tem (latão, invar, cobalto, ósmio, platina, tungstênio,
    zinco e outros).
    A reciclagem (`arc_recycling_list`), que o IE gera na carga derretendo ferramentas e armaduras de metal de volta
    em lingotes e pepitas, veio na fatia 8v.
  - Tela: as entradas em três colunas com a barrinha do andamento, os aditivos, as saídas, a escória, os eletrodos em
    cima, a energia e o botão que espalha as pilhas grandes pelas entradas vazias (cliques de jogador, como no IE).
  - Cliente: a carcaça (`arc_furnace.obj`), os eletrodos que estão no lugar e o brilho deles trabalhando
    (`arc_furnace_electrodes`), o metal derretido escorrendo da bica e enchendo o caldeirão por 40 tiques depois de
    cada processo (aceso no escuro), o zumbido em laço, as faíscas nas pontas dos eletrodos e a fumaça subindo.
- Desvios:
  - não espelha (como as outras máquinas do porte);
  - pela entrada de cima só entra o que é entrada de alguma receita (no IE, qualquer item, que trancava a casa);
  - a casa aceita até 64 sem passar da pilha do item (no IE, 64 sempre);
  - a porcentagem do processo não vai na dica do item da entrada (no 26.4 a dica é do widget da casa);
  - a faísca (`ArcSparkParticle`) nasce direto no cliente, sem tipo de partícula registrado.
- Livro: capítulo "Forno a arco" com a planta 3D. Provas: `ArcFurnaceGameTest` (8).

### Fatia 7q — montadora ✅

- **Montadora** (`AssemblerBlockEntity`, molde `assembler.nbt`, 3×3×3, martelo na esteira da frente): embaixo, andaimes
  de aço na frente e atrás e a engenharia leve entre as duas de redstone; no meio, a engenharia leve entre chapas de
  ferro, com as duas esteiras correndo para trás; em cima, chapas de ferro no meio e lajes de baixo dos lados. Ao
  desmontar, as esteiras voltam correndo para trás.
  - Três moldes de 3×3 que só guardam cópias (clique com item copia um; mão vazia ou botão do meio limpa; o x pequeno
    limpa a grade) e o resultado de cada um, achado na hora; 18 casas de ingredientes e uma de saída por molde.
  - De 16 em 16 tiques, cada molde com receita, lugar na saída, os ingredientes e 80 Flux faz a receita uma vez. Cada
    ingrediente da receita vira uma consulta (`DefaultAssemblerAdapter`): o do rótulo que casou com o item do molde, ou,
    em receita especial, o item exato. Balde cheio que volta vazio vira 1.000 CL do fluido, que os tanques atendem
    antes das casas (e aí não sobra balde). Os ingredientes vêm das casas, das saídas e do que os moldes de antes
    fizeram na mesma rodada.
  - O que sai e não serve ao próprio molde nem aos seguintes (no uso recursivo, a nenhum) vai para o que estiver atrás
    da esteira de trás; o resto fica na saída. O que a receita devolve vai para a primeira casa onde couber.
  - 32.000 Flux por cima da chapa do meio do teto, na baixa tensão; itens pela face de fora da esteira da frente;
    fluido pela do andaime debaixo dela, para o tanque que já tem o mesmo ou para o primeiro vazio (três de 8.000 CL).
    Um sinal numa das duas de redstone desliga, a chave de fenda inverte; o comparador nelas lê as 18 casas.
  - Tela (230×218): os moldes, as saídas com o resultado apagado quando vazias, os ingredientes, a energia, os três
    tanques e o botão do uso recursivo.
  - Cliente: a malha `assembler.obj` parada, com as esteiras correndo a tira animada, e o som em laço trabalhando.
- Desvios:
  - pela esteira só entra nas 18 casas de ingredientes (no IE, em qualquer das 21, e um item estranho numa saída
    trancava o molde);
  - sem energia bastante a receita só não sai (no IE a tentativa gasta o que houver);
  - o que a receita devolve volta para a casa certa da grade (o IE compara a casa da grade recortada com a da inteira);
  - a sombra do resultado apagado cobre a casa (no IE some na primeira e passa da terceira);
  - leite e os ingredientes de fluido do IE ficam de fora (o Nexus não tem leite fluido nem esses ingredientes).
- Livro: capítulo "Montadora" com a planta 3D, ao lado da prancheta automática. Provas: `AssemblerGameTest` (9).
- Junto: a barra de energia do forno a arco na tela, que chegava negativa acima de 32.767 Flux (os dados da tela viajam
  em 16 bits), passou a ser lida sem sinal.

### Fatia 7r — veios minerais e sonda de testemunho ✅

- **Misturas minerais** (`MineralMix`, `data/industrialnexus/steelworks/mineral`, 22): minérios e rejeitos com chance
  (divididas pela soma), peso, chance de rejeito, grupos de rótulos de bioma (um de cada grupo) e a pedra do testemunho.
  O gerador troca o rótulo de minério do IE pelo item do jogo (o do Minecraft antes, o do Nexus depois); minério de
  metal que o Nexus não tem fica com a chance e sem item (sorteado, não dá nada). Vão ao cliente a cada recarga
  (`MineralsPayload`): o testemunho se desenha e a dica se conta por elas.
- **Veios** (`Minerals`, um `SavedData` por dimensão; `MineralVein`): na geração de cada chunk, de todo bioma
  (`mineral_veins` em `UNDERGROUND_ORES`), o ruído simplex de semente 1309 do IE, a 1/16 de bloco, tem de passar de
  0,9 em alguma coluna; nasce ali um veio de raio 12 + 0..31 se não encosta em outro, com a mistura sorteada pelo peso
  entre as que servem a algum bioma da coluna (do fundo à superfície, de quatro em quatro blocos) e já gasto em até
  20 %. Rende 38.400; a coluna dá peso a cada veio pela saturação (1 no centro, 0 na borda) e a chance de rejeito
  cresce com a distância (3d² − 2d³ do quadrado da distância relativa).
- **Ferramentas de prospecção** (`SurveyToolsItem`, 300 usos): 50 tiques sobre um bloco de
  `survey_tool_targets`; sorteiam um veio da coluna e contam o nome, depois o rumo, depois também a distância (ou que o
  centro é ali). As pistas ficam no item por veio; a menos de 4 blocos de uma já anotada não conta.
- **Sonda de testemunho** (`SampleDrillBlock`, três de altura, sempre para o norte como no IE): o clique começa
  (com 40 Flux guardados) ou entrega o testemunho; 200 batidas de 40 Flux (8.000 guardados, pelos lados da parte de
  baixo), parada com redstone ou sem chão; no cliente a broca do meio gira 22,5° por batida, desce até 2,8 blocos e
  solta pedrinhas na primeira metade.
- **Testemunho** (`CoresampleItem`): os veios com a parte, a saturação e o rendimento esperado
  ((38.400 − gasto) × (1 − rejeito)), a dimensão, o lugar e a idade. A coluna (renderizador especial `coresample`) tem
  uma faixa por minério, da altura da chance, com a textura do bloco. Agachado, vai ao chão num suporte
  (`CoresampleBlock`): agachado de novo, volta; com um mapa da mesma dimensão, põe ou tira um alvo e guarda os veios
  dele no mapa; na mira aparecem os veios do testemunho e, num mapa na moldura, os da marca mais perto.
- `/steelworks mineral list|get|put|setDepletion` (o `/ie mineral` do IE).
- Desvios:
  - o `super_mineral_vein.json` que sobrou no jar do IE fica de fora;
  - a receita das ferramentas devolve o martelo gasto (no IE ele some na receita);
  - metais que o Nexus não tem (berílio, fósforo, mercúrio, titânio, platina, ósmio e tório) ficam sem item;
  - a remoção do bloco de musgo da lista de alvos da prospecção não existe no Fabric: a lista é escrita inteira, com a
    grama e a lama, que o `#minecraft:dirt` da 26.4 deixou de ter;
  - o nome da dimensão do testemunho é traduzido para as três do jogo (o IE só tira o "the_").
- Livro: capítulo "Veios minerais" com as receitas e a lista dos veios. Provas: `MineralGameTest` (13).

### Fatia 7s — escavadeira e roda de caçambas ✅

- **Escavadeira** (`ExcavatorBlockEntity`, molde `excavator.nbt`, 3×3×6, martelo na engenharia pesada do meio de trás):
  a coluna do meio dos braços fica fora do molde, para a roda. Ao formar, tenta formar a roda de lado, com o centro na
  casa (1, 1, 1) (o `createStructure` do IE; aqui um `afterForming` no `StoneMultiblock`). Guarda 64.000 Flux e gasta
  4.096 por tique enquanto liga, pelas três tomadas do lado (`RelativeBlockFace.LEFT`); a caixa de redstone de trás
  desliga (a chave de fenda inverte). Sem roda nos braços não faz nada.
- **Roda de caçambas** (`BucketWheelBlockEntity`, molde `bucket_wheel.nbt`, 7×7×1, martelo no bloco de aço do centro):
  forma sozinha também; gira 1° por tique nos dois lados, sincroniza a cada 20 e guarda as oito caçambas. Formada do
  lado oposto ao que a escavadeira usa, ela se desenha sem espelhar (`reverseRotation` do IE: a frente dela girada
  comparada à do motor).
- **Escavação**: quando o giro passa de 40° dentro de cada 45°, a caçamba de baixo (a oposta à de cima) se enche: primeiro
  com o que estiver no caminho, nas 11 casas sob a roda, na ordem do IE — só o que sai sem ferramenta (o jogador falso
  do IE está de mão vazia), com o saque de uma picareta de ferro com toque suave, o primeiro item na caçamba e o resto
  no chão —; senão, com um minério do veio sorteado sob o centro da roda, ou um rejeito pela chance da mistura e pela
  do veio no lugar, gastando o veio (mesmo esgotado o IE chama o gasto). A caçamba de cima despeja na saída atrás do
  motor (`DroppingMultiblockOutput`), com o som `ore_dump` e a chuva de 128 pedaços (com o z trocado do IE).
- Desenho: o corpo é a malha `excavator.obj` no mestre; a roda é `bucket_wheel.obj.ie` girando no eixo, com as
  caçambas cheias pintadas com a figura do bloco que levam (pedregulho, se não for bloco). Som em laço
  `ore_conveyor` a 0,125.
- Desvios:
  - não espelha (como as outras máquinas do porte);
  - sem comparador: o IE calcula a reserva do veio, mas registra o `ComparatorManager` sem casa nenhuma, e o sinal não
    sai em lugar algum — aqui também não;
  - sem a interface de máquinas do IE (que não foi portada);
  - o bloco cavado toca a quebra uma vez (no IE o `playerWillDestroy` do jogador falso e o próprio IE tocam duas).
- Livro: capítulo "Escavadeira" com a planta inteira (`excavator_demo`), a roda e o motor. Provas: `ExcavatorGameTest` (5).

### Fatia 7t — observador ressonante ✅

- **Observador ressonante** (`ResonanzObserverBlockEntity`, o `chunk_loader` do IE; aqui `resonanz_observer`, porque
  `chunk_loader` é o do Industrial Core): molde `chunk_loader.nbt`, 3×5×3, martelo no painel de redstone da frente. Com
  o sinal liberado e ao menos 128 Flux guardados, queima uma folha de papel (`#c:paper`) a cada 60 segundos e segura os
  chunks de x − 32 até o anterior ao de x + 32 (e o mesmo em z) em volta do mestre. Energia (32.000) pela face de fora da
  engenharia leve de um lado, papel só de entrada pela do outro; o sinal desliga e a chave de fenda inverte. Sem papel
  solta os chunks; sem energia ou com sinal, solta e perde o resto da folha. Ao desmontar, solta.
- **Tíquetes** (`ResonanzTickets`): um tipo próprio, com as marcas do `/forceload` menos a do disco (carrega, faz
  andar, mantém a dimensão), no nível 31 do `ticking` do IE; cada chunk guarda quais observadores o seguram e o tíquete
  só sai com o último, como o controle por dono do NeoForge. Ao disco vão os donos (`steelworks_resonanz`); ao abrir o
  servidor cada um é conferido como no `TICKET_CONTROLLER` do IE — ainda é um observador e com folha correndo — e só
  esses tornam a segurar os chunks. Um observador que sumiu sem soltar (arena de prova limpa, bloco trocado por
  comando) não deixa chunks presos.
- **Tela** (`ResonanzObserverScreen`): a lista do que ele mantém andando — os blocos com tique no servidor nos chunks
  dele, juntos por bloco e pela ordem do nome, "3x Fornalha" —, rolando com a roda do mouse e com a linha comprida
  correndo depois de um segundo sob o mouse; clicar numa linha solta do sensor uma vibração até cada bloco dela. A casa
  do papel, o resto da folha ao lado e a energia. A lista vai à tela por um pacote sempre que muda.
- Desenho: a malha `chunk_loader.obj.ie` no mestre, o vidro translúcido, a ametista com a figura do sensor do jogo e a
  folha correndo (a textura animada do bloco) só enquanto trabalha.
- **Nota ressonante** (`ResonanzNote` e o mixin `NoteBlockMixin`): o bloco musical de instrumento comum sobre a
  engenharia ressonante toca `note_block_resonanz` na altura da nota, como disco e alto, com a legenda do bloco musical
  do jogo; o evento do bloco não segue.
- Esquisitices do IE mantidas: os 128 Flux só saem na troca da folha (a conta de cada tique é só conferida); o sinal é
  lido no canto de cerca da frente, ao lado do painel (o `REDSTONE_POS` do IE), e um sinal no painel chega pelo bloco;
  o último chunk de cada lado fica de fora.
- Desvios:
  - a lista não conta chunk descarregado (o IE o carrega ao montar a lista);
  - sem a conquista secreta das três notas (o Steelworks ainda não tem conquistas) nem a do manual, que esconde o
    capítulo no IE.
- Livro: capítulo "Observador Ressonante" com a receita da engenharia ressonante e a planta. Provas:
  `ResonanzObserverGameTest` (8).
- Correção no Craft Energy do Nexus achada aqui: a consulta de energia de uma block entity recém-carregada saía no meio
  do carregamento do chunk, e a da sonda de testemunho pede a block entity da parte de baixo — o servidor esperava pelo
  próprio chunk e travava ao abrir um mundo com sonda. A consulta agora fica para o começo do tique seguinte.

### Fatia 7u — redoma de cultivo ✅

- **Redoma de cultivo** (`GardenClocheBlockEntity`, o `cloche` do IE; aqui `garden_cloche`): três blocos de altura, o
  de baixo é o mestre; ao pôr, os dois de cima têm de estar livres. A frente (a portinhola) é o lado oposto ao `FACING`,
  virada para quem pôs. Solo, semente, fertilizante e quatro casas de colheita; tanque de 4 baldes; 16.000 Flux.
- **Trabalho**, como no `tick` do IE: com receita (semente, solo e o fluido do tanque), dose ativa e ao menos 8 Flux, o
  crescimento soma 1 × o modificador do fertilizante e gasta 8 Flux e um tique da dose; passando do tempo da receita,
  sorteia as saídas e, se todas cabem, vão às casas e o crescimento volta a zero. Sem receita, dose ou energia, o
  crescimento zera. Acabada a dose e com 250 mB no tanque, sai outra: 6000 tiques, o modificador 1 vezes o do item na
  casa de fertilizante, que gasta um. A cada 8 tiques até 16 de cada casa vão ao inventário em frente à portinhola. Um
  sinal de redstone para tudo (o servidor e o desenho).
- **Receitas** (`SWRecipes.CLOCHE`, `steelworks/cloche`, 40 do IE): semente, solo, tempo, fluido (água sem dizer; lava
  nos fungos do Nether, comparado pelo fluido, como o `FluidIngredient.single` do IE), saídas com chance e o desenho.
  As listas de solo do IE (micélio ou podzol nos cogumelos) e de entrada de planta (papel ou bambu na lâmpada) viram
  etiquetas do porte em `industrialnexus:steelworks/`. **Fertilizantes** (`SWRecipes.FERTILIZER`, 5): farinha de osso e
  escória 1,3, fertilizante industrial 1,6, salitre 1,2, enxofre 1,1. Receitas e fertilizantes vão ao cliente por um
  pacote (`ClocheRecipesPayload`): o desenho e as casas da tela dependem deles.
- **De fora**, como o `registerCapabilities` do IE: energia pelos lados de través da parte de baixo e por cima da de
  cima; fertilizante (só entra, só o que é fertilizante) e tanque (só os fluidos de alguma receita) pela frente, por
  trás, por cima e por baixo da de baixo; a colheita sai só pela portinhola do meio.
- **Tela** (`GardenClocheScreen`): solo e semente um de cada, e só o que forma par com a outra casa em alguma receita
  (`isValidCombinationInMenu`); a régua do tanque, a barra verde do fertilizante dissolvido com a quantidade e o
  modificador, a energia e a seta do crescimento por trás do fundo.
- **Desenho** (`GardenClocheRenderer` e `ClochePlants`, o `ClocheRenderer` e as `ClocheRenderFunctions` do IE): a malha
  `cloche.obj.ie` girada para a frente, a terra com a figura de cima do solo (terra, terra grossa, grama e caminho viram
  terra arada molhada; sem solo, a madeira tratada da malha), o vidro translúcido e a planta sem girar, nos sete jeitos
  do IE — lavoura pela idade, lavoura dupla (cânhamo, planta-jarro), empilhada (bambu, cana, cacto), caule (abóbora,
  melancia, com o fruto inchando), genérica, flor dupla e coro. O pó vermelho sobe do alto, 1 em 8 tiques. O item leva a
  malha inteira, com o vidro translúcido.
- **Lâmpada incandescente** (`light_bulb`, planta de componentes, 3 de uma vez) e **fertilizante industrial**
  (`industrial_fertilizer`; `fertilizer` é o do Industrial Core): receita do IE à mão.
- Esquisitices do IE mantidas: a dose sai mesmo sem receita (com semente e fluido no tanque); a semente de trigo sai em
  1 de 4 colheitas; o fluido é comparado exato, sem etiqueta.
- Livro: capítulo "Redoma de Cultivo" na aba Steel, ligado ao cânhamo, com as receitas da redoma, da lâmpada e do
  fertilizante. Provas: `GardenClocheGameTest` (9); as da bancada contam a sétima receita de componentes.

### Fatia 7v — fios de redstone ✅

- **Fio de redstone** (`WireType.REDSTONE`, categoria `REDSTONE`, sem energia): cor `0xFF2F2F`, 1/32 de diâmetro, 32
  blocos no máximo, o rolo `wire_coil_redstone` ("Leva sinais de redstone"). Só os conectores de redstone e o disjuntor
  o aceitam.
- **Rede** (`RedstoneWires`, o `RedstoneNetworkHandler` do IE): os pontos ligados por fio de redstone, e por dentro dos
  blocos (`WireConnectable.internalPoints`: o disjuntor ligado une as duas pontas, como as ligações internas da
  `LocalWireNetwork`), somam 16 canais; cada canal vale o maior sinal que um ponto manda nele. A rede não guarda nada:
  quando algo muda ela é somada de novo e todos os conectores dela são avisados (`updateValues`). Os pontos de chunks
  descarregados ficam de fora; descarregar um conector refaz a rede do resto na batida seguinte (`updateNextTick`).
  Diferença do IE: lá, juntar ou partir redes locais mexe nos valores guardados; aqui pôr ou tirar um fio, ou ligar o
  disjuntor, só marca a rede para ser somada de novo, o que dá o mesmo resultado.
- **Conector de fio de redstone** (`ConnectorRedstoneBlockEntity`; `connector_redstone`): de entrada (padrão) ou saída, e
  um canal (branco). O modo e o canal ficam no estado do bloco, porque o modelo muda com eles (no IE ficam no block
  entity e o modelo os lê por callback). Aceita quantos fios forem. Na entrada manda à rede o maior sinal em volta,
  menos o de um conector vizinho da mesma rede e do mesmo canal (`acceptSignalFrom`, senão um prende o outro); do pó de
  redstone ao lado lê a força do pó. Na saída solta o canal: forte no bloco de apoio, fraco para os lados, nada para a
  frente. Não cai quando o apoio some (só os de energia caem). Diferença: o pó de redstone da 26.4 liga em qualquer
  fonte de sinal, então encosta no conector também pelo lado do apoio (o `canConnectRedstone` do NeoForge não existe no
  Fabric).
- **Conector-sonda** (`ConnectorProbeBlockEntity`; `connector_probe`): a cada 8 batidas lê o comparador do bloco de
  apoio (atrás de um bloco sólido, o seguinte, ou uma moldura com item virada para o mesmo lado) e, se passar do limiar,
  manda no canal de envio; solta no mundo o canal de recepção. Os dois canais ficam no estado; o limiar, no block entity.
- **Chave de fenda**: abre a tela do conector (o botão de entrada/saída e os 16 canais) ou a da sonda (o limiar de 0 a
  15 e os canais de envio e recepção), só botões sobre o mundo, como as `ClientBlockEntityScreen` do IE; cada botão manda
  uma chave ao servidor (`RedstoneConfigPayload`, só ao alcance da mão). Com a chave na mão, a mira mostra o canal e o
  modo (ou os dois canais, na sonda).
- **Modelos**: as malhas `connector_redstone.obj.ie` (uma com `io_in`, outra com `io_out`) e `connector_probe.obj.ie`
  (vidro translúcido); as faixas `coloured`, `colour_in` e `colour_out` são tingidas pela cor de tinta do canal. A 26.4
  tirou o RGB do `DyeColor`: as cores da 1.21 que o IE usa estão em `ChannelColors`.
- Receitas do IE à mão: rolo (4), conector (4) e sonda. Livro: capítulo "Fiação de Redstone" na aba Steel, depois dos
  disjuntores. Provas: `RedstoneWireGameTest` (8): da entrada à saída com as lâmpadas, canais à parte, o mais forte
  vence, vizinho ignorado, quebra, disjuntor, sonda com limiar e o pacote da tela.

### Fatia 7w — célula de estado e temporizador ✅

- **Célula de estado de redstone** (`RedstoneStateCellBlockEntity`; `redstone_state_cell`): presa como os conectores,
  fala só com a rede de fios (não lê nem solta redstone no mundo, e o pó de redstone não encosta nela). Três canais:
  gravar, apagar e saída. Com gravar e apagar diferentes, sinal no de gravar põe o valor dele na saída, e sinal no de
  apagar (sem o de gravar) zera; o valor fica guardado entre um e outro. Com os dois iguais, cada subida do sinal liga
  (com o valor dela) ou desliga. Guardando um valor, solta pó vermelho na ponta a cada 32 batidas.
- **Temporizador de redstone** (`RedstoneTimerBlockEntity`; `redstone_timer`): a cada intervalo (de 8 a 200 batidas,
  80 de padrão) manda à rede um pulso de 15 no canal de saída. O pulso dura duas batidas, como no IE (ao recomeçar, a
  contagem fica em zero, e o pulso só cai na batida seguinte). Exigindo sinal de controle, só corre
  com sinal no canal de controle, e a subida dele recomeça a contagem. Como no IE, fica no modo de entrada do conector:
  nunca solta sinal no mundo (o pó encosta, mas não acende) e não manda à rede o que lê em volta. A mira com a chave de
  fenda mostra o intervalo (em tiques abaixo de 20, em segundos acima) e o canal.
- **Bloco** (`RedstoneDeviceBlock`): o conector de redstone sem o modo de entrada ou saída; o canal de saída fica no
  estado (a faixa do temporizador toma a cor dele), o resto da configuração no block entity, como no IE. Formas do IE.
- **Telas** (chave de fenda): a da célula com as três grades (gravar, apagar e, embaixo, saída); a do temporizador com
  a régua do intervalo, as grades de saída e de controle e a caixa de exigir o controle (`GuiButtonCheckbox`, a figura
  `hud/checkbox` do IE). A régua da sonda virou a mesma `ConfigSlider`, com mínimo e texto. O pacote só aceita intervalo
  entre 8 e 200 (o IE aceitava qualquer número vindo do cliente).
- **Modelos**: a malha `redstone_state_cell.obj` (sem tinta) e a `redstone_timer.obj.ie`, com a base de madeira tratada
  empacotada e a faixa `coloured` tingida. O cristal do temporizador é uma caixa girada 45 graus: as faces tortas giram
  de volta no elemento, e o losango de UV do topo dele vira o retângulo que o cobre (a 26.4 só gira a UV de 90 em 90).
- Receitas do IE à mão. Livro: capítulo "Lógica de Redstone" na aba Steel, depois da fiação. Provas:
  `RedstoneLogicGameTest` (5): gravar e apagar, alternar, o pulso de duas batidas sem sinal no mundo, o controle e os
  pacotes das telas.

### Fatia 7x — quadro de interruptores ✅

- **Quadro de interruptores de redstone** (`RedstoneSwitchboardBlockEntity`; `redstone_switchboard`): virado para um dos
  quatro lados (clicado num lado, as costas no bloco clicado; no chão, para onde o jogador olha), com dois bornes de fio
  em cima, cada um na sua rede: o da esquerda (índice 1) é a entrada, o da direita (índice 0) a saída, para quem olha de
  frente. Cada ligação leva um canal da entrada a um canal da saída, direto ou invertido (15 menos o valor); um canal de
  entrada vai a uma saída só, e uma saída recebe de uma entrada só. O sinal não volta da saída para a entrada.
- **Rolo**: pega o borne ainda sem fio, se só um lado estiver vazio; senão, o do lado clicado
  (`getTargetedPoint`). Com a chave de fenda, a mira em cima do quadro diz qual lado é a entrada e qual a saída.
- **Tela** (`RedstoneSwitchboardScreen`, a figura `switchboard` do IE): 16 tomadas de entrada em cima, 16 de saída
  embaixo e o botão de inverter de cada saída. Clica-se numa entrada (o plugue fica no cabo, seguindo o mouse) e numa
  saída; clicar numa saída ligada tira o cabo e o deixa na mão. O cabo é uma faixa de 5 na cor de fogos do canal de
  entrada (`getFireworkColor`, em `ChannelColors`); aqui, um retângulo girado na pose 2D da tela. Os botões mandam
  `addSetting` (a ligação codificada numa chave) ou `removeSetting` pelo mesmo `RedstoneConfigPayload`, agora para
  qualquer `RedstoneWires.Configurable`.
- Diferenças do IE: lá a saída só era refeita quando a rede da entrada mudava, então uma ligação nova só valia no próximo
  sinal e uma ligação tirada deixava o último valor preso no canal de saída. Aqui o quadro guarda a última entrada e
  refaz a saída do zero a cada mudança. E só pede a soma da rede da saída quando a saída muda (no IE, com as duas pontas
  na mesma rede, a soma se refazia a cada batida).
- **Modelo**: a malha `switchboard.obj`, girada pelos estados do IE. Receita do IE à mão. Livro: dois parágrafos e a
  receita no capítulo "Lógica de Redstone". Provas: `RedstoneLogicGameTest` ganha 2 (ligar e inverter, com a ligação
  tirada voltando a zero; uma entrada por saída, o pacote e a escolha do borne).

### Fatia 7y — conector de interface, unidade lógica e bancada de circuitos ✅

- **Circuitos** (`LogicCircuit`, de `LogicCircuitHandler`): dez operadores (COPIA, NÃO, OU, E, OUX, NÃO-OU, NÃO-E,
  NÃO-OUX, IMPLICA, NÃO-IMPLICA) com uma ou duas entradas e a complexidade do IE; 24 registros, as 16 cores do fio de
  redstone e R0–R7. Uma instrução é operador, saída e entradas, e vai no componente `circuit_instruction` do item
  `logic_circuit`; o codec recusa entradas a menos ou a mais. Ingredientes: uma placa de circuito, tantos tubos quanto a
  complexidade e solda = teto((complexidade + entradas + 1) / 2). Os nomes dos operadores vão traduzidos na lista (no
  IE, o nome do enum).
- **Conector de interface de redstone** (`BundledConnectorBlockEntity`; `connector_bundled`): preso num lado de um
  bloco que fala com os 16 canais de uma vez (`RedstoneBundle.Provider`, o `IRedstoneConnector` do IE), só fio de
  redstone, sem cor nem modo. A cada batida, se o bloco preso marcou mudança (`pollDirty`), a rede refaz a soma; a rede
  pede a entrada ao bloco preso e manda a ele os valores dos outros pontos (`getValuesExcluding`). Diferenças: aqui a rede
  também se refaz quando o bloco preso muda (no IE só quando ele perdia a ligação), e o bloco preso só é zerado quando o
  conector é quebrado de verdade, não quando o pedaço do mundo descarrega.
- **Unidade lógica** (`LogicUnitBlockEntity`; `logic_unit`): dez casas, um circuito em cada, e oito registros internos;
  conecta em todos os seis lados. A cada mudança das entradas, zera registros e saídas e roda as instruções em ordem; as
  saídas ligadas mandam 15. Virada para onde o jogador olha (com Shift, ao contrário). Quebrada, leva as instruções no
  item (`circuit_instructions`, copiado pelo saque) e as devolve às primeiras casas. As placas aparecem no modelo por
  propriedades do bloco (`board_0`…`board_9`, num blockstate multipart), no lugar dos retornos de chamada do IE. Tela:
  as dez casas numeradas, sem títulos.
- **Bancada de circuitos do engenheiro** (`CircuitTableBlockEntity`; `circuit_table`): mesa de duas casas como a
  prancheta (o mesmo `WorkbenchBlock`, agora com a fábrica da entidade), desenhada pela malha `circuit_table.obj`. Casas
  da placa, dos tubos e da solda (rótulos `industrialnexus:circuits/pcb|logic|solder`), a de editar e a saída. Energia:
  baixa tensão, 32.000 Flux de capacidade e 256 por batida de entrada (como a redoma), pela tomada atrás da outra
  metade; cada circuito gasta 5.000. Editar um circuito não gasta ingredientes, só o circuito velho. A saída também se
  refaz quando chega energia (no IE só quando uma casa mudava).
- **Tela** (`CircuitTableScreen`, a figura `circuit_table` do IE, 234×182): a lista dos operadores com a barra de
  rolar, os botões das entradas centrados e o da saída (cor num quadrado ou o nome do registro), o campo do nome, "x N"
  ao lado das casas (verde se há, vermelho se falta), a energia, e as casas vazias dizendo o que vai nelas. Sobre um
  botão, um número de 0 a 7 escolhe o registro e uma letra roda pelas cores cujo nome traduzido começa com ela. Um
  circuito na mão clicado no quadro copia a instrução. Diferenças: a cópia vai ao servidor na hora (no IE, no próximo
  clique), e tirado o circuito da casa de editar, a lista destrava. A escolha vai pelo `CircuitTablePayload`. No 26.4
  as casas formam grupos (`SlotGroup`) cujo retângulo cobre o campo do nome e ficava com o clique: a tela passa o
  clique ao campo antes.
- Receitas do IE convertidas. Livro: capítulo "Circuitos Lógicos" depois de "Lógica de Redstone", com as três
  receitas. Provas: `LogicCircuitGameTest` (4: a unidade rodando três circuitos com registro pela rede de
  redstone, o item que guarda os circuitos, a bancada montando, editando e parando sem energia, e as contas e o codec).

### Fatia 7z — interface de máquina ✅

- **Interface de máquina** (`MachineInterfaceBlockEntity`; `machine_interface`, de `MachineInterfaceBlockEntity` do IE):
  bloco de engenharia básica virado para a caixa de controle de redstone de uma máquina de várias peças (a frente,
  com a textura "top" do IE, vai na máquina; posta contra um lado, vira para ele, senão para onde o jogador olha). Só
  vale na peça de redstone da máquina (`isRedstonePart`), e a máquina diz o que se pode perguntar
  (`MachineInterface.Connection`, o `mifHandler` do IE). Conversa com os 16 canais por um conector de interface preso
  em qualquer lado: manda cada condição na cor dela (a última linha numa cor vence) e passa a cor de controle
  (branco de início) como sinal forte, só para a máquina.
- **Verificações** (`MachineInterface.Check`), na ordem do IE: britador, prensa, prancheta automática, espremedora,
  fermentador, refinaria, misturador, envasadora, forno a arco, montadora, serraria, gerador a diesel e escavadeira.
  "Máquina Ativa" aceita Sim/Não; as de quantidade aceitam Saída de Comparador (teto de 15 × fração), Vazio e mais de
  25%, 50% e 75%, ou 100%. As próprias: aditivos, escória e integridade dos eletrodos (a do mais gasto) no forno a arco;
  os três tanques e o armazém que recebe a saída na montadora; o tanque do misturador; os dois tanques da refinaria; a
  lâmina da serraria (e "ativa" lá é serrando). A fila do britador conta o tamanho das pilhas sobre 2048 e a da prensa
  só as peças, como no IE.
- **Tela** (`MachineInterfaceScreen`, a figura `machine_interface` do IE): uma linha por condição, com apagar, a cor
  (roda pelas 16) e as duas caixas de escolha (`GuiSelectBox`; trocar a verificação volta a condição à primeira); seis
  linhas à vista, com as setas; a largura segue o texto mais comprido. Embaixo, "Adicionar" e a cor de controle.
  Sem máquina válida, só o aviso. Tudo vai pelo `RedstoneConfigPayload` (`config_N`, `delete_N`, `input_color`).
- Diferenças: no máximo 64 linhas; as condições só somem quando a máquina falta de verdade (no IE, também enquanto o
  pedaço do mundo dela ainda carregava); o tanque vazio do misturador dá 0 (no IE, uma divisão por zero); um conector
  de interface em qualquer lado vale (o IE também não restringia). "Adicionar Condição" virou só "Adicionar" para caber
  no botão.
- Receita do IE convertida. Livro: capítulo "Interface de Máquina" depois de "Circuitos Lógicos". Provas:
  `MachineInterfaceGameTest` (4: as condições mandando nas cores pela rede, a cor de controle chegando à máquina só pela
  frente, as condições sumindo sem a máquina, e os limiares e o número do pacote).

### Fatia 7aa — torre de rádio ✅

- **Torre de rádio** (`RadioTowerBlockEntity`; `radio_tower`, de `RadioTowerLogic` e `RadioTowerMultiblock` do IE):
  5×19×6, montada pelo martelo na engenharia de redstone do meio da frente. Coluna de concreto de 3×3 com dez andares,
  e na frente o radiador, as chapas de aço, a engenharia leve e as duas de redstone; em cima, a cabine de alumínio
  (chapas, meias-chapas de cima e de baixo, engenharia de redstone por dentro) e o mastro de cercas. A malha é a
  `radio_tower.obj` do IE, desenhada pelo mestre (casa (2, 8, 2)); as caixas de colisão são as do IE.
- **Tomadas**, todas pela face de cima da caixa da frente: à esquerda a energia (64 000 Flux, gasta 128 por batida
  para ficar ligada; abaixo disso cala e não ouve), no meio os sinais que vão e vêm (um conector de interface: o que
  entra sai nas outras torres, e o que elas mandam sai aqui, o mais forte por cor), à direita o controle (a cor mais
  forte que chega troca a frequência pela salva naquela cor). O conector de interface fala com a peça da máquina
  pelo novo `RedstoneBundle.PartProvider`.
- **Rede** (`RadioNetwork`, o `WirelessRedstoneHandler` do IE): por mundo; duas torres se ouvem na mesma frequência,
  ligadas, e com a distância em chunks (ao quadrado) menor que o alcance de cada uma. Transmitem do alto (casa
  (2, 13, 2)). O **alcance** conta, num quadrado de 9×9 chunks, as colunas com a superfície mais de 5 blocos acima do
  ponto de transmissão: `1024 × (1,015 − 1/(1 + e^−(n/256 − 6)))` chunks, entre 16 e 1024; recalculado ao carregar e
  a cada 8192 batidas, como no IE.
- **Tela** (`RadioTowerScreen`, 240×150): a régua de 128 a 384 kHz (clicar, arrastar, rolar ±1), os 16 botões
  coloridos (clique salva a frequência atual, Shift + clique volta a ela), a energia, o alcance em metros e o mapinha
  das torres ao alcance.
- Diferenças: a torre desmontada (ou com o pedaço do mundo descarregado) sai da rede e avisa as outras — no IE ela
  nunca saía e seguia valendo; a frequência e as memórias vão pelos botões do menu (`clickMenuButton`) e não por NBT;
  a tela vale até 8 blocos do bloco clicado, não do mestre (que fica 8 blocos acima do chão). Como no IE, o mapinha
  põe o x para o lado e a **altura** para cima (não o z).
- Livro: capítulo "Torre de Rádio" depois de "Interface de Máquina", com a planta de 19 andares. Provas:
  `RadioTowerGameTest` (3, numa arena própria de 12×20×9: duas torres passando o vermelho, caladas em outra frequência
  e sem energia; a tomada de controle trocando para a frequência salva e a energia só por cima; os valores do alcance).

### Fatia 7ab — caixotes ✅

- **Caixote de madeira e caixote reforçado** (`CrateBlock`/`CrateBlockEntity`; `crate` e `reinforced_crate`, de
  `WoodenCrateBlockEntity` do IE): 27 pilhas, como um baú, com o sinal do comparador pelo quanto está cheio e o funil
  entrando e saindo. Não aceitam o que não cabe em recipiente (caixas de shulker). Um por pilha no inventário.
- **Lacre**: agachado, seis marteladas (meio segundo entre elas) lacram o caixote; lacrado, ele não abre e, quebrado, o
  conteúdo vai dentro do item, que devolve tudo quando posto (e volta aberto). Aberto, quebrado espalha o conteúdo.
  Bater num caixote aberto avisa que ele não está lacrado. O saque é o do IE: o caixote com nome, encantamentos e, se
  lacrado, o conteúdo; se a explosão o desfaz, o conteúdo cai solto. O reforçado tem resistência 1200 e não quebra
  em explosão. Pistões empurram, mas não quebram (a caixa de shulker estoura).
- **Tela** (`CrateScreen`): no lugar do título, o nome editável (até 30 letras), que vai ao servidor a cada letra
  (`CrateNamePayload`) e aparece na mira ao olhar o caixote.
- **Receita que gira e copia** (`TurnAndCopyRecipe`, `industrialnexus:turn_and_copy`, do `TurnAndCopyRecipe` do IE):
  vale também girada um quarto (com o espelho do IE) e copia os componentes das casas listadas. O caixote reforçado leva
  o conteúdo e o nome do caixote do meio; e as receitas giradas do concreto, do radiador e dos rolos de fio de redstone
  e de aço, que até aqui só valiam na posição do molde, passam a valer como no IE.
- Diferenças: o nome em branco volta ao nome do bloco (no IE ficava um nome vazio); o lacre vai pelo evento de uso,
  porque agachado com algo na mão o jogo não pergunta ao bloco; a receita copia só o que foi posto no item (na 26.4 os
  componentes de fábrica incluem o nome e o modelo, que viriam do caixote). Vestir o caixote vazio e o disfarce
  incógnito ficam para a fatia 7ac; os carrinhos com caixote, para depois.
- Livro: capítulo "Caixotes" depois de "Madeira tratada". Provas: `CrateGameTest` (6: aberto espalha; seis marteladas
  lacram, lacrado vai no item e volta; nome e filtro; funil e comparador; o reforçado aguenta a explosão; a receita
  girada leva o conteúdo).

### Fatia 7ac — disfarce de caixote ✅

- **Caixote vestido** (`CrateItem` do IE): o caixote vazio, comum ou reforçado, veste-se no peito (pelo inventário, ou
  com o clique e shift); com algo dentro, não. Na 26.4 isso é o componente `equippable` do item, que o caixote cheio
  perde (no saque lacrado, e a cada batida no inventário, caso chegue cheio por outro caminho).
- **Incógnito** (`SWEffects.incognito`, de `IEPotions.INCOGNITO`): agachado e parado com o caixote no peito, três
  segundos de incógnito; se continuar assim até faltar menos de um segundo, passa ao nível II sem fim. Não é empurrado
  (resistência a repulsão +1). No nível I os bichos o enxergam a um oitavo da distância (`getVisibilityPercent`); no II
  não o enxergam e nenhum o mira (`Mob.setTarget`). Ao levantar, andar ou tirar o caixote, o efeito acaba.
- **Desenho**: agachado com o caixote, o jogador fica sem cabeça, chapéu, braços e mangas, com o caixote no tronco
  (camada nova no desenho do jogador, com o deslocamento do IE); com o disfarce completo, desenha-se só o caixote,
  encaixado na casa do chão onde ele está, sem sombra nem nome. Os clientes sabem quem está incógnito pelo
  `IncognitoSyncPayload` (`MessageIncognitoSync`), mandado a todos quando o disfarce completa e quando acaba.
- **Roubo**: clicar com a mão vazia num jogador de disfarce completo tira o caixote dele e põe na mão de quem clicou; os
  dois veem um «!» vermelho e ouvem o alerta do IE (`alert`, legenda «Alerta!»).
- Diferenças: o IE ganhava a conquista secreta «Alerta!» no roubo; o Nexus não tem as conquistas do IE, então ela não
  vem. Vestir toca o som de equipar genérico (no IE o caixote ia ao peito calado). O livro, como o manual do IE, não
  conta o disfarce.
- Provas: `CrateDisguiseGameTest` (3: só o vazio se veste, nem o lacrado com conteúdo; agachado e parado esconde, no
  nível II nenhum bicho mira, e de pé, andando ou sem o caixote acaba; a mão vazia leva o caixote). Fotos no cliente:
  o caixote no tronco e o disfarce completo, em terceira pessoa.

### Fatia 7ad — passarelas ✅

- **Passarelas** (`CatwalkBlock` do IE): de madeira tratada, de aço e de alumínio. Piso de dois pixels, com grade
  em qualquer dos quatro lados; a grade tem altura 1 na mira e 1,625 na colisão, para não se pular por cima. Ficam
  alagadas na água, como a laje. Receita do IE: três varas em cima, duas dos lados e três lajes de andaime (ou de madeira
  tratada) embaixo, seis passarelas.
- **Escadas de passarela** (`CatwalkStairsBlock`): dois degraus de meio bloco, subindo para onde o jogador olhava ao
  pô-la, com grade à esquerda e à direita de quem sobe. Receita em escada, quatro de cada vez.
- **Martelo**: agachado, o martelo do engenheiro põe ou tira a grade do lado mais perto do ponto clicado (na escada, o
  lado esquerdo ou direito). Vai pelo `DecoTools`, como a escada de metal, porque agachado o jogo pula o bloco.
- **Tinta**: nas de metal, qualquer tinta pinta a faixa da grade (a cor de texto da tinta, como `getRenderColour` do
  IE) e não se gasta; na de madeira tratada, nada.
- Estados e modelos de bloco vão copiados do IE. Diferença: o item da passarela, que no IE junta a base e uma grade pelo
  carregador `composite` do NeoForge, aqui é um modelo só com as duas partes.
- Provas: `CatwalkGameTest` (4: o martelo agachado põe e tira a grade do lado clicado e em pé não mexe; a tinta pinta
  só as de metal e não se gasta; formas na mira e na colisão e o giro levando a grade; a escada escolhe esquerda e
  direita pela direção e tem o degrau alto do lado certo). Livro: capítulo «Passarelas» com as seis receitas. Fotos no
  cliente: um patamar com as três passarelas e as três escadas.

### Fatia 7ae — estante de caixotes ✅

- **Estrutura** (`ShelfMultiblock`, molde `shelf.nbt`, 4×4×2): quatro cercas de aço de pernas, ligadas duas a duas;
  nos dois andares de baixo, passarelas de aço com grade só para fora nas pontas; no de cima, passarelas sem grade. Como
  no IE, o estado é comparado inteiro: passarela pintada ou com grade a mais não serve (a alagada serve). Martelo na
  passarela do meio da frente do primeiro andar.
- **Vagas**: 24, oito por andar. Clique com caixote, caixote reforçado ou caixa de shulker numa vaga livre põe;
  agachado e de mão vazia tira, com o conteúdo; com outra coisa, abre a tela do andar. Na mira, o nome do caixote olhado.
- **Tela** (`ShelfMenu`/`ShelfScreen`): os quatro caixotes da fileira clicada, dois a dois, cada um com o fundo
  dele (o da shulker tingido da cor da caixa) e o nome; o botão ao lado do inventário troca para a fileira de trás.
- **Canos** (`getItemHandler`): pela frente ou por trás, os dois caixotes da fileira; pelos lados, os quatro; por cima
  (só no último andar), a coluna de três; sempre a partir do caixote encostado na face, e só os que há.
- **Desenho**: a malha `shelf.obj` do IE, com cada caixote só se a vaga tiver um, na textura dele (as das caixas de
  shulker são as do jogo).
- Diferença: enquanto está na estante, o conteúdo do caixote fica solto no bloco e volta ao item quando ele sai (no IE
  ele fica no componente do item o tempo todo); para quem joga dá no mesmo. Os canos põem primeiro onde já há do mesmo
  item e depois na primeira casa livre, como o `insertStacking` do Fabric, que é quase a ordem do IE.
- Provas: `ShelfGameTest` (5: forma pela planta do livro e recusa passarela pintada ou com grade a mais; o caixote
  entra e sai com o conteúdo e o nome vai à mira; a tela mostra só as casas dos caixotes da fileira e o botão troca de
  lado; os canos pela frente, por cima e pelo lado, e sem boca no meio, embaixo do último andar e nas pernas; quebrar
  desmonta, a grade volta e o caixote cai com o conteúdo). Livro: capítulo «Estante de Caixotes» com a estrutura. Fotos
  no cliente: a estante cheia, a mira num caixote com nome e a tela de um andar.

### Fatia 7af — isolador de passagem ✅

- **Montagem** (`FeedthroughMultiblock`, aqui `Feedthroughs.tryForm`): o martelo num conector de BT, MT ou AT (relé não
  serve) ou de redstone, preso a um bloco comum (cubo inteiro, sem block entity, desenhado por modelo) que tem do outro
  lado um conector igual, preso de volta. Cada conector pode ter no máximo um fio; os dois não podem estar ligados um ao
  outro, nem a um mesmo ponto (fecharia um laço). As três casas viram o isolador de passagem; o bloco do meio fica
  guardado no mestre, e os fios passam a prender nele (o lado da frente é o ponto 0, o de trás, o 1), sem cair.
- **Fios**: o rolo prende nas casas dos lados, um fio por ponto, da categoria do conector (o isolado também serve); na casa
  do meio, nada. Por dentro, os dois pontos se tocam: a energia passa com o limite do fio desencapado da categoria, e a
  redstone passa os 16 canais. O alicate em qualquer casa corta os fios.
- **Desmontar**: quebrada uma casa, as outras voltam: o bloco do meio, e cada conector com os fios do seu lado. Os fios
  do lado quebrado caem como rolos. Quebrar o meio dá o que o bloco daria (a pedra dá pedregulho); os conectores voltam
  presos ao nada e caem, como no IE. Quebrar leva o tempo do bloco do meio. O conector de redstone volta na entrada, no
  canal branco, como o do IE, que guarda isso fora do estado.
- **Desenho** (`FeedthroughModel`): a casa do meio mostra o bloco do meio com a luz e a tinta do lugar; as dos lados, o
  conector e a placa de terracota com um pedaço da textura dele, encostada na face do bloco. As lascas da quebra são as
  do bloco do meio.
- Diferenças: o isolador de passagem não tem item (o do IE não está em aba nenhuma e só sai com comando). As três casas
  são desenhadas pelo block entity, e não pelo modelo do bloco (o desenho é o mesmo); por isso o som da quebra é o do
  bloco do meio, que vem junto com as lascas. A tabela de saque fica vazia: o que cai sai do código, como no IE.
- Provas: `FeedthroughGameTest` (6: a energia do gerador atravessa a parede e enche a BatBox; não forma com laje, baú
  ou nada no meio, com conector de outra tensão ou relé do outro lado, com os dois já ligados ou ligados ao mesmo relé;
  o rolo prende nos lados e não no meio, um fio por ponto da categoria certa, e as formas; quebrar um lado devolve o
  outro com o fio e a pedra, e o fio do lado quebrado cai como rolo; quebrar o meio dá pedregulho e derruba os
  conectores; a redstone atravessa e acende a saída do outro lado). Livro: capítulo «Isolador de Passagem» com a
  estrutura. Fotos no cliente: a parede com os quatro isoladores e um close.
- Junto (do gerador, que só rodou agora): o isolador entra em `c:relocation_not_supported` e no rótulo do martelo,
  como no IE.

### Fatia 7ag — carrinhos de carga ✅

- **Quatro carrinhos** (`IEMinecartEntity` e filhos): com caixote de madeira, com caixote reforçado, com barril de
  madeira e com barril de metal. Receita de bancada: o bloco em cima de um carrinho de mina. O item põe o carrinho no
  trilho, e o distribuidor também (o comportamento de carrinho do jogo, como o IE registra).
- **Caixote**: 27 pilhas e a tela do caixote; caixa de shulker não entra. Funis e o trilho detector o veem como um
  baú (no IE, pelas capacidades do NeoForge). O do caixote reforçado não sente explosão.
- **Barril**: um barril inteiro (12 baldes); o balde ou outro recipiente enche e esvazia como no bloco, com as recusas
  do de madeira (gás, quente demais). No trilho detector, o comparador lê o quanto está cheio (o gancho do NeoForge que o
  IE usa vira um mixin no trilho).
- **Quebrado**, o carrinho vira um item só, com o conteúdo (o caixote) ou o fluido (o barril) dentro, e o nome; nada se
  espalha. Posto de volta, o carrinho recebe o que o item leva.
- O nome escrito na tela do carrinho com caixote não fica, como no IE (lá ele vai para o caixote de dentro, que ninguém
  vê).
- Diferenças: o carrinho com caixote é um carrinho com baú do jogo (recipiente dele mesmo, e não um caixote guardado
  dentro), por isso freia um pouco menos cheio, como o com baú, e o `/kill` espalha o conteúdo em vez de sumir com
  ele. O barril do carrinho não fala com canos (o Fabric não tem fluido em entidade).
- Provas: `StorageMinecartGameTest` (6: o item leva a carga ao carrinho e, quebrado, volta a levá-la sem nada solto; o
  funil enche o do caixote e a caixa de shulker fica no funil; a explosão desfaz o do caixote comum, que cai com os
  diamantes, e não arranha o do reforçado; o balde enche o do barril, o de madeira recusa lava, o de metal não, e o
  fluido vai no item; no trilho detector, 6 de 12 baldes dão 7 no comparador; o distribuidor põe no trilho o carrinho
  com a lava do item). Livro: capítulo «Carrinhos de Carga» com as quatro receitas. Fotos no cliente: os quatro
  carrinhos no trilho e a tela do caixote no carrinho.

### Fatia 7ah — mesa giratória ✅

- **Bloco** (`TurntableBlock`/`TurntableBlockEntity`): seis frentes. Posta, a frente olha para onde o jogador olha
  (`PISTON_LIKE`); agachado, ao contrário. Receita de bancada do IE (componente de ferro, rolo de cobre, engenharia
  básica e pó de redstone).
- **Giro**: cada um dos quatro lados em volta do eixo tem o seu (90°, 180° ou -90°; de fábrica, 90°). Quando um lado passa a
  receber redstone, o bloco encostado na frente gira o tanto daquele lado, sempre em volta do eixo vertical (o
  `Rotation` do jogo), mesmo com a mesa deitada, como no IE. Só a subida do sinal conta. O baú duplo não gira; o bloco
  que, girado, ficaria sem apoio (e sumiria) volta atrás, e os vizinhos se ajeitam ao bloco girado
  (`RotationUtil.rotateBlock`).
- **Martelo**: em pé, vira a mesa em volta do eixo da face clicada (num sentido pelas faces positivas, no outro pelas
  negativas), e os giros dos lados mudam de lugar com ela (`verticalTransitionRotationMap`). Agachado, num lado em
  volta do eixo, troca o giro daquele lado; pela frente e por trás, nada. O clique agachado vai pelo evento de uso
  (agachado com item na mão, o jogo não pergunta ao bloco; no IE, o martelo pula essa regra pelo NeoForge).
- **Setas na mira** (`drawCircularRotationArrows`): com o martelo na mão, olhando para um lado em volta do eixo, duas
  setas laranja com contorno escuro rodam sobre a face, no sentido do giro daquele lado; em meia volta, setas longas.
- Diferença: o 26.4 não diz de que vizinho veio o aviso, então a mesa confere os quatro lados a cada aviso (o IE confere
  só o lado que mudou); dá no mesmo.
- Provas: `TurntableGameTest` (5: o sinal pelo leste gira o degrau 90°, sinal parado e descida não giram, a segunda
  subida gira de novo; o martelo agachado passa o lado de 90° a 180° (meia volta), a -90° e de volta, sem tocar nos
  outros lados nem pela frente; em pé, pelo leste a mesa vai de cima para o norte, e pelo oeste volta, levando o giro de
  cada lado; o baú duplo fica e a tocha de parede que cairia volta atrás; os giros se guardam ao salvar, e posta olhando
  para baixo a frente vai para baixo, agachado para cima). Livro: capítulo «Mesa Giratória» com a receita. Fotos no
  cliente: as duas mesas (uma girou o degrau) e as setas de meia volta com o martelo na mão.

### Fatia 7ai — roteador de itens ✅

- **Bloco** (`SorterBlock`/`SorterBlockEntity`): o «Item Router» do IE (id `sorter`), um cubo de madeira com uma cor
  por lado. Receita de bancada do IE (componente de ferro, engenharia básica, esteira).
- **Roteamento** (`routeItem`): o item que entra por um lado sai pelos lados cujo filtro o aceita, sorteados; se nenhum
  lado com filtro o aceita, pelos lados sem filtro; se não há para onde ir, a entrada é recusada. Nunca sai pelo lado de
  entrada. Puxado por um lado (`pullItem`), o roteador tira dos vizinhos dos outros lados o que passa pelos filtros dos
  dois lados (`concatFilters`). Os roteadores em cadeia passam adiante, e a marca dos roteadores em uso impede que um
  devolva ao outro sem fim (`routed`). Tudo pela API de transferência do Fabric: funis, canos e esteiras falam com ele.
- **Filtros**: oito casas por lado, que só guardam cópias (clicar com o item copia; com a mão vazia, limpa). Cada lado
  tem três botões: **rótulo** (a casa casa por um rótulo do item, escolhido rolando o mouse sobre ela; os `c:` primeiro,
  e no fim o «mod que trouxe o item»), **desgaste** (ignora o desgaste) e **componentes** (exige os mesmos componentes,
  fora o desgaste). Trocar o item de uma casa esquece o rótulo dela.
- **Item**: quebrado, o roteador leva os filtros no item (componente `sorter_filter`, o `IBlockEntityDrop` do IE) e
  os devolve ao ser posto; sem filtros, sai limpo.
- **Tela** (176×244): os seis lados em duas linhas de três, com a inicial do lado no meio da cruz e os botões em cima. Com
  o filtro por rótulo ligado, a dica da casa lista os rótulos do item, com uma seta no escolhido. O título fica por cima
  dos botões do primeiro lado, como no IE (que o desenha no canto de sempre).
- Diferenças: a configuração de cada lado e o rótulo de cada casa viajam para a tela como números (o rótulo é a posição
  dele na lista do item, que o cliente monta igual), em vez dos pacotes genéricos do IE; a rolagem e os botões vão como
  cliques de botão de menu. As iniciais dos lados em português são B, C, N, S, O e L (Baixo, Cima, Norte, Sul, Oeste,
  Leste). A ordem do sorteio entre os lados pode sair diferente entre a simulação e a entrega de verdade, como no IE.
- Provas: `SorterGameTest` (8: sem filtro vai para os lados livres e nunca volta pela entrada; o lado com filtro leva o
  que casa e recusa o resto; sem lado que aceite, a entrada é recusada; o filtro por rótulo (troncos) deixa passar a
  bétula pelo carvalho, e o do mod deixa passar tudo do jogo, e trocar o item esquece o rótulo; o desgaste conta, a não
  ser que o lado o ignore; puxado por baixo tira do baú do norte, respeitando o filtro, e um funil de verdade puxa por
  ele; dois roteadores passam adiante e, sem saída, nada entra; os filtros vão no item e voltam, e se guardam ao salvar).
  Livro: capítulo «Roteador de Itens» com a receita. Fotos no cliente: o roteador com funil e baús, e a tela com filtros.

### Fatia 7aj — roteador de fluidos ✅

- **Bloco** (`FluidSorterBlock`/`FluidSorterBlockEntity`): o «Fluid Router» do IE (id `fluid_sorter`). Receita de bancada do
  IE (componente de ferro, engenharia básica, cano de fluido).
- **Roteamento** (`routeFluid`): só entrega, nada se tira dele. O fluido que entra por um lado vai, sorteado, para os
  lados cujo filtro casa com ele; sem nenhum, para os lados sem filtro; sem caminho, nada entra. Nunca volta pelo lado
  de entrada, e a marca dos roteadores em uso impede que dois se devolvam sem fim (`usedRouters`). Lados em pedaços não
  carregados ficam de fora. A pressão da bomba atravessa o roteador como atravessa os canos (é a mesma entrega).
- **Filtros**: oito por lado. Na tela, clicar numa casa com um balde (ou qualquer recipiente de fluido) põe o fluido dele
  no filtro; com outra coisa ou a mão vazia, limpa; o balde fica na mão. Um botão por lado: comparar também os
  componentes do fluido (de fábrica, compara). Os filtros vão no item quebrado (componente `fluid_sorter_filter`).
- **Tela**: o fundo do roteador de itens, com o fluido pintado em cada casa (a dica mostra o nome) e o botão dos
  componentes em cima de cada lado.
- Diferença: o fluido de cada casa viaja para a tela como o número dele no registro (sem os componentes, que a tela não
  mostra), e o clique na casa vai como clique de botão de menu: o servidor lê o fluido do que o jogador segura, em vez de
  receber o fluido do cliente.
- Provas: `FluidSorterGameTest` (7: sem filtro vai para um caldeirão livre e não volta; o filtro de lava leva a lava e
  recusa a água, que vai para o lado livre; sem caminho, nada entra; a água com nome não casa com a comum enquanto o lado
  compara os componentes, e casa quando não compara; na tela, o balde de lava põe lava e a pedra limpa, e o botão troca
  só o lado dele; dois roteadores passam adiante e, sem saída, nada entra; os filtros vão no item e voltam, e se guardam
  ao salvar). Livro: capítulo «Roteador de Fluidos» com a receita. Fotos no cliente: o roteador com os caldeirões e a
  tela com água, lava e creosoto.
### Fatia 7ak — loteador de itens ✅

- **Bloco** (`ItemBatcherBlock`/`ItemBatcherBlockEntity`): o «Item Batcher» do IE (id `item_batcher`). Receita de bancada
  do IE (componente de ferro, engenharia básica, componente eletrônico). Seis frentes, posto olhando para onde o jogador
  olha (agachado, ao contrário); o martelo o vira em volta do eixo da face clicada e, agachado, no outro sentido (o
  agachado vai pelo evento de uso, como na mesa giratória).
- **Filtros e espera**: nove filtros que guardam só cópias, com quantidade (o esquerdo copia a pilha da mão e soma se
  for a mesma coisa; o direito, uma unidade; a mão vazia ou o botão do meio limpam). Debaixo de cada filtro, uma casa de
  espera que, por trás, só aceita o item do filtro (mesmo item; das ferramentas, o mesmo desgaste, como o
  `isSameIgnoreDurability` do IE faz apesar do nome). Pela frente nada entra, e nada se tira por cano ou funil.
- **Entrega** (`tickServer`): a cada oito batidas, sem sinal de redstone, manda pela frente. No modo «em lote» (de
  fábrica), só quando todos os filtros estão cheios, e então um lote de cada; no «individual», cada filtro cheio manda o
  seu. Se a saída aceita só parte, o resto continua esperando.
- **Cores de redstone**: uma caixinha de cor debaixo de cada casa de espera (o clique passa à cor seguinte). Os conectores
  de interface de redstone presos ao loteador recebem sinal 15 em cada cor cujas casas com filtro estão todas cheias.
- **Tela**: a do IE, 176×199, com «Filtro» e «Espera» sobre as linhas, as caixinhas de cor e o botão do modo com a dica.
- Quebrado, solta o que esperava (o `drop_inv` do IE); os filtros, que são cópias, somem.
- Diferença: o modo e as cores vão à tela como dados do menu, e os cliques nos botões como clique de botão de menu.
- Provas: `ItemBatcherGameTest` (8: por trás só entra o que tem filtro, pela frente nada, e nada se tira; no modo em lote
  o ferro espera o ouro e então sai um lote de cada; no individual o ferro sai sozinho; a redstone para e, tirada, sai um
  por vez; as cores acendem quando todas as casas delas estão cheias; na tela o filtro copia, soma e limpa, e os botões
  trocam o modo e a cor; o martelo vira, agachado no outro sentido; salvo guarda tudo e, quebrado, solta só a espera).
  Livro: capítulo «Loteador de Itens» com a receita. Fotos no cliente: o loteador entre o funil e o baú, e a tela com os
  filtros, a espera e as cores.
- Livro (todas as abas): o texto colorido (§2) que quebrava de linha seguia colorido até o fim da linha de baixo, porque o
  `font.split` do jogo recomeça a linha com a cor como base e o §r volta a ela. Os códigos agora viram estilo antes de
  quebrar as linhas (`GuideChapterScreen.styled`).
### Fatia 7al — calhas ✅

- **Blocos** (`ChuteBlock`): as 20 calhas de chapa do IE — de ferro, aço, alumínio e cobre e as 16 coloridas (ids
  `chute_<metal>` e `chute_<cor>`, como as chapas do Nexus). Receitas do IE: seis chapas dão 12 calhas, e oito calhas
  quaisquer em volta de um corante dão 8 da cor.
- **Malha**: a do IE (`chute.obj.ie`) em partes — os cantos, as quatro paredes e o canto inclinado —, num estado de vários
  pedaços; o item usa a malha `chute_inv`. As partes são as mesmas para todas; cada calha só troca a textura da chapa.
- **Paredes**: cada lado fica fechado, menos onde entra uma esteira (plana ou descendo, virada para a calha), uma calha de
  canto virada para ela ou, um abaixo, uma esteira subindo na direção dela (`isInwardConveyor`). A colisão é a do IE:
  as paredes fechadas, um pilar onde duas abertas se encontram e, no canto, o fundo.
- **Queda**: itens e bichos caem pelo meio. No fundo, o item entra no inventário de baixo (só bloco com entidade, como no
  IE); dentro da calha ninguém o apanha (`setPickUpDelay(10)`) e ele não some. Canos, funis e esteiras põem itens nela,
  que viram item parado no meio e caem.
- **Canto** (martelo agachado): manda tudo para a frente — item e bicho pequeno são lançados; bicho grande é levado ao
  bloco da frente, se couber, e volta se entalar (e por um minuto a calha não tenta de novo). Cada batida toca o som da
  calha (os quatro do IE), uma vez por segundo por calha. O martelo sem agachar gira a calha; pela face de baixo, ao
  contrário. Aceita água.
- Diferenças: sem entidade de bloco — o canto e as paredes ficam no estado, como na esteira, e a esteira avisa as calhas
  ao lado e um acima quando muda. O que o IE guarda nos dados do bicho (a última batida, o entalo) fica num mapa na
  memória, que se perde ao sair do jogo. Sem a conquista «Atalho desconfortável» (o Nexus não tem as conquistas do IE).
  As esteiras do Nexus não têm tampa, então a calha nunca põe itens numa esteira embaixo.
- Provas: `ChuteGameTest` (7: o item cai por duas calhas até o baú e não pode ser apanhado; o funil põe na calha e o
  cobre chega ao baú; o canto manda o ouro para o baú do lado; as paredes se abrem para a esteira que entra, a rampa de
  um abaixo e o canto, e voltam quando eles saem; a colisão é só das paredes, e o canto tem fundo e a frente aberta; o
  martelo gira, por baixo ao contrário, e agachado faz canto; o canto lança a galinha). Livro: capítulo «Calhas» com as
  receitas. Foto no cliente: a torre com o funil, a de cobre aberta para a esteira, o canto e as coloridas.
### Fatia 7am — escotilha de itens ✅

- **Bloco** (`HatchBlock`): o «Item Hatch» do IE (id `item_hatch`; no IE é `hatch`). Receita do IE: duas varas e duas
  placas de ferro. Uma plaquinha presa na face clicada de um bloco, com a forma do IE, e aceita água.
- **Uso**: com a mão vazia, o clique tira a primeira pilha (até 64) do inventário em que ela está presa e a põe na mão —
  baú, caixote, silo ou qualquer bloco que dê itens por aquele lado. Com algo na mão, não faz nada.
- Provas: `HatchGameTest` (3: com a mão vazia vem a pilha de ferro inteira e, no clique seguinte, a de ouro; com um
  graveto na mão o baú fica como está; posta num baú, fica presa na face clicada). Livro: capítulo «Escotilha de Itens»
  com a receita, depois dos caixotes. Foto no cliente: a escotilha num baú, e as calhas vistas de cima.
### Fatia 7an — válvula de cano ✅

- **Bloco** (`PipeValveBlock`): a «Pipe Valve» do IE, com a receita dele (cano, componente de ferro, vara de ferro e
  redstone). Posta, a seta aponta para dentro da face clicada (`SIDE_CLICKED_INVERTED`); forma e malha do IE.
- **Fluxo**: o fluido só entra por trás e vai direto ao que está na frente; pela frente só se tira, e vem do que está
  atrás. Com sinal de redstone nada passa. Nos outros lados ela não tem cano. Para a rede de canos é uma saída que
  sempre aceita pressão (`canOutputPressurized` devolve verdadeiro), então o cano entrega e tira até 1000 mB por vez
  dela; a pressão que o fluido já traz passa adiante (`stripPressureTag` falso no IE).
- **Ligações**: o lado fora do eixo do cano mostra a peça de ligação quando o vizinho é fonte de sinal (alavanca,
  conector, bloco de redstone); alavancas e tochas se prendem nela como num bloco inteiro.
- **Desvios**: sem entidade de bloco — no IE ela tem uma, mas não guarda nada. A guarda contra laço (`inUse`) é por
  posição, numa `ThreadLocal`. Na 26.4 o vizinho que mudou não vem na chamada, então a cada mudança ela refaz as
  quatro ligações em vez de só a do lado que mudou (o resultado é o mesmo).
- Provas: `PipeValveGameTest` (5: passa no sentido da seta; contra a seta não passa nada; a redstone fecha e, tirada,
  a água volta a passar; a alavanca ao lado mostra a ligação e a frente não; posta, a seta aponta para dentro da face
  clicada). Livro: capítulo «Válvula de Cano» depois dos canos de fluido. Foto no cliente: a válvula entre dois canos,
  com a alavanca.
### Fatia 7ao — cortina de tiras ✅

- **Bloco** (`StripCurtainBlock` e `StripCurtainBlockEntity`): a «Strip Curtain» do IE, com a receita dele (três varas
  de metal e seis tecidos de cânhamo dão três). Posta, fica virada para onde o jogador olha; clicando a face de baixo de
  um bloco, fica presa no teto, com as tiras no meio do bloco. Presa na parede, a barra fica no pé do bloco e as tiras
  pendem para o bloco de baixo, rente à parede. Só a barra é dura: itens e bichos passam pelas tiras. Lã, queima,
  dureza 0,8, deixa a luz passar; cai com o martelo de engenheiro (a etiqueta do IE).
- **Sinal**: a cada 4 tiques (com a fase pela posição, `(x ^ z) & 3`), olha quem está na caixa das tiras (a barra
  esticada 13 pixels para baixo). Presa na parede, alguém ali liga o sinal 15; ninguém, desliga. Presa no teto, o
  sinal liga no encontro (`entityInside`) e desliga no tique. O sinal fraco sai para todos os lados menos para cima;
  com a chave de fenda o sinal forte liga e vai só para o bloco onde a barra está presa.
- **Cor**: guarda uma cor qualquer, como a armadura de couro (`Color4` no IE; aqui o componente `dyed_color`). A
  receita `immersiveengineering:rgb` virou a `crafting_dye` da 26.4 (o gerador converte; a do protetor de ouvido fica de
  fora porque o item ainda não existe). Posta, a cortina pega a cor do item; quebrada, devolve a cortina na mesma cor.
  As tiras são tingidas na faixa 1 do modelo, no bloco (pela entidade de bloco) e no item.
- **Desvios**: (1) presa no teto, o IE nunca dá sinal forte ao bloco de cima — o sinal forte é o fraco daquele lado, e
  o fraco para cima é zero; ficou igual. (2) A dica «Colour: #…» do IE não foi portada; o item mostra a dica de tingido
  do jogo.
- Provas: `StripCurtainGameTest` (5: presa na parede, o suporte de armadura nas tiras liga o sinal, o vizinho recebe,
  para cima não sai, e sem ninguém apaga; longe da parede as tiras não veem o suporte; a chave de fenda liga o sinal
  forte só para a parede; presa no teto, a galinha nas tiras liga o sinal e só a barra é dura; tingida de vermelho,
  posta no teto e quebrada, a cor vai e volta). Livro: capítulo «Cortina de Tiras» depois das esteiras. Foto no
  cliente: parede com dois buracos de esteira tapados (branca e vermelha) e uma fila tingida presa numa viga.
### Fatia 7ap — estação de carga ✅

- **Bloco** (`ChargingStationBlock`, `ChargingStationBlockEntity` e `ChargingStationRenderer`): a «Charging Station»
  do IE, com a receita dele (vidro, placa de ferro, três válvulas eletrônicas, madeira tratada e uma bobina de baixa
  tensão). Posta, a frente com as válvulas vira para quem põe; forma do IE (estreita no eixo da frente).
- **Energia**: 32.000 Flux guardados, entrando só por baixo ou por trás, na tensão baixa (220 MV). A cada tique põe no
  item até `max(média do que entra, 256 Flux)` (`charger_consumption`), limitado pelo item; a média é a do
  `AveragingEnergyStorage` (metade de peso para o tique novo). Esvaziou, para de carregar até guardar 95% de novo.
  Contas do Nexus: 1 Flux = 100 CW·tique.
- **Item**: um só, e só o que aceita energia (`EnergyItem` do Craft Energy que carrega). O clique com um item carregável
  troca o da mão pelo de dentro; com outra coisa, ou a mão vazia, o de dentro cai junto do jogador. Funis e canos põem
  e tiram por qualquer lado (`IEInventoryHandler`). Quebrada, a estação solta o item.
- **Sinais**: as três válvulas da frente soltam faíscas na cor da carga (do vermelho ao verde), uma depois da outra a
  cada 12 tiques, ou as três com o item cheio; o comparador lê `15 × fração de carga` a cada 32 tiques (fase pela
  posição).
- **Desenho**: a malha do IE vem em duas (metal e vidro, `neoforge:composite`); aqui vão num modelo só, o vidro com a
  textura translúcida. O topo em rampa e as tampinhas das válvulas (levemente tortas na malha do IE) não cabem no modelo
  de bloco da 26.4: o renderizador desenha essas faces lendo a mesma malha (`ObjMesh.sloped()`). O item dentro é
  desenhado como no IE.
- **Desvio**: tensão baixa fixa — itens de tensão maior que 220 MV não carregam nela (o IE não tem tensões).
- Provas: `ChargingStationGameTest` (5: cheia, carrega a bateria de 256 em 256 Flux sem perder energia; esvaziou, só
  volta com 95%; o clique troca e devolve; o comparador lê 7 com a bateria pela metade; por funil só entra o que carrega,
  um de cada vez, e a energia só entra por baixo e por trás). Livro: capítulo «Estação de Carga» depois dos conectores.
  Foto no cliente: duas estações, uma com uma bateria pela metade carregando.
### Fatia 7aq — eletroímã ✅

- **Bloco** (`ElectromagnetBlock` e `ElectromagnetBlockEntity`): o «Electromagnet» do IE, com a receita dele (vareta de
  aço, componente eletrônico, rolo de fio de cobre e lingote de ferro) e o modelo dele (cubo com topo, lado e fundo; a
  face de cima vira a frente). Virado para qualquer lado, de frente para quem põe (`PISTON_INVERTED`).
- **Energia**: 32.000 Flux guardados, entrando por todos os lados menos a frente, na tensão baixa (1 Flux = 100 CW·tique).
  Ligado, gasta 32 Flux por tique (`extractEnergy(32)`): com menos de 32 guardados leva o resto e não puxa, como no IE.
- **Controle**: funciona sem sinal de redstone; com sinal, desliga e nem gasta. Agachado, a chave de fenda inverte isso
  (`chat...rs_control`); de pé a chave não faz nada, mas fica com o clique, como no IE.
- **Atração** (`performMagnetAttraction`): os itens soltos numa caixa de 13 de largura, 13 de altura e 6 de fundo à
  frente vão para a casa da frente, 0,2 da distância por tique. Só a parte positiva da distância é limitada a 1 bloco,
  como no IE: do lado negativo dos eixos o item vem mais depressa. O primeiro puxão toca o zumbido (`electromagnet`,
  som do IE) e marca o item com a posição do ímã; marcado, ele não atende outro ímã. O item que chega a um bloco da
  fonte descansa 40 tiques; item com espera para ser apanhado fica onde está.
- **Marcas**: `magnet_source` e `magnet_last_pulled` iam nos dados persistentes da entidade (NeoForge); aqui são
  anexos da Fabric (`AttachmentRegistry.createPersistent`), salvos com o item.
- **Desvio**: a marca `PreventRemoteMovement` (convenção do NeoForge para outros mods protegerem itens) não existe na
  Fabric e não é lida.
- Provas: `ElectromagnetGameTest` (6: puxa e marca, gastando de 32 em 32; o sinal desliga e a chave inverte; com 20 Flux
  perde tudo e não puxa; ignora item de outro ímã e item com espera; descansa 40 tiques depois de chegar; a energia não
  entra pela frente e a chave só inverte agachado). O ímã fica no meio da arena de 8 virado para o sul: a caixa dele
  passa só 2,5 blocos para os lados, e as arenas vizinhas ficam a 5 — não puxa os itens das outras provas.
  Livro: capítulo «Eletroímã» depois da estação de carga. Foto no cliente: o ímã num chão próprio, juntando seis itens.
### Fatia 7ar — sirene de alerta ✅

- **Bloco** (`SirenBlock` e `SirenBlockEntity`): a «Warning Siren» do IE, com a receita dele (conector de redstone,
  componente de ferro e duas placas de ferro) e a forma dele (`BASE_SHAPE` com a haste ou o suporte, girada como no
  `ShapeUtils.transformAABB`). A frente vai para onde o jogador olhava (`PISTON_LIKE_NO_DOWN`): olhando para baixo, fica
  de pé; senão, presa na parede que ele olhava.
- **Rede**: é um ponto de fio de redstone (só fio de redstone, quantos forem, preso em `(0,5; 0,875; 0,5)`) que ouve um
  canal (de fábrica o branco). Com sinal no canal, liga. Como no IE, trocar o canal pela tela não refaz a conta: a
  sirene segue como estava até a rede mudar. Quebrada, os fios caem como rolos; o alicate tira os fios.
- **Ligada**: toca o som escolhido a cada 160 tiques (volume 4) e, a cada 80, faz como o sino da vila num raio de 48
  blocos: grava `HEARD_BELL_TIME` no cérebro de cada ser vivo (os aldeões correm para casa) e põe 80 tiques de brilho
  nos saqueadores (`#raiders`). Os sons são os do IE: sirene, buzina e cigarra (`siren`, `klaxon`, `buzzer`).
- **Tela da chave de fenda** (`SirenScreen`): os 16 canais à esquerda e a caixa de escolha do som (`GuiSelectBox`) à
  direita; a tela muda o bloco do cliente na hora e manda o mesmo ao servidor (`RedstoneConfigPayload`, que só vale de
  perto). Com a chave na mão, olhar a sirene mostra o canal.
- **Desenho**: a malha do IE em partes (`SirenCallbacks`): de pé, corpo, base e corneta de cima; na parede, corpo e
  suporte. Cada jeito vira um modelo com as faces retas; as bocas das cornetas (inclinadas) e a escora diagonal do
  suporte (reta, mas torta no plano) não cabem no modelo de bloco da 26.4 e vão pelo renderizador
  (`SirenRenderer`, `ObjMesh.sloped()` com o mesmo critério do gerador).
- **Item**: o modelo de pé com as faces inclinadas por cima (`ObjSlopedItemRenderer`, um `minecraft:special` dentro
  de um `minecraft:composite`, na mesma pose do modelo). A estação de carga ganhou o mesmo: o item agora tem o telhado.
- Provas: `SirenGameTest` (5: o sinal pelo fio liga e desliga; só ouve o canal dela e espera a rede mudar depois de
  trocar; a tela muda o som e o canal, com som fora da lista voltando à sirene; ligada, o aldeão ouve e o saqueador
  brilha; só aceita fio de redstone). Livro: capítulo «Sirene de Alerta» depois dos fios de redstone. Fotos no cliente:
  as duas sirenes de perto e a tela com a caixa do som aberta.
### Fatia 7as — lanterna elétrica ✅

- **Bloco** (`ElectricLanternBlock` e `ElectricLanternBlockEntity`): a «Powered Lantern» do IE, com a receita dele
  (placa de ferro, lâmpada incandescente, dois painéis de vidro e fio de cobre) e a forma dele (o miolo de 10 pixels,
  de cima a baixo). Posta, fica virada para baixo (`FIXED_DOWN`) e não precisa de apoio; aceita água. O martelo a vira
  de cabeça para baixo e os fios refazem a curva (`WireNetwork.reattach`); o cortador tira os fios.
- **Rede**: é um ponto de fio BT que aceita quantos fios de cobre (desencapado ou isolado) couberem; a energia passa
  por ela para os outros fios (um `WireNode` como o do relé) e, do mesmo ponto, sai a entrada da lanterna
  (`internalLinks`), que pede até encher 10 Flux a 220 MV. O fio prende na ponta de baixo (ou de cima, virada), um quarto
  de bloco para o lado de onde vem, como no `getConnectionOffset` do IE.
- **Acesa**: gasta 1 Flux por tique (`lantern_energyDraw`); enquanto tem, fica acesa com luz 15. Sem energia, apaga.
- **Monstros** (`SpawnInterdiction`, do `SpawnInterdictionHandler` do IE): acesa, nenhum monstro (`MobCategory.MONSTER`)
  nasce a 32 blocos dela. A lista guarda as lanternas carregadas (`BLOCK_ENTITY_LOAD`/`UNLOAD`, sem consultar o mundo
  no carregamento) e o `NaturalSpawnerMixin` recusa a posição no nascimento natural. O holofote vai usar o mesmo.
- **Desvio**: o IE barra o monstro no `FinalizeSpawnEvent` do NeoForge, que também vale para patrulhas e fantasmas;
  aqui só o nascimento natural (`NaturalSpawner`), que é o caso do escuro. Gerador de monstros e ovo valem nos dois.
- **Desenho**: a malha do IE com a textura apagada ou acesa, de cabeça para baixo quando virada (x 180, como os estados
  do IE). Os chanfros do topo e as barras tortas da gaiola vão pelo renderizador (`ElectricLanternRenderer`); o item é
  a apagada com essas faces por cima (`ObjSlopedItemRenderer`).
- Provas: `ElectricLanternGameTest` (5: o gerador acende duas lanternas em fila, a segunda pela energia que passa pela
  primeira; gasta 1 Flux por tique, guarda só 10 e apaga sem energia; acesa, barra o zumbi a 28 blocos, não o porco, e
  não a 120; o martelo vira e o fio passa a prender em cima, o cortador tira; só fio BT). Livro: capítulo «Iluminação
  de Engenharia» depois dos conectores, com a lanterna, a luminária de gaiola e a lanterna elétrica. Foto no cliente:
  as duas lanternas acesas pelo gerador, a de pé e a virada.
### Fatia 7at — holofote ✅

- **Bloco** (`FloodlightBlock` e `FloodlightBlockEntity`): o «Floodlight» do IE, com a receita dele (placas de prata,
  lingotes de ferro, painéis de vidro, lâmpada incandescente e componente de ferro) e a forma dele (cheio no eixo do pé,
  um pixel a menos nos outros). Preso na face clicada (`SIDE_CLICKED`); o facho sai para onde o jogador olhava e, se
  isso dá na parede, para cima ou para baixo conforme ele olhava (`onDirectionalPlacement`). Não precisa de apoio.
- **Energia e redstone**: ponto de fio BT como a lanterna elétrica (a energia passa, a entrada pede até 80 Flux).
  Só acende com sinal de redstone (a chave de fenda inverte, com o aviso do IE) e com dez tiques de energia guardados;
  aceso, gasta 5 Flux por tique. Apagado, espera 20 tiques para acender de novo (`switchCooldown`).
- **Facho**: os 13 raios do IE, girados pela mesma conta (a `Matrix4` do IE multiplica pela direita, como a
  `Matrix4d` da JOML). Cada raio vai até o primeiro bloco no caminho (`Raytracer.first`, porte do `Raytracer` e do
  `rayTraceForFirst` do IE, com as três filtragens olhando a coordenada x como lá) ou 32 blocos, e marca uma luz a cada
  três casas vazias. As luzes (`FakeLightBlock`: ar com luz 15, que some sob um bloco posto e barra monstros a 32
  blocos) são postas e tiradas aos poucos, de 16 a 32 a cada 8 tiques, e refeitas a cada 512 tiques. Quebrado, o
  holofote tira as suas na hora.
- **Martelo**: na face do eixo do pé gira a cabeça em volta dele (`turnY`); nas outras, inclina de -11,25° a 191,25°
  (`turnX`); agachado, para o outro lado; passos de 11,25°. Aceso, um giro a cada 20 tiques, e o facho se refaz.
- **Desenho**: a cabeça gira, então o bloco inteiro vem do renderizador (`FloodlightRenderer`), com as contas do
  `FloodlightCallbacks` do IE (o pé virado para a face presa, o eixo girando e a cabeça também inclinada; guinada ×
  rolagem × arfagem como o `degreeToQuaterion`). O vidro vai translúcido. O item é a malha inteira, centrada na origem
  como o item do IE (`ObjSlopedItemRenderer` com `all` e `translucent`).
- **Desvios**: (1) o IE põe a luz falsa sem olhar a casa de novo e apaga um bloco posto ali entre a conta e a vez dela;
  aqui só põe se a casa ainda estiver vazia. (2) O IE grava a energia como `energyStorage` e lê `energy`, e o holofote
  volta vazio do disco; aqui lê o que gravou. (3) O controle por computador do IE não existe aqui.
- Provas: `FloodlightGameTest` (5: só acende com redstone e dez tiques de energia, gasta 5 por tique e espera 20 depois
  de apagar; aceso, põe as luzes pelo facho, apagado tira, quebrado some com elas; o martelo gira, inclina, para nos
  limites, volta agachado e espera aceso, e a chave de fenda inverte; aponta para onde o jogador olhava, os raios vão
  para lá e só aceita fio BT; a luz falsa é ar que brilha e barra monstros). Nas provas o facho aponta para cima e a
  tampa de barreira da arena segura os raios. Livro: o holofote entra na «Iluminação de Engenharia». Foto no cliente: o
  holofote aceso, ligado pela lanterna virada, com a cabeça inclinada e girada.
### Fatia 7au — arame farpado ✅

- **Bloco** (`RazorWireBlock` e `RazorWireBlockEntity`): o «Razor Wire» do IE, com o nome do pt-BR do próprio IE e a
  receita dele (fio de aço, placa de aço e cerca de madeira tratada; dá três). Virado para onde o jogador olhava; o rolo
  corre na transversal. Seleção do bloco inteiro.
- **Postes** (`renderWall`, `isOnGround`, `isStacked`): no chão (ou empilhado sobre um arame no chão), cada ponta da
  fileira cujo vizinho não é arame nem tem a face cheia ganha um poste de madeira de 3 pixels, que bloqueia; o resto se
  atravessa. Tudo lido dos vizinhos na hora, como no IE (a forma é dinâmica).
- **Corte**: quem está dentro anda a um quinto na horizontal e leva 1,5 de corte (1 com botas ou calças, 0,5 com as
  duas; a armadura ainda conta). O golpe, sem direção, ainda dá o empurrão para um lado qualquer do vanilla, como no IE.
- **Só o cortador tira**: sem ele o bloco não sai, e cada tique de tentativa tem uma chance em quatro de cortar o
  jogador (`digSpeedEvent`); com ele sai com força 6, como ferramenta certa (`WirecutterItem`). O cortador no botão
  direito tira os fios presos, como nos conectores; o martelo gira o rolo um quarto de volta (agachado, ou na face de
  baixo, para o outro lado).
- **Choque**: ponto de fio BT, quantos fios forem; a energia passa. Energizado, pede 64 Flux por tique e não guarda
  nada: cada tique com energia dá 2 de choque (atravessa a armadura) em tudo que está vivo no arame e, a cada 8 Flux,
  num arame a mais da fileira para cada lado. O fio prende no alto do poste, no alto do rolo (vindo de cima) ou embaixo,
  na beirada (`getConnectionOffset`).
- **Desenho**: os postes e as voltas da beirada dependem dos vizinhos (`RazorWireCallbacks`), então o bloco inteiro vem
  do renderizador (`RazorWireRenderer`), com os grupos da malha do IE escolhidos pela mesma regra e girados como o
  estado do IE. O item é a malha inteira, como o item do IE.
- **Desvios**: (1) o martelo refaz a curva dos fios presos (no IE ela fica onde estava até recarregar). (2) A etiqueta
  `minecraft:bypasses_armor` ganhou também o `wire_shock`, que já estava nela no IE e tinha ficado de fora na fatia do
  fio desencapado. (3) A força do cortador entra pelas contas do jogador (pressa, água, ar), sem a eficiência, que o
  cortador não tem.
- Provas: `RazorWireGameTest` (6: anda a um quinto e se corta conforme a armadura; postes nas pontas da fileira no chão,
  nada no meio e no ar, empilhado com os dois, nenhum encostado na pedra, virado ao leste; só o cortador tira e o martelo
  gira; o choque pega a fileira a um arame por 8 Flux e atravessa a armadura; o gerador por fio BT isolado dá o choque no
  porco preso; só fio BT e os pontos de prender). Livro: capítulo «Arame Farpado». Foto no cliente: a fileira no chão,
  dois empilhados e um solto no ar.


### Fatia 7av — bobina de Tesla ✅

- **Bloco** (`TeslaCoilBlock` e `TeslaCoilBlockEntity`): a «Tesla Coil» do IE. O id `tesla_coil` já é a bobina do
  Industrial Core, então aqui é `large_tesla_coil`, «Bobina de Tesla Grande» (o livro e as mortes seguem chamando de
  bobina de Tesla). Receita do IE: três placas de alumínio, bobina MT, componente eletrônico avançado, capacitor AT e
  componente de ferro. Duas casas: a base na face clicada e a ponta um bloco adiante, para onde a face aponta (de pé,
  deitada na parede ou de cabeça para baixo); sem lugar para a ponta, não se põe. Quebrar uma leva a outra e dá um item
  só. A ponta tem o miolo de 12 pixels do IE; o pistão não empurra nenhuma das duas (no IE as duas têm entidade). O
  martelo não gira.
- **Energia**: guarda 48.000 Flux e recebe pela base, por qualquer lado; a ponta não tem entrada.
- **Choque**: a cada 32 tiques (a fase sai de `x ^ z`), ligada e com energia, gasta 256 Flux e olha o cubo de 6 blocos
  em volta do centro da base: entre os vivos que tocam nele, um sorteado leva 6 de choque (atravessa a armadura) e fica
  **Atordoado** por 128 tiques, por mais 512 Flux. Sem ninguém, a cada 128 tiques solta uma faísca num bloco por perto
  (a conta do IE, só para o desenho).
- **Redstone e chave de fenda**: desligada sem sinal na base; a chave de fenda (na base ou na ponta) inverte. Agachado,
  a chave alterna o modo fraco (metade da energia e do alcance) — só com a bobina parada; ligada, quem tenta leva o
  circuito primário, dano sem limite.
- **Atordoado** (`SWEffects.stunned`): não faz nada sozinho, como no IE; só não deixa o enderman e o shulker se
  teleportarem (`EndermanMixin`, `ShulkerMixin`, `SpawnInterdiction.teleportBlocked`). O mesmo bloqueio vale perto de
  uma lanterna elétrica ou de um holofote acesos (`onEnderTeleport`), que tinha ficado de fora.
- **Desenho**: a ponta da malha `teslacoil.obj` tem faces em trapézio, que o modelo de bloco não aceita; então o corpo
  inteiro vem do renderizador da base (`TeslaCoilRenderer`), girado como os estados do IE, e os raios por cima: cada um
  em 12 pontos refeitos a cada 2 a 6 quadros, uma linha roxa grossa meio transparente e uma branca fina, por 20 tiques.
  O som `tesla` toca onde o raio sai. O item é a malha inteira, com a pose do item do IE.
- **Desvios**: (1) o id e o nome, pela colisão com o Industrial Core. (2) O pistão: no IE a ponta tem entidade e não se
  move; aqui ela não tem, então o bloco inteiro é imóvel. (3) A roupa de Faraday e as lâmpadas fluorescentes, que a
  bobina afeta no IE, chegam com as ferramentas (fatia 8); o concreto com chumbo, que barra teleportes, com a decoração.
- Provas: `TeslaCoilGameTest` (6: posta pela mão, de pé e na parede, sem lugar não se põe, quebra inteira com um item;
  energia só pela base; no modo fraco o porco a 2 blocos leva o choque, fica atordoado, e o a 4,5 não; no forte alcança
  5 blocos, com o gasto certo; sem redstone parada, a chave de fenda na ponta inverte e, ligada, não troca o modo;
  enderman e shulker atordoados não se teleportam). Livro: capítulo «Bobina de Tesla». Foto no cliente: a bobina de pé
  dando o raio num porco e uma deitada na parede.

### Fatia 7aw — esteiras vertical e de divisão ✅

- **Esteira vertical** (`VerticalConveyorBlock`): a correia fica de pé na face da frente (2 px, que é também a colisão)
  e sobe o que encosta nela: 0,15 por tique para os vivos, 0,115 para o resto, freando a queda; quem não é jogador é
  puxado contra a correia e para o meio. No alto, sem esteira em cima, o empurrão é 2,25 vezes maior: o item entra no
  inventário de cima (pela face de baixo) ou passa por cima da borda e cai na esteira adiante e um acima. Longe da
  correia, empurra como a esteira deitada. Receita do IE: três esteiras e duas varetas de ferro ou aço dão três.
- **O pedaço de baixo** (`renderBottomBelt`): quando outra esteira entra por um lado que não a frente — no nível, ou
  subindo numa rampa de um abaixo —, aparece embaixo uma esteira deitada de 14 px, com os cantos de trás e as paredes
  de sempre (some a do lado que entra); com uma esteira subindo embaixo dela (outra vertical), nunca. No IE isso é lido a
  cada desenho; aqui fica no estado (`bottom`), refeito quando um vizinho muda — inclusive as esteiras um abaixo na
  diagonal (`refreshAbove`) — e quando o bloco é posto sem passar pela mão (estrutura, comando).
- **Esteira de divisão** (`SplitterConveyorBlock` e a entidade dela): o que chega por trás é mandado ora para a
  esquerda, ora para a direita; o lado é escolhido na primeira batida e esquecido perto da saída. Se do outro lado há
  uma esteira entrando na divisora, não alterna. Entupida se a esteira de qualquer lado estiver. Põe no inventário do
  lado escolhido, se ali não houver esteira. Sem paredes. Receita do IE: três esteiras e um lingote de ferro dão três.
- **As duas**: o martelo gira, mas nenhuma vira rampa; canos e funis põem itens nelas como na comum. A calha agora lê
  as direções de transporte do IE (`sigTransportDirections`): a vertical nunca entra numa calha pelo lado, e a
  divisora entra pelo lado para onde manda.
- **Desenho**: a vertical é a esteira comum com as duas paredes girada para ficar de pé (os elementos girados no
  gerador, `standUp`, para o bloco e o item serem o mesmo modelo), textura `vertical`; o pedaço de baixo usa a
  textura comum. A divisora é a esteira comum com a textura `split` e, 1 px acima da correia, a cunha que o IE desenha
  recortando a `split_wall`: aqui, as fileiras opacas dela em cinco caixas, base na frente e ponta no meio.
- **Desvios**: (1) o lado que a divisora escolheu para cada um fica num mapa fraco, não nos dados do bicho: não
  sobrevive a recarregar o mundo (quem estava no meio da divisão escolhe de novo). (2) O pedaço de baixo no estado,
  como acima. A esteira extratora veio na fatia 7ax; coberturas de andaime e tingir continuam de fora.
- Provas: `ConveyorGameTest` (+5: a vertical põe no baú de cima; sem nada em cima, joga na esteira adiante até o baú;
  o pedaço de baixo aparece com a esteira do lado — sem a parede dela —, some sem ela, aparece com a rampa de um abaixo
  e nunca em cima de outra vertical, e nenhuma das duas vira rampa; a divisora manda dois para cada lado; com uma
  esteira entrando pela esquerda, manda as três para a direita). Livro: dois parágrafos e as duas receitas no capítulo
  «Esteiras». Fotos no cliente: a vertical de dois andares jogando na esteira do alto, a virada para o norte com o
  pedaço de baixo, e a divisora com uma esteira saindo para cada lado.

### Fatia 7ax — esteira extratora ✅

- **Bloco** (`ExtractConveyorBlock` e `ExtractConveyorBlockEntity`): a esteira comum com um braço que puxa do
  inventário ao lado dele — por padrão o de trás. Sem sinal de redstone e sem espera, tira do primeiro espaço com algo
  até 1, 2, 4, 8 ou 16 itens, põe parados no meio da correia e espera 20 tiques; com sinal, não puxa, mas a correia anda.
  Receita do IE: esteira, cortina de tiras e componente de engenharia básico.
- **Ferramentas**: o martelo agachado passa o braço de trás para a esquerda, para a direita e de volta (o
  `relativeExtractDir` do IE); sem agachar, gira a esteira como as outras, e o braço vai junto. A chave de fenda troca o
  tamanho e avisa «Vai extrair N itens por segundo». Não há parede do lado do braço, e ela não vira rampa.
- **O braço no vizinho** (`getExtensionIntoBlock`): entra no bloco ao lado até a forma dele (o baú, 1 px), no máximo
  4 px, e a seleção inclui o braço. No IE isso é medido a cada desenho; aqui fica no estado (`extension`, em pixels
  inteiros), refeito quando o vizinho muda ou quando o bloco é posto sem passar pela mão.
- **Desenho** (modelo em partes, do gerador): o braço é um modelo de bloco feito com o lado de puxar para o norte e
  girado pelo estado, um por recuo (0 a 4 px): dois pilares e a barra de cima (aço nas faces de frente e de trás, a base
  da mesa giratória nas outras), o painel tirado da textura da montadora, as cinco tiras da cortina e, com recuo, o
  pedaço de correia que entra no vizinho. O item é a esteira com as duas paredes e o braço atrás (`turnAround`).
- **Desvios**: (1) o recuo do braço em pixels inteiros (o IE aceita frações); (2) no estado, como acima.
- Provas: `ConveyorGameTest` (+3: puxa os três lingotes do baú de trás, um por segundo, até o baú da frente, com o
  braço 1 px dentro do baú; com sinal não puxa; o martelo leva o braço para a esquerda — sem a parede desse lado — e
  para a direita, e com 8 por vez a primeira puxada tira 8 de 20; depois do 16 volta ao 1). Livro: um parágrafo e a
  receita no capítulo «Esteiras». Foto no cliente: uma extratora puxando lingotes do baú de trás para um barril, outra
  puxando de um barril à esquerda.

### Fatia 7ay — decoração de pedra ✅

- **Blocos** (`StoneDecoration` do IE, estados e modelos copiados): tijolos de escória e de clínquer, cunhal e
  peitoril de clínquer, cascalho de escória e areia grossa, concreto de cânhamo (bloco, tijolos, tijolos rachados,
  talhado, pilar), os concretos que faltavam (tijolos, rachados, talhado, pilar, ladrilho, com chumbo, armado e
  ladrilho armado), vidro de escória e as lâminas de concreto (chapa de 1 px, painel de 4, pedaço de 12). Lajes,
  escadas e muros como o IE registra: nove lajes, oito escadas, oito muros. As texturas variam ao acaso como no IE.
  Resistências do IE: 2/10 o concreto, 1,75/10 os tijolos, 2/8 os de tijolo (som de tijolo do Nether), 2/100 o com
  chumbo, 20/1200 o armado (e o Wither não o quebra), 0,5/0,5 o vidro.
- **Comportamento**: o cascalho de escória e a areia grossa caem e, debaixo d'água, dão um tique a mais à planta
  aquática mais alta da coluna em cima deles; o vidro de escória corta oito níveis de luz e deixa a do céu descer
  (`setLightOpacity(8)` num bloco do IE que não é cheio), e entre dois blocos as faces continuam desenhadas; o cunhal
  vira para quem o põe; o peitoril vira para a face clicada em cima ou embaixo.
- **Concreto com chumbo** (`SpawnInterdictionHandler.checkForLeadedBlocks`): o `Raytracer` do IE dos olhos até o
  destino; achando o bloco (só o bloco inteiro, como no IE; a laje, a escada e o muro não contam), a pérola do Fim
  some sem levar, sem endermite e sem dano (`ThrownEnderpearlMixin`), a fruta do coro encerra as tentativas
  (`TeleportRandomlyConsumeEffectMixin`), o enderman não vai (`EndermanMixin`) e o shulker tenta o próximo lugar
  (`ShulkerMixin`), como o evento cancelado em cada caso.
- **Receitas**: as do IE, convertidas pelo gerador: bancada, cortador de pedras, fornalha (racha os tijolos, funde o
  vidro), defumador (o clínquer) e britador (o cascalho). O concreto armado pede o balde de concreto líquido; vieram
  junto a vareta e a pepita de netherite do IE. O livro agora mostra receitas de defumador e de cortador de pedras, e
  prefere a receita de verdade à que só desfaz a laje.
- **Mantido como no IE**: o peitoril clicado de lado compara a altura do clique no mundo, não no bloco, com 0,5
  (`getClickLocation().y < 0.5`): acima da altura 0,5 do mundo ele vira sempre para baixo.
- **Adiado**: o concreto de secagem rápida (`concrete_sprayed`) só nasce do lança-químicos e tem malha .obj torta;
  vem com ele, na fatia das ferramentas.
- Provas: `StoneDecoGameTest` (8: o chumbo corta a linha e o concreto comum não; a fruta do coro não tira o porco da
  caixa de chumbo; a pérola leva o jogador através do concreto comum e não do com chumbo; a altura das lâminas; a luz
  do vidro; o cascalho cai; o cunhal e o peitoril). Livro: capítulos «Tijolos de Clínquer», «Concreto de Cânhamo» e
  «Concreto». Foto no cliente: fachada de clínquer com cunhais, janela de vidro de escória e peitoris, os concretos,
  as lâminas, muros, escadas e lajes.

### Fatia 7az — madeira tratada ✅

- **Blocos** (`WoodenDecoration` do IE, estados e modelos copiados): portão, andaime e janela de madeira tratada, as
  portas e os alçapões lisos e emoldurados, o aglomerado e o piso de serragem. O IE dá às duas portas e aos dois
  alçapões o mesmo nome; aqui o emoldurado diz que é.
- **Portas, alçapões e portão**: o `BlockSetType`/`WoodType` de nome próprio do IE tem os valores e os sons do
  carvalho, então são as classes vanilla com `BlockSetType.DEFAULT_WOOD` e `WoodType.OAK`: abrem com a mão, com
  redstone e com carga de vento. Etiquetas de porta, alçapão e portão de madeira, como no IE.
- **Piso de serragem** (`SawdustBlock`): nove camadas, a primeira com 1 px e as outras de 2 em 2, a de nove é o bloco
  cheio; a colisão é a da camada de baixo (uma camada não segura nada); só para em cima de face cheia ou de outra
  completa; o bicho atravessa até quatro camadas; queima a 60 e 60; quebrado, devolve uma por camada. Nove serragens
  dão nove.
- **Aglomerado**: dureza 1,25 e resistência 1; oito serragens em volta de um balde de resina fenólica dão oito; está
  em `#minecraft:planks`, como no IE, e serve no lugar das tábuas.
- Provas: `TreatedWoodGameTest` (4: a porta abre com redstone; a serragem empilha e devolve as camadas; precisa de face
  cheia; queima e o aglomerado é tábua). Livro: um parágrafo e as receitas no capítulo «Madeira tratada» e outro no
  da serraria, com as receitas da serragem e do aglomerado. Foto no cliente: parede com as duas portas e a janela,
  alçapões, portão entre cercas, andaime, aglomerado e a serragem com 1, 3, 5, 7 e 9 camadas.

### Fatia 7ba — suportes de parede ✅

- **Blocos** (`WallmountBlock` do IE): de madeira tratada, de aço e de alumínio. Posto na lateral de um bloco, o braço
  vira para ela e fica em cima ou embaixo conforme a altura do clique dentro do bloco; no chão ou no teto fica de pé,
  virado para quem o pôs. A forma é a do IE (6 px de largura, até a face presa). Não segura luz; aceita água.
- **Martelo**: agachado, troca para o par (de lado em cima ↔ de lado embaixo, de pé embaixo ↔ de pé em cima), pelo
  `DecoTools`, como a escada de metal. O manual do IE diz só «o martelo gira o lado»; o código pede agachar, e vale o
  código.
- **Desenho**: as quatro malhas .obj do IE viram quatro modelos comuns (a escora inclinada fica com o giro livre do
  26.4), girados como os estados do IE. O `uvlock` desses estados fica de fora: o carregador .obj do NeoForge não o
  aplica, e no modelo comum ele torceria a textura.
- Provas: `WallmountGameTest` (3: a altura do clique e o encosto na parede; no chão e no teto; o martelo). Livro:
  capítulo «Suportes de Parede», que ganha os postes na fatia deles. Foto no cliente: os três materiais em pilares,
  embaixo e em cima, um de pé no chão e um pendurado.

### Fatia 7bb — postes ✅

- **Blocos** (`PostBlock` do IE): de madeira tratada, de aço e de alumínio; duas cercas sobre tijolos de pedra. Quatro
  blocos de altura (`post_slave` 0 a 3), só entram com os três de cima livres e dentro do mundo; não vão com pistão.
  Quebrados em qualquer parte, somem inteiros com os braços (o `onRemove` do IE, aqui no `affectNeighborsAfterRemoval`) e
  dão um poste; o braço não dá nada. São escada: no IE pelo `isLadder` do NeoForge, aqui pela etiqueta
  `#minecraft:climbable`.
- **Martelo** (pelo `DecoTools`): nos lados do bloco de cima, um braço na casa vizinha se ela está livre e não há braço
  de través (no máximo dois, em linha); no braço, tira-o. Um bloco com a face de cima cheia debaixo do braço o vira
  para baixo.
- **Formas**: as do IE, calculadas na hora (`dynamicShape`): a base mais grossa, as partes do meio com um ressalto para
  cada vizinho fino que encosta sem cobrir a face (suporte de parede, lanterna), o topo com o braço para cima ou para
  baixo.
- **Desenho**: no IE a malha .obj de quatro andares é cortada por casa (`basic_split`) e os grupos visíveis saem do
  `PostCallbacks` na hora de desenhar. O modelo comum só escolhe peças pelo estado, então as ligações ficam no estado
  (`north`/`south`/`east`/`west`: nada, para cima, para baixo), refeitas a cada vizinho que muda; o braço guarda o
  próprio lado só para avisar o centro. Cada andar da base vira um modelo; as ligações e os braços, peças de um
  `multipart`. O braço inteiro (que passa para a casa do lado e tem a escora inclinada) vai no modelo do bloco de cima,
  porque o modelo comum chega a 32 px; a casa do braço só tem a partícula. O item é a malha de inventário do IE em 1/4,
  com o display do IE corrigido para a escala.
- Provas: `PostGameTest` (5: os quatro blocos e o espaço, e é escada; quebrar pelo meio leva tudo e dá um; braços em
  linha, não de través, e o martelo tira; a pedra debaixo vira o braço; o suporte de parede liga e o bloco cheio não).
  Livro: o capítulo vira «Postes e Suportes de Parede», como no manual do IE. Foto no cliente: os três postes com
  braços, um virado para baixo, e suportes ligados às partes do meio; na fatia seguinte, uma segunda foto de lado,
  com o braço ao norte (aço) e ao sul (alumínio) de perfil.

### Fatia 7bc — lajes de metal, almofada e vaso ✅

- **Lajes de metal** (`slab_storage_*` do IE, pelo `registerSlab` dos blocos de metal): alumínio, chumbo, prata,
  níquel, urânio, constantã, eletro e aço, com as propriedades do bloco (dureza 5, resistência 10, pede ferramenta; a
  de aço com o som de netherite). Chumbo, prata, aço e urânio são os blocos do Industrial Core, e a laje usa a
  textura deles para casar com o bloco cheio ao lado; as outras usam a do IE. Receitas do IE: três blocos dão seis
  lajes, duas lajes voltam a ser o bloco.
- **Almofada de salto** (`CushionBlock`): bloco de lã que zera a queda de quem cai nela (o `fallOn` não chama o dano);
  oito tecidos de cânhamo dão três.
- **Cânhamo no vaso** (`PottedHempBlock`): o vaso de flores do jogo com o cânhamo; a semente posta no vaso vazio o
  faz, a mão vazia a tira. O saque do IE é ar: quebrado, não devolve nem o vaso nem a semente, e assim ficou.
- Provas: `MiscDecoGameTest` (3: dois porcos que já caíram trinta blocos, um na almofada, inteiro, e um na pedra; a
  laje de aço dobrada dá duas, tem dureza 5 e pede ferramenta; semente no vaso, de volta à mão, vaso quebrado sem
  saque). Livro: as lajes no capítulo «Metais novos», a almofada e o vaso no «Cânhamo». Foto no cliente: duas
  almofadas e dois vasos, e as oito lajes embaixo, em cima e dobradas (na primeira foto as dobradas ficaram na frente
  e tapavam as outras; a ordem foi trocada e a foto nova sai na rodada da fatia seguinte).

### Fatia 7bd — placas ✅

- **Blocos** (`IEBlocks.SignHolder`): placas de madeira tratada, de aço e de alumínio, cada uma em quatro blocos do
  jogo (de pé, de parede, pendurada no teto e pendurada na parede) e dois itens (`StandingAndWallBlockItem` e
  `HangingSignItem`, de 16, com o texto vazio como componente, como os do jogo). As de parede caem como a de pé e
  têm o nome dela (o `dropsLike` do IE, aqui `overrideLootTable` e `overrideDescription`). Dureza 1 na de madeira,
  3 nas de metal; a de madeira pega fogo da lava. Os tipos de «madeira» são os do `Lib.WoodTypes` (o de alumínio
  usa o mesmo conjunto do aço, que é igual), com os sons padrão de madeira, como no IE. Os blocos entram no
  bloco-entidade das placas do jogo (`addValidBlock` do Fabric).
- **Desenho**: na 26.4 a placa deixou de ser desenhada como entidade e virou modelo de bloco (os `template_*sign*`
  do jogo, com textura 32x32); o IE traz as texturas de entidade (64x32). O gerador remapeia as do IE com um
  módulo de PNG próprio (`docs/ferramentas/png.mjs`): a disposição foi tirada comparando seis madeiras do jogo na
  1.21.10 e na 26.4, e reproduz as da 26.4 pixel a pixel. A tela de edição também tem textura própria na 26.4
  (`gui/signs` e `gui/hanging_signs`, que o IE não tem); sai da de bloco, como as do jogo, menos as correntes da
  pendurada, que no jogo são iguais em toda madeira e aqui saem das do IE. O nome do tipo de madeira
  (`industrialnexus:steelworks/steel` e os outros) põe essas texturas debaixo de `steelworks/`.
- **Gerador**: as etiquetas de bloco do IE agora aceitam blocos desta parte sem item (as placas de parede; o vaso com
  cânhamo, que ficava de fora conforme a ordem das rodadas, também entra em `#minecraft:flower_pots`); e a corrente
  do IE (`minecraft:chain`) virou `minecraft:iron_chain`, o que trouxe as receitas das penduradas.
- Provas: `SignGameTest` (4: de pé no chão e de parede no lado, virada para fora; pendurada no teto e na parede, com
  o bloco-entidade; a de parede dá a placa e tem o nome dela; o corante pinta o texto). Livro: capítulo «Placas»,
  depois da decoração de metal, com as seis receitas. Foto no cliente: as placas dos três materiais com texto (uma
  brilhando), a pendurada presa com a corrente em V, e as duas telas de edição. Na foto, o texto só aparece nas de
  parede; nas de pé e nas penduradas não aparece, e também não aparece na de carvalho do jogo posta ao lado para
  comparar (o desenhador de texto é o do jogo e não distingue a madeira). A tela de edição mostra o texto de todas.
  A tela fecha sozinha a mais de quatro blocos e meio da placa: a prova chega perto antes de abrir cada uma.
- A foto das lajes refeita na ordem nova (inteiras atrás, de cima no meio, de baixo na frente) mostra as três
  alturas.

### Fatia 7be — barril de pólvora ✅

- **Bloco** (`GunpowderBarrelBlock`): dureza 2 e resistência 0, de madeira; acende por redstone, isqueiro, carga de
  fogo, flecha em chamas, fogo ao lado e outra explosão (esta com pavio curto, de 10 a 29 tiques), como no IE. Lá ele
  estende a `TntBlock` e tudo passa pelo `onCaughtFire`; na 26.4 a `TntBlock` acende a TNT do jogo por um método
  estático que o fogo chama para qualquer `TntBlock` (depois de já ter trocado o bloco por fogo). Por isso aqui é um
  bloco próprio com os mesmos caminhos, e o fogo chega por um mixin (`FireBlockMixin`) que lembra o bloco na entrada
  do `checkBurnOut` e, se era um barril que o fogo consumiu, acende-o. Respeita a regra do mundo que desliga a TNT,
  como a `TntBlock` da 26.4. Pega fogo como a TNT (chance de queimar 100) e não espalha o fogo, como no IE.
- **Entidade** (`GunpowderBarrelEntity`, id `explosive` como no IE): estende a TNT acesa do jogo, cai e solta fumaça
  como ela, e é desenhada pelo desenhador da TNT do jogo com o bloco do barril (o `IEExplosiveRenderer` é uma cópia
  dele: pisca a cada 5 tiques e incha nos últimos 10). Nasce meio bloco acima, parada (a TNT do jogo dá um pulinho).
  O pavio do jogo nunca chega a zero; o tique conta o pavio do IE (80) à parte e explode quando passa de zero. O
  nome é o do barril, como o `getName` do IE.
- **Explosão** (`DirectionalMiningExplosion`): a conta do IE, igual — a esfera de raio 7, os três modos (desmonte,
  subterrâneo, superfície), as resistências 25/6/1,75 e o abalo de 0,4, as duas esferas do desmonte seguindo o furo
  e o dano de 192 vezes o cubo da intensidade sobre a distância ao quadrado, com o empurrão limitado a 5. Na 26.4 a
  explosão do jogo não deixa trocar a escolha dos blocos, então ela é feita aqui, com uma explosão do jogo de raio 8
  só como contexto: os blocos quebram pelo `onExplosionHit` do jogo (sem perda, que é o `DESTROY` do IE; pega a TNT e
  os barris ao lado), os itens juntam em montes de 16 como na explosão do jogo, e o estrondo vai no pacote de explosão
  com raio 5, como o IE manda. Diferenças: a resistência é a do bloco (o NeoForge tinha uma por posição); o centro
  arredonda para baixo em x e z, onde o IE truncava para zero e nas coordenadas negativas pegava o bloco do lado; o
  empurrão passa pelo `pushFromExplosion` do jogo e respeita quem não é empurrado por explosões (o jogador em criativo
  voando).
- Provas: `GunpowderBarrelGameTest` (6: redstone, isqueiro com dono, fogo num bloco de netherrack — com a regra do
  fogo perto de jogadores aberta durante a prova —, explosão em cadeia com pavio curto, o plano da superfície (terra e
  vidro vão, pedra e madeira ficam; só o plano, porque o abalo de 16 passaria das arenas do lado) e o desmonte de
  verdade numa arena própria (`mina`: 17x21x17 de pedra com um furo), que abre as duas esferas furo acima, deixa a
  pedra de fora e derruba mais de 200 pedregulhos). Livro: capítulo «Barris de Pólvora» depois dos canos (onde está
  o barril de madeira), com a receita e o texto do manual. Foto no cliente: um barril aceso no chão, e um cubo de
  pedra de 15 com um furo do centro até a face, antes e depois do desmonte.

### Fatia 7bf — estante de plantas ✅

- **Bloco** (`BlueprintShelfBlock`): madeira tratada, dureza 2, sem tapar a vista; vira para quem põe para os seis
  lados, menos para baixo (olhando para baixo, fica deitada para cima: o `PISTON_INVERTED_NO_DOWN` do IE), e agachado
  fica de costas. Forma de 13/16 de fundo, como no IE. Modelo do IE copiado tal qual: a moldura e uma planta enrolada
  por vaga, ligadas pelos estados `blueprint_0` a `blueprint_8` (60 partes no estado do bloco).
- **Vagas** (`BlueprintShelfBlockEntity`): a conta do IE (`getTargetedSlot`) — três colunas lidas de quem olha para
  a face, três fileiras pela altura (em cima, pelo Z). Mão vazia tira a planta para a mão; outra coisa na mão a
  derruba aos pés de quem clicou; numa vaga vazia só entra planta do engenheiro, uma por vaga. A mira mostra o tipo
  da planta olhada (`getOverlayText`), pelo mesmo desenho de texto da sonda de testemunho. Diferença: na borda de
  baixo-direita (u = 1) o IE calculava a coluna 3 e passava do fim da lista; aqui a coluna para na 2.
- **Saque**: o do IE, que é o `drop_inv` mais o bloco — a estante cai vazia e as plantas caem soltas. O
  `getBlockEntityDrop` do IE, com as plantas dentro do item, não é chamado por esse saque; ficou só o caminho de
  volta (uma estante posta com plantas no item, do modo criativo, já nasce com elas).
- Provas: `BlueprintShelfGameTest` (5: a conta das vagas nas seis faces, guardar e tirar com a mão vazia, outra coisa
  na mão derruba e papel não entra, quebrada cai vazia com as plantas soltas, e a direção ao pôr — deitada olhando
  para baixo e de costas agachado). Livro: a receita e um parágrafo no capítulo «Prancheta e plantas» (o IE não tem
  página para ela). Foto no cliente: três estantes numa parede de tijolos (cheia, pela metade e vazia), uma deitada e
  uma de lado no chão, e a mira na planta de moldes com o nome embaixo.

### Fatia 7bg — capacitor criativo ✅

- **Bloco** (`capacitor_creative`, o «Creative Accumulator» do IE): mais uma categoria do `CapacitorBlock`, com o maior
  inteiro em guardado, entrada e saída, como o `CapacitorConfig.CREATIVE`. De fábrica todas as faces são saída (o
  item também aparece assim); o martelo troca as faces como nos outros. Texturas e modelo de faces do IE.
- **Energia**: está sempre cheio e nunca muda (`InfiniteEnergyStorage`): a saída entrega o máximo de transferência sem
  gastar, e uma face de entrada pede o máximo e joga fora o que chega. O comparador marca sempre 15. Quebrado, cai com
  as faces e sem energia no item.
- **Tensão** (diferença): o IE não tem tensão, e no Craft Energy uma máquina abaixo da faixa dela não liga e acima
  sofre sobretensão. Uma tensão fixa deixaria de fora metade das máquinas, então o criativo faz como o motor
  criativo do BuildWorks: clicar com a mão vazia passa por 220, 1.000, 2.400 e 13.800 MV (de fábrica, 220), com a
  tensão escrita acima da barra; a escolha fica gravada no bloco. A mesma tensão vale para as faces de entrada.
- Provas: `CreativeCapacitorGameTest` (5: enche um capacitor de BT em cima e outro embaixo e continua cheio, engole
  um de BT que descarrega nele, comparador em 15, a mão troca a tensão e volta à primeira, e o item sem energia com
  as faces). Livro: um parágrafo no capítulo «Capacitores» (sem receita, como no IE). Foto: o criativo ao lado dos
  capacitores da fatia 6a, com a face de cima trocada para entrada.

### Fatia 7bh — braços estruturais ✅

- **Blocos** (`steel_slope` e `aluminum_slope`, o `StructuralArmBlock` do IE, «Steel/Aluminium Structural Arm»): rampa de
  andaime virada para onde se olha ao pôr (`HORIZONTAL`), com água possível. Posto clicando embaixo de um bloco, ou num
  lado acima do meio, fica no teto. Diferença: o «no teto» é estado do bloco, e no IE fica no bloco-entidade (ele só
  sabe o clique ao pôr, que a 26.4 já dá no estado).
- **Rampa** (`StructuralArmBlockEntity`): o comprimento e o lugar de cada braço, com a conta do IE de juntar e partir
  (`onNeighborBlockChange`, `forEachSlopeBlockBeyond`) portada linha a linha. A 26.4 não diz qual vizinho mudou, então
  a cada aviso o braço confere a frente e as costas (a conta não faz nada quando nada mudou). Aço não junta com
  alumínio, nem chão com teto, nem lados diferentes.
- **Forma**: os dois degraus do IE (`getBounds`), até o meio do pedaço da rampa e a outra metade só do lado de cima,
  girados para o lado do braço.
- **Desenho** (`StructuralArmRenderer`): o IE monta as faces num modelo de bloco com retorno (`StructuralArmCallbacks`);
  aqui o renderizador do bloco-entidade monta as mesmas faces — a de cima inclinada, a de baixo, os lados em trapézio
  com o V acompanhando a altura e a da frente só no topo — cada uma com o avesso encolhido 0,999 (o `SHRINK`), porque
  o andaime é vazado. O item é a malha `slope.obj` do IE, uma rampa de um bloco.
- Provas: `StructuralArmGameTest` (6: três em fila viram uma rampa de 3, o do meio posto por último junta as duas
  pontas, tirar um parte a rampa de 4 em 1 + 2, aço com alumínio e chão com teto não se juntam, a forma sobe com o
  lugar e gira com o lado, e ao pôr o lado é o do olhar e o teto vem do clique). Livro: as duas receitas e um
  parágrafo no capítulo de decoração (o manual do IE não fala deles). Foto: uma rampa de quatro de aço até uma
  plataforma, uma de dois de alumínio, uma de quatro pendurada numa viga e um braço solto de cada, e a rampa de lado.

### Fatia 7bi — transformador de poste ✅

- **Bloco** (`post_transformer`, o `PostTransformerBlock` do IE): o transformador de MT clicado no lado de uma das partes
  de cima de um poste (`isAttacheablePost`: parte 1 a 3) fica pendurado ali, num bloco só, virado para o poste
  (`HORIZONTAL_PREFER_SIDE`: o lado clicado, ou o olhar se o clique foi em cima ou embaixo; com dois postes, o
  preferido). Sem poste ao lado vira ar e cai como transformador; com outro poste do lado, vira para ele. Com água
  possível; forma do IE, `AABB(0.25, 0, -0.375, 0.75, 1, 0.3125)` girada, que entra 3/8 no poste. O de alta tensão não
  vai em poste, como no IE.
- **Item** (`TransformerItem`, o `TransformerBlockItem` do IE): é o mesmo do transformador; no lado da base do poste,
  ou fora de poste, põe o de três blocos.
- **Fios**: o mesmo `TransformerBlockEntity`, com os dois pontos no próprio bloco. A metade de cima do bloco pega o
  isolador alto (0), a de baixo o baixo (1) (`getTargetedPoint`), e os deslocamentos são os do IE: o alto a 1,4375 de
  altura e 0,4375 para o lado do poste, o baixo a 0,25 e 0,0625 para o outro lado. Não espelha (`updateMirrorState`
  vazio no IE).
- **Rede de energia**: o transformador de poste não mostra nó por face nenhuma (o do IE só liga por fio), e a rede só
  começava num nó de face; a linha de MT entre dois transformadores de poste não teria por onde nascer. O núcleo de
  energia ganhou **nós soltos** (`CraftEnergyApi.registerLooseNodes`, `GridTopology.looseNodes`): nós de um bloco que
  só ligam por fio e servem de semente da rede, inclusive quando o bloco-entidade carrega. Diferença só de motor.
- Provas: `PostTransformerGameTest` (6: no lado do poste fica pendurado e virado para ele, na base sai o de três blocos,
  sem o poste cai o transformador, a metade clicada escolhe o isolador e os deslocamentos são os do IE, a energia sobe
  de BT para a MFE, e dois deles levam energia de um gerador a uma BatBox por uma linha de eletro sem conector nenhum).
  Livro: um parágrafo no capítulo de transformadores (o manual do IE diz o mesmo numa frase). Foto: dois postes de aço
  com um transformador cada, eletro entre eles e cobre até conectores de BT, e um de perto.

### Fatia 7bj — transformador de corrente ✅

- **Bloco** (`current_transformer`, o `EnergyMeterBlock` do IE, «Current Transformer»): dois blocos de altura (a metade
  de cima é o `MULTIBLOCKSLAVE`), de frente para quem pôs (`HORIZONTAL` com `mirrorFacingOnPlacement`), com água
  possível. Quebrada uma metade, a outra sai sem derrubar nada (`breakDummies`), e cai um item só. Forma do IE: a
  coluna e a chapa da base, inteiras nas duas metades.
- **Fios** (`CurrentTransformerBlockEntity`): dois pontos no alto, `(0,8125 ou 0,1875; 1,4375; 0,5)` girados pelo
  lado, um fio de energia em cada, os dois da mesma categoria; o lado do clique escolhe o ponto, e com ele ocupado vai
  para o outro (`getTargetedPoint`). Os nós são os do disjuntor (um par por categoria), sempre unidos por dentro (o
  `shuntConnection`). Com o rolo na mão o clique vai para o rolo; com outra coisa, mede.
- **Medida**: a cada tique, a corrente no nó de dentro vezes a tensão da rede, numa roda de 20 (`lastPackets`);
  clicando, a média em CW (no IE, Flux/t), no letreiro em vez do chat sem repetição. O núcleo de energia ganhou
  `EnergyNetwork.currentThrough(nó)`: a corrente de um condutor pela identidade, porque os fios presos no bloco
  dividem a casa com ele.
- **Comparador**: a média sobre o que leva o lado mais fraco (a soma dos fios de cada ponto), de 0 a 15 arredondado
  para cima, revisto a cada 32 tiques (`updateComparatorValues`).
- **Receita**: a do IE, com o multímetro do Craft Energy no lugar do voltímetro (o gerador mapeia `voltmeter` para
  ele e deixa de fora a receita do voltímetro, que seria uma segunda do multímetro). Por isso o multímetro entrou
  também no rótulo de ferramentas da caixa de ferramentas, como o voltímetro do IE.
- Provas: `CurrentTransformerGameTest` (4: posto, fica de frente para quem pôs, com as duas metades; quebrar uma tira
  as duas e dá um item; o lado clicado escolhe o ponto, um fio por ponto e da mesma categoria, redstone não; e entre um
  gerador e uma BatBox a média sobe, cobre 20 tiques e o comparador acende). Livro: a receita e dois parágrafos no
  capítulo de transformadores. Foto: o medidor entre dois conectores de BT, com um comparador na base, e de perto.

### Fatia 7bk — balão ✅

- **Bloco** (`balloon`, o `BalloonBlock` do IE): pano (som de lã, queima na lava, 0,8 de dureza), ilumina 13, com água
  possível e a forma do IE. Quem cai nele não se machuca (`fallOn` zera a queda); um projétil o estoura com o estalo do
  foguete, sem deixar item. A explosãozinha vai pelo servidor (`sendParticles`), porque o `addParticle` do IE no
  servidor não faz nada.
- **Tinta e faixas** (`BalloonBlockEntity`): duas cores e o desenho (`style` 0, faixas em pé; 1, deitadas). A tinta
  pinta a parte pelo lado e pelo ponto do clique (`interact`); a mesma cor de novo passa o clique adiante. O martelo
  troca o desenho, de pé ou agachado (agachado vai pelo evento de uso, como na calha). Agachado e de mão vazia, o balão
  sai e cai aos pés de quem clicou, sem as cores, como no IE. Os sombreadores do IE (`shader`) não foram portados.
- **Fios**: só corda e cabo de aço, num ponto só; o fio sai de baixo, no meio quando desce íngreme e para o lado de
  onde vem quando vai longe (`getConnectionOffset`).
- **Desenho** (`BalloonRenderer`): a malha do IE é inclinada, que o modelo de bloco da 26.4 não desenha; vai toda pelo
  renderizador do bloco-entidade, cada pano (`balloon0_0` … `balloon1_1`) na cor que o `getRenderColor` do IE dá, e a
  base sem tinta. A textura só tem alfa 0 ou 255, então vai recortada em vez de translúcida. O item é a malha branca.
- **Item** (`BalloonItem`, o `BlockItemBalloon` do IE): agachado, cada clique sobe a altura de 0 a +4 (o componente
  `balloon_offset`, e o nome mostra «(+N)»); posto num bloco, fica essa altura acima; no ar, nasce à frente dos olhos.
  Diferença: o IE punha o bloco por cima do que estivesse na altura escolhida; aqui só se a casa aceita bloco.
- Provas: `BalloonGameTest` (7: ilumina 13 e um porco que cai seis blocos não se machuca; uma flecha o estoura sem
  item; a tinta pinta a parte clicada e o grupo certo; o martelo troca as faixas de pé e agachado; agachado de mão vazia
  ele volta; só fio estrutural, com o ponto do IE; e o item sobe a altura, mostra no nome e nasce no ar à frente).
  Livro: a receita e dois parágrafos no capítulo de decoração. Foto: três balões (faixas em pé, deitadas e sem tinta), dois
  presos por corda, e um de perto.

### Fatia 7bl — esteiras tingidas ✅

- **Bloco-entidade** (`ConveyorBlockEntity`, o `dyeColour` do `ConveyorBase`): toda esteira agora tem um, com a cor das
  faixas; a divisora e a extratora estendem este. O id é `conveyor_belt` (o `conveyor` já é das esteiras do Following
  Machines). Esteiras postas antes ganham o bloco-entidade vazio na primeira consulta.
- **Tinta** (`ConveyorBeltBlockEntity.interact`): qualquer corante, em qualquer esteira (todas são `canBeDyed`),
  pinta as faixas sem se gastar; a mesma cor de novo passa o clique adiante. O martelo gira e faz rampa sem tirar a cor.
- **Desenho** (`getBaseConveyor` com `stripeColour`): o estado ganhou `dyed`, que troca o modelo por uma variante
  `_dyed` em que o topo dos cantos e dos trilhos usa a coluna das faixas da `colour.png` com o índice de tinta 0; a cor
  vem do bloco-entidade (`colorInWorld`), como na cortina de tiras. O gerador escreve as variantes de todas: a comum,
  a soltadora e a de redstone (plana, rampas, paredes, acesa e apagada), a vertical (de pé, o pedaço de baixo e as
  paredes dele), a divisora e a extratora. O item continua sem cor, como no IE.
- Provas: `ConveyorDyeGameTest` (3: a tinta pinta, não se gasta, a mesma cor não muda e outra troca; as seis esteiras
  tomam tinta; o martelo vira rampa e gira sem tirar a cor). Livro: um parágrafo no capítulo das esteiras. Foto: seis
  cores numa linha, os outros cinco tipos tingidos e uma rampa amarela, e a linha de perto.

### Fatia 7bm — esteiras cobertas ✅

- **Tampa** (`ConveyorBase.cover`, `handleCoverInteraction`): andaime de aço ou de alumínio (as etiquetas
  `scaffoldings/steel` e `scaffoldings/aluminum`), o andaime de madeira tratada e qualquer `#c:glass_blocks`. Sem shift,
  um desses que não seja a tampa de agora vira a tampa: gasta um (no criativo, não) e a velha cai para o jogador, que
  pode pegar na hora, se o mundo larga o que se quebra. Shift com a mão vazia tira a tampa. A tinta vem antes, como no
  IE. A de redstone não aceita tampa (`acceptsCovers`).
- **Estado e bloco-entidade**: o bloco da tampa fica no `ConveyorBlockEntity` (salvo como `cover`); o estado ganhou
  `covered`, porque as formas dependem dela.
- **Formas** (`ConveyorBase.getBoxes`): deitada, colide na esteira e na laje de cima (y 0,75–1) e mira-se o bloco
  inteiro; na rampa, as duas caixas do IE, uma meio bloco acima da outra, até 2 de altura (para colidir, só a fatia de
  cima de cada uma, junto da esteira). A vertical vira o tubo do `COVERED_SHAPES`: a correia, os lados e as costas,
  inteiros onde há parede e só o quarto de cima onde entra esteira. A extratora soma o braço à forma coberta.
- **Itens**: coberta, o item que passa ou que chega por cano ou funil (`onItemDeployed`) espera 10 tiques para ser pego.
  A calha só despeja em esteira coberta (`isValidTargetInventory`).
- **Item com tampa** (o componente `conveyor_cover`, o `DEFAULT_COVER` do IE): posta, a esteira nasce coberta; quebrada,
  o item volta com a tampa (`copy_components` no lugar do `ConveyorCoverLootFunction`). As receitas `conveyor_*_covered`
  (andaime de aço sobre a esteira) saem com o andaime de aço comum; a aba do criativo mostra cada esteira que aceita
  tampa também coberta.
- **Desenho**: no IE a tampa entra nos quads do modelo do bloco; aqui, como pode ser qualquer vidro, ela é desenhada pelo
  bloco-entidade (`ConveyorCoverRenderer`), com as caixas e as coordenadas de textura do `createBakedBox` e as figuras
  de cada face do bloco da tampa, na camada dele (vidro colorido translúcido). Na rampa, os cantos da frente (subindo)
  ou de trás (descendo) sobem um bloco; as paredes da tampa seguem as da esteira, e a divisora só tem os cantos. O item
  com tampa desenha as mesmas caixas por cima do modelo (`ConveyorCoverItemRenderer`).
- **Livro**: o capítulo das esteiras mostra a receita da esteira comum, e não a coberta (que sai do mesmo item).
- Provas: `ConveyorCoverGameTest` (5: andaime e vidro viram tampa, trocar larga a velha e shift com a mão vazia tira; a
  de redstone recusa e pedra não serve; as formas cobertas; o item leva a tampa e a esteira quebrada a devolve; os
  itens na coberta esperam e os da descoberta não). Livro: um parágrafo no capítulo das esteiras. Foto: seis tampas numa
  linha, os outros tipos cobertos e uma rampa, a esteira coberta na mão, e a linha de perto.

### Fatia 8a — ferramentas de aço ✅

- **Material** (`SWMaterials.STEEL`, o `Lib.MATERIAL_Steel`): 641 usos, velocidade 7, +3 de dano, encantabilidade 10,
  conserto com `#c:ingots/steel`; não colhe o que está em `incorrect_for_steel_tool` (a do IE, que é a do ferro).
- **Ferramentas** (`IETools`): picareta, pá, machado, enxada e espada de aço, com o dano e a velocidade de ataque do IE
  (4 / 4,5 / 9 / 1 / 6 somados ao 1 da mão; −2,8 / −3 / −3,1 / −1 / −2,4). Na 26.4 não existem mais `PickaxeItem` e
  afins: são `Item` com `Item.Properties.pickaxe/axe/…`, que põem a ferramenta, os atributos e o `block_transformer`
  (descascar, arar, trilha), como as do jogo.
- **Etiquetas**: no NeoForge a classe já fazia a ferramenta ser picareta, machado…; aqui elas entram em
  `#minecraft:pickaxes`, `axes`, `shovels`, `hoes` e `swords` (é delas que saem as de encantamento). A picareta está na
  `cluster_max_harvestables` do próprio IE.
- **Receitas**: as cinco da bancada (lingotes de aço e varetas de madeira tratada) e as oito do IE que devolvem uma pepita
  de aço no forno e no alto-forno (a enxada não tem).
- O manual do IE não tem capítulo para elas; o livro também não.
- Provas: `SteelToolsGameTest` (4: o material, os números de ataque, as etiquetas e descascar/arar/trilha com cliques).
  Foto: as cinco na barra, com a picareta na mão do boneco do inventário.

### Fatia 8b — armaduras de aço e de Faraday ✅

- **Armadura de aço** (`IEArmorMaterials.STEEL`): 2/7/6/2 de proteção, encantabilidade 10, 21 × o fator da peça de
  durabilidade (231/336/315/273), conserto com lingote de aço, som de ferro. Entra nas etiquetas de armadura do jogo
  (encantamento) e na `trimmable_armor`, como no IE.
- **Traje de Faraday** (`IEArmorMaterials.FARADAY`, `FaradaySuitItem`): 1/3/2/1, 11/16/15/13 de durabilidade, conserto
  com chapa de alumínio, som de cota de malha. No IE a encantabilidade é 0 e o livro é recusado
  (`isBookEnchantable`); na 26.4 o valor 0 é proibido, então o traje é montado sem o componente `enchantable` e fica
  fora das etiquetas de armadura do jogo, que é por onde o livro entra. Também não leva acabamento (no IE só a de aço).
- **Choque** (`ElectricEquipment`, o `IElectricEquipment`): todo choque passa pelo que a vítima veste e segura, com um
  mapa comum às peças. O traje marca as peças com nível abaixo de 1,75; com as quatro, o dano zera. Fio desencapado
  (0,5 no cobre, 1 no eletro, 1,5 no aço) e a bobina no modo fraco (0,25) ficam nisso; no forte (2) cada peça soma 20% ao
  dano e perde 2 de durabilidade (no criativo, não). Com dano zerado, o fio não empurra nem gasta energia, e a bobina
  só atordoa. O IE passa ao `hurtAndBreak` o autor do dano, que no choque não existe; aqui a peça é gasta por quem a
  veste.
- **Desenho no corpo**: as camadas `steel_layer_1/2` e `faraday_layer_1/2` do IE viram os equipamentos `steel` e
  `faraday` (corpo e calças).
- **Receitas**: as oito da bancada e as dezesseis de reciclar no forno e no alto-forno.
- **Livro**: um parágrafo sobre o traje e as quatro receitas no capítulo da bobina de Tesla, como no manual do IE.
- Provas: `FaradaySuitGameTest` (6: os números das duas armaduras e as etiquetas; as contas do choque; o traje no fio de
  cobre ligado; sem as botas o fio fere; a bobina fraca só atordoa; a forte derrete o traje e fere mais). Foto: as duas
  armaduras em suportes, a de aço com a espada.

### Fatia 8c — furadeira de mineração, pontas e a prancheta de ferramentas ✅

- **Furadeira de mineração** (`DrillItem`; no Nexus `mining_drill`, porque `drill` é a perfuradora do Industrial Core).
  Tanque de 2000 CL que só aceita o rótulo `industrialnexus:drill_fuel` (o biodiesel do Core, por `c:biodiesel`); enche
  em qualquer coisa que dê fluido ao item (refinaria, barril, tanque). Cada bloco gasta 1 CL e 1 de desgaste da ponta (3
  no que não é de picareta nem de pá); o golpe também. Sem ponta, com a ponta gasta ou sem combustível ela não cava, não
  colhe e não fere. Colhe o que é de picareta e de pá, até o nível da ponta.
- **Pontas** (`DrillheadItem`): a de aço cava 3×3 com nível de diamante, velocidade 10, dano 7, 10000 usos; a de ferro,
  2×2 com nível de ferro, 9, 6, 6000. O buraco puxa para o lado da face onde o golpe caiu e não leva o que for bem mais
  duro que o bloco do meio (a conta do `getExtraBlocksDug`). Agachado, ou no modo de um bloco (clique direito agachado,
  com o aviso na barra), sai só um. **Desvio:** no IE a ponta guarda o desgaste num número próprio; aqui ela usa a
  durabilidade do jogo, e por isso se conserta na bigorna e na grade (duas pontas viram uma) com o lingote do metal.
- **Debaixo d'água** sem a melhoria à prova d'água a furadeira não colhe nada (`handleUnderwaterDrill`), por um
  mixin em `Player.hasCorrectToolForDrops`.
- **A prancheta como bancada de ferramentas** (`IUpgradeableTool`): com a furadeira na casa da planta, as entradas
  somem e aparecem a casa da ponta em (98, 22) e três de melhoria embaixo, nos lugares do IE. O que entra nelas vai para
  dentro do item (`tool_contents`), as melhorias recalculadas a cada troca; a mesa desenha a ferramenta deitada.
  As melhorias em si são a fatia 8d.
  Na 26.4 a tela guarda um quadro por casa feito na abertura; como as casas da ferramenta são trocadas quando ela
  muda, a tela refaz os quadros a cada troca (sem isso a ponta ficava invisível e sem clique).
- **Desenho**: a malha `drill_diesel.obj` do IE num modelo de item próprio, com a ponta e as brocas girando sempre que ela
  está na mão e em condições (primeira e terceira pessoa), as peças de melhoria aparecendo conforme o item, a cor da barra
  pela ponta e o outro braço erguido para segurar o cabo.
- **Sons**: o motor (ligar, trabalhar, desligar), o golpe e a perfuração, com as distâncias do IE. **Desvio:** no IE
  cada cliente ouve os outros pelo evento de colheita do NeoForge; aqui o servidor avisa os vizinhos (começo, fim e
  interrupção da colheita, e o golpe) num pacote próprio.
- **Desvio:** na 26.4 o bloco do meio já saiu quando o item fica sabendo da colheita; a face do golpe é calculada pela
  forma do bloco que estava ali.
- **Receitas**: a furadeira, o cabo de madeira e as duas pontas, da bancada do IE.
- **Livro**: capítulo «Furadeira de mineração» na aba Steel, saindo da refinaria, em cima do gerador a diesel, com as quatro receitas.
- Provas: `MiningDrillGameTest` (10: os números das pontas e da furadeira; só biodiesel no tanque; 3×3 de aço; 2×2 de
  ferro puxando para o golpe; agachado e no modo de um bloco; o bloco mais duro fica; tábua gasta 3 e a ponta gasta para
  o buraco; o golpe gasta; debaixo d'água não colhe; a prancheta monta a ponta). Fotos: a furadeira na mão, em terceira
  pessoa, de lado num suporte, deitada na prancheta e a tela da prancheta com a ponta.

### Fatia 8d — melhorias da furadeira ✅

- **As cinco do IE** (`ToolUpgradeItem` e o enum `ToolUpgrade`, só as `DRILL_*` por enquanto; as das outras
  ferramentas entram com elas): cada uma diz em que ferramentas entra, a pilha (3 nas brocas, 1 nas outras), se pode
  entrar por cima do que já está e o que soma às melhorias da ferramenta.
  - **Tanque de Ar Pressurizado**: com a cabeça na água a furadeira só cava e colhe com ele, e aí cava cinco vezes mais
    rápido, o que desfaz a lentidão de debaixo d'água (`digSpeedEvent`). Sem ele, a velocidade é -1, como o evento
    cancelado do NeoForge: o bloco não sai. Por um mixin em `Player.getDestroySpeed`.
  - **Sistema de Lubrificação Avançado**: a ponta só se gasta uma vez em quatro; também é da serra circular.
  - **Brocas Adicionais**: +2 de velocidade e +1 de dano cada, até três; as brocas aparecem na malha.
  - **Ácido Amolecedor de Rocha**: Fortuna III, pelo encantamento de verdade, como no IE (brilho e linha na dica).
  - **Tanque Grande**: +2000 CL; não entra com o multitanque do lança-químicos. Tirando-o, o que passa vai embora.
- **Receitas**: as cinco da bancada; o ácido de redstone e o óleo vegetal das receitas de fluido do IE são os baldes.
- **Livro**: os cinco parágrafos do manual do IE e as receitas no capítulo da furadeira.
- Provas: `DrillUpgradesGameTest` (6: as cinco e o que aceitam; três brocas; tanque grande e ácido, pondo e tirando;
  a lubrificação em 400 golpes; o tanque de ar debaixo d'água; a prancheta somando e desfazendo). Fotos: a furadeira
  melhorada num suporte e a tela da prancheta com as melhorias.

### Fatia 8e — serra circular, lâminas e aljava ✅

- **Serra circular** (`BuzzsawItem`): tanque de 2000 CL só de combustível de furadeira, como a furadeira; cada bloco
  e cada golpe gastam 1 CL e desgastam a lâmina. A lâmina vai na prancheta, na casa de cima em (98, 22), com duas casas
  de melhoria embaixo (lubrificação e tanque grande servem nela). Com lâmina e combustível ela corta, colhe (nível de
  diamante) e fere com o dano da lâmina (9) e velocidade de golpe −2,5; sem isso, é um bloco de ferro na mão.
- **Lâminas** (`SawbladeItem`, um tipo para cada uma), com os números do IE:
  - **Lâmina de Serra** (a mesma da serraria): 10000 usos, velocidade 8 no que é de machado, 3 de desgaste no resto.
    Cortando o pé de uma árvore (três troncos ou mais subindo, com folhas em cima), sem estar agachado, derruba o
    tronco inteiro e as folhas que dependem dele, cinco blocos por tique, até 7 para os lados, 256 troncos e 512
    blocos; cada bloco gasta como se o jogador o tirasse. Folhas só gastam uma vez em dez. Entalha abóboras.
  - **Lâmina Corta-Rocha**: 5000 usos, velocidade 8 em pedra, vidro, gelo, minério, coral, ametista e afins
    (`mineable/rockcutter`), com Toque Suave: tira tudo isso inteiro. Não derruba árvores.
  - **Disco de Desbaste**: 4000 usos, velocidade 20 em blocos de metal (`mineable/grinding_disk`), 10 de desgaste em
    qualquer outra coisa, Toque Suave; descasca troncos, raspa e desencera o cobre como um machado (gastando 1) e corta
    o arame farpado. Feito na envasadora com resina fenólica, pó de alumínio e fibra de cânhamo.
- **Aljava de Lâminas** (`BUZZSAW_SPAREBLADES`): posta numa casa de melhoria, a lâmina vai para (88, 22) e aparecem
  as duas reservas em (108, 12) e (108, 32). Agachado, a rodinha do mouse troca as três lâminas (para baixo, a segunda
  reserva vem para a serra); a tecla «Trocar a lâmina da serra circular» faz o mesmo e não tem tecla de fábrica, como
  no IE. O Toque Suave e o golpe acompanham a lâmina montada.
- **Desenho**: a malha `buzzsaw_diesel.obj` do IE num modelo de item próprio, com a lâmina girando uma volta a cada dez
  tiques na mão e em condições, o lubrificador, a aljava e as reservas com a textura de cada lâmina, e o outro braço
  erguido mais aberto que o da furadeira.
- **Mostrador** (`ToolGaugeOverlay`, o `ItemOverlayUtils` do IE): no canto de baixo, do lado da mão que segura, o
  ponteiro do tanque e a ponta ou a lâmina com o desgaste. Vale também para a furadeira, que não o tinha na 8c.
- **Sons**: o motor, o golpe, serrando e desbastando, com as distâncias do IE.
- **Etiquetas**: o gerador passou a pôr blocos do jogo nas etiquetas desta parte (a corta-rocha ganhou a calcita, a
  obsidiana, a ametista…, o disco a bigorna, as grades, o funil, os caldeirões…) e a conhecer as etiquetas `c:stones`,
  `c:netherracks` e `c:chests/ender` do Fabric. Antes a corta-rocha não cortava nem pedra comum.
- **Desvios:**
  - o `remove` do NeoForge não existe nas etiquetas do jogo: o IE tirava do `#c:storage_blocks` o que não é metal; aqui
    o disco leva os blocos de metal um a um (ferro, ouro, cobre, netherita e os oito metais do Nexus). No IE, sem
    querer, ele também cortava bem fardo de feno, bloco de osso, de slime, de resina e de alga seca; aqui não;
  - no IE, por um teste trocado (`!=` no lugar de `==`), tirar a lubrificação ou o tanque grande levava as lâminas de
    reserva junto, dentro da melhoria, e tirar a aljava as deixava escondidas na serra. Aqui as reservas sempre ficam
    na serra: somem da tela sem a aljava e voltam com ela, e as outras melhorias não as levam;
  - a lâmina se junta na grade e na bigorna como qualquer ferramenta do jogo (o IE não deixava);
  - na 26.4 o tronco cortado já saiu quando o item fica sabendo; a derrubada começa por ele como o que era;
  - a lâmina de serra entalha abóbora pela própria abóbora, como a tesoura (no IE era a abóbora que perguntava à serra);
  - o IE subia as legendas de som 50 pixels com a furadeira e a serra na mão; aqui elas ficam onde estão.
- **Receitas**: a serra, a corta-rocha e a aljava, da bancada do IE; o disco, da envasadora.
- **Livro**: capítulo «Serra circular» na aba Steel, saindo da furadeira, com o texto do manual do IE e as receitas.
- Provas: `BuzzsawGameTest` (8: os números das lâminas e da serra; só biodiesel; a lâmina de serra derruba a árvore;
  agachado ou com a corta-rocha, não; a corta-rocha tira pedra e vidro inteiros; o disco: desgaste 10, descascar,
  arame farpado; a abóbora entalhada; a aljava na prancheta, as reservas guardadas sem ela e a rodinha). Fotos: a serra
  com a aljava num suporte, na mão com o mostrador e a tela da prancheta com as reservas.

### Fatia 8f — revólver e cartucho Casull ✅

- **Revólver** (`RevolverItem`): agachado, o clique direito abre o tambor; de pé, com o braço descansado e fora da
  espera, dispara o cartucho da câmara: a cápsula vazia fica no lugar e o tambor gira (a câmara seguinte vem para a
  mira, a cápsula vai para a última casa). Câmara sem cartucho só estala (`note_block.hat`) e gira também. Depois de
  cada clique, a espera de 15 tiques vezes a cadência. O barulho (metade do padrão, vezes o das qualidades) chama os
  monstros num raio de 64 × barulho e conta como explosão ou disparo para o sculk, como no IE.
- **Tiro** (`RevolverShot`, sobre o `IEProjectileEntity` portado como `SWProjectile`): a 3 blocos por tique, sem
  gravidade, some no primeiro acerto ou depois de 40 tiques; na cabeça (só em quem tem o dobro da altura pela largura,
  a menos de 0,25 dos olhos) o dano é ×1,5. O desenho são as três chapinhas da `bullet.png` do IE, sempre acesas.
- **Cartucho Casull** (`Bullets.CASULL`): 10 de dano, deixa a cápsula vazia. Os tipos de dano do IE
  (`revolver_casull` e o da torreta, que vale quando não há atirador ou quando é um jogador de mentira), com as
  mensagens de morte do IE e, como no IE, na etiqueta `is_projectile` do jogo.
- **Tambor** (`RevolverMenu` e `RevolverScreen`): a roda do IE, centrada, com a câmara da mira em (29, 3); um
  cartucho por câmara e só cartucho; o Shift-clique só tira; a casa da barra com o revólver fica travada. Com um
  revólver em cada mão, os dois tambores lado a lado (já prontos para o carregador estendido da 8g).
- **Prancheta**: duas casas de melhoria em (80, 32) e (100, 32), como no IE. Dentro do item, as casas 0 e 1 são as
  melhorias e as de 2 a 19 o tambor.
- **Rodinha**: agachado, a rodinha do mouse gira o tambor para os dois lados (`MessageRevolverRotate`); a tecla de troca
  da serra não gira o revólver, como no IE.
- **Desenho**: a malha `revolver.obj` do IE num modelo de item próprio, com o cano, o compensador, a armação e o
  tambor; o carregador, a baioneta, os tubos elétricos e a mira aparecem com as melhorias da 8g. A armação abre com a
  tela do tambor aberta (e o revólver se inclina na mão) e durante a recarga do carregador rápido. O braço que segura
  aponta para onde a cabeça olha. Na dica e no canto da tela, do lado da mão, o tambor desenhado pela metade com os
  cartuchos.
- **Qualidades** (`RevolverPerk`): cadência, barulho e sorte, com os números do IE; dão o adjetivo e a cor das peças
  (`RevolverPartItem`) e, na montagem (`RevolverAssemblyRecipe`), as das três peças se juntam no revólver —
  cadência e barulho multiplicando, sorte somando.
- **Munição**: a cápsula vazia na bancada (cinco chapas de cobre dão cinco) ou na prensa com o novo molde de Cápsula
  de Munição (um lingote dá duas, 2400 de energia); o Casull na prancheta com a planta de Projéteis Comuns (quatro
  cápsulas, pólvora e pepita de chumbo dão quatro); o molde pela planta de moldes.
- **Desvios:**
  - no IE de hoje as qualidades só aparecem na dica: nada as aplica. Aqui elas valem (espera, barulho e o atributo de
    sorte), como valiam no IE antigo, e já no revólver recém-montado;
  - os revólveres especiais do IE (os de quem ajudou o IE, baixados do GitHub dele pelo UUID de quem fabrica) e a
    receita que troca o visual deles (`revolver_cycle`) não vieram: dependem de baixar dados na hora; o cano curto e a
    animação de girar o revólver são só deles e também ficaram de fora;
  - o cartucho guarda os dados dele nos componentes da própria pilha, que o tiro leva inteira; no IE eram dados
    soltos à parte;
  - o tambor e as melhorias moram juntos dentro do item (melhorias primeiro); no IE as melhorias vinham depois das
    câmaras.
- **Receitas**: o revólver, as três peças, a cápsula e a planta de Projéteis Comuns, da bancada do IE; a cápsula da
  prensa; o Casull e o molde, da prancheta. O carregador rápido, a cápsula de cartucho de escopeta e as outras balas
  vêm na 8g.
- **Livro**: capítulo «Revólver» na aba Steel, saindo da furadeira, com o texto do manual do IE (o do revólver e o dos
  cartuchos) e as receitas.
- Provas: `RevolverGameTest` (10: o Casull tira 10 do aldeão, deixa a cápsula e gira o tambor, com a espera; a
  cabeça só em quem é alto; a câmara vazia estala; o barulho chama o zumbi; o tambor só aceita cartucho, um por
  câmara, e a casa da barra fica travada; a montagem junta as qualidades e elas valem; o nome e a cor das peças; as
  duas casas da prancheta; a rodinha; a prensa e as plantas). Fotos: o revólver na mão com o tambor no canto, a tela
  do tambor, em terceira pessoa apontando e num suporte, de lado. A prova do disco da serra (8e) falhava uma vez em quatro: sem o disco
  o arame às vezes fere quem tenta, e o jogador de mentira sem conexão não aguenta o golpe; agora é outro jogador.

### Fatia 8g — munição, carregador rápido, melhorias do revólver e luneta ✅

- **Cartuchos** (`Bullets`, com os números de fábrica da configuração do IE):
  - **perfurante**: 10, num tipo de dano que atravessa a armadura (`bypasses_armor`);
  - **chumbinho**: dez bagos de 2 em cone, que não esperam a invulnerabilidade uns dos outros; a cada bago, 15% de
    chance de deixar sem escudo por 5 segundos o jogador que se defende;
  - **explosivo**: não fere; explode com força 2 no acerto, num tiro que cai (gravidade 0,05, perde 10% por tique), com
    o baque surdo no disparo;
  - **prata**: 10, uma vez e meia nos mortos-vivos;
  - **sopro de dragão**: trinta fagulhas acesas de 1 que vão só 10 tiques e põem fogo por 3 segundos;
  - **frasco**: 1, e a poção que leva — a comum só no acertado, a de arremesso em volta (com a conta de distância do
    IE), a persistente deixa a nuvem; na bancada, cartucho e poção juntos enchem o frasco, com nome próprio para o de
    arremesso e o prolongado e a dica de efeitos do jogo (a duração a um quarto, como o IE escrevia);
  - **sinalizador**: estoura aos 40 tiques, desce devagar soltando faíscas da cor dele e some aos 400; antes de
    estourar, põe fogo em quem acerta (8 segundos) ou no bloco do lado. A cor de fábrica é a do IE; na bancada, com
    corantes, se tinge pela mistura de cores do IE;
  - **fogos**: o foguete sobre o estojo vazio, na bancada, guarda o voo e as estrelas; o disparo lança o foguete a 1,6;
  - **teleguiado**: 10, e passados 5 tiques vira 25% por tique para o mais perto (20 blocos) que não seja aliado — nem
    quem atirou, nem do time dele, nem os bichos dele ou do time;
  - **matilha**: 4 no acerto, e daí seis tiros teleguiados de 8 que perseguem o acertado; os lobos de quem atirou num
    raio de 32 ganham velocidade e força II por 10 segundos e vão atrás do alvo.
- **Estojo vazio**: na bancada (papel, corante vermelho e chapa de cobre dão três) e na envasadora (o molde de cápsula,
  três pepitas de cobre e 250 CL de resina fenólica dão dois).
- **Carregador rápido** (`SpeedloaderItem`): oito câmaras, que se enchem pela tela do tambor (o mesmo do revólver, com
  o desenho no canto e na dica) ou na bancada, com os cartuchos em volta dele (`SpeedloaderLoadRecipe`). Com o tambor
  sem cartucho nenhum, o disparo usa o primeiro carregador cheio do inventário: as cápsulas caem no chão, os cartuchos
  entram, o carregador esvazia e o revólver fica 3 segundos na recarga, com o som só para quem recarrega. As câmaras do
  carregador estendido ficam como estão.
- **Melhorias**: baioneta (6 de dano corpo a corpo), carregador estendido (mais 6 câmaras; uma só), válvulas
  amplificadoras (os tiros dão choque) e a luneta de precisão (serve ao revólver e, na 8h, ao canhão elétrico).
- **Luneta** (`ZoomClient`): com a luneta na mão, a tecla do zoom (de fábrica o botão do meio do mouse, como no IE; ela
  dispara junto com o pegar bloco, como lá) liga e desliga; ligada, o campo de visão vai a 1/3,2, 1/2,5, 1/2 ou 1/1,6, a
  rodinha passa pelos degraus, o mouse fica mais lento na conta do IE (fora da câmera cinematográfica), o revólver some
  da vista em primeira pessoa e a cruz da mira dá lugar à luneta do IE, com a régua dos degraus e o aumento escrito.
  Sem a luneta na mão, desliga.
- **Plantas**: a de Projéteis Comuns faz também o perfurante (com a pepita de netherite também), o chumbinho e a
  prata; a nova planta de Projéteis Especiais faz o sopro de dragão, o explosivo, os sinalizadores vermelho, verde e
  amarelo, o frasco, o teleguiado e a matilha. As duas plantas de projéteis entram na aba do criativo (a de comuns
  faltava desde a 8f).
- **Desvios:**
  - no IE o frasco lê os dados dele num componente próprio, mas a receita de encher e a envasadora escrevem o
    componente de poção do jogo — e o cartucho do IE nunca leva efeito nenhum. Aqui o frasco lê o componente de poção
    do jogo, e o tipo (de arremesso ou prolongado) vai num componente novo, `potion_bullet_kind`;
  - as receitas da envasadora que enchem o frasco com poção líquida vieram na 8w;
  - a cor do sinalizador vai no componente de cor tingida do jogo e a receita de tingir é a do jogo (`crafting_dye`),
    que faz a mesma mistura do `FlareBulletColorRecipe`; as plantas verde e amarela trazem a cor convertida. Para
    isso, o resultado de planta passou a levar componentes, e o livro mostra os três sinalizadores com a cor certa;
  - a planta de Projéteis Especiais, que no IE se compra do armeiro, por enquanto só vem do modo criativo (o armeiro
    vem na 8q — e veio: o espingardeiro a vende no nível 3);
  - o `wolfpack_part` do IE não é cartucho: os seis tiros da matilha ferem sozinhos com o tipo de dano da matilha;
  - na 26.4 a espera entre golpes dos bichos mudou de campo (`damageCooldownTime`); zerar o campo antigo, como o IE
    faz, não fazia nada, e os bagos do chumbinho e as fagulhas não se somavam. O `resetHurt` zera o campo novo;
  - mantidos do IE, de propósito: o ângulo da roda da matilha tomado em radianos (0, 60, 120… como radianos), com o
    eixo sem normalizar; a nuvem da poção persistente com os efeitos dobrados; as faíscas do sinalizador; e os tiros
    trocados (sinalizador, teleguiado, fogos) que não levam o choque das válvulas.
- **Livro**: o capítulo «Revólver» ganhou o carregador rápido, a luneta, a baioneta, o carregador estendido e as
  válvulas; os cartuchos foram para um capítulo novo, «Cartuchos de Revólver», saindo do revólver, com o texto do
  manual do IE e as receitas de toda a munição.
- Provas: `AmmoGameTest` (12: o perfurante atravessa o diamante e as etiquetas de dano; a prata nos mortos-vivos; os
  cones do chumbinho e do sopro de dragão, bago atrás de bago e o fogo; a explosão e o tiro que cai; o frasco na
  bancada e as três poções no acerto; o sinalizador tingido, as cores das plantas e o fogo no acerto; o teleguiado que
  poupa o lobo; a matilha em seis e os lobos açulados; os fogos; o carregador na bancada; a recarga pelo carregador; as
  quatro melhorias; as plantas). A prova de contagem da envasadora passou a 28 receitas (o estojo). Fotos: o revólver
  no suporte com a baioneta e o carregador estendido; o sinalizador verde estourado; a munição na barra (o frasco com a
  cor da poção, o sinalizador com a dele) e o carregador rápido na mão com o tambor no canto; o revólver com a luneta e
  as válvulas na mão; e a vista pela luneta, com a régua em 1,6×.

### Fatia 8h — canhão elétrico ✅

- **Canhão elétrico** (`RailgunItem`): guarda 8.000 Flux e gasta 800 por disparo; carrega na estação de carga (baixa
  tensão). Com energia e munição, o uso começa com o zumbido da carga (o rápido se ela leva até 1 segundo); a carga leva
  40 tiques, divididos por 1 mais a velocidade das melhorias, e daí em diante solta faíscas de vez em quando. Soltado
  depois da carga, lança uma unidade da munição a 20 blocos por tique, sem desvio, com o estalo do disparo. O braço que
  segura o canhão vai erguido, e o quadro no canto da mão mostra a munição da vez e a carga de 00 a 99.
- **Munição** (`RailgunProjectiles`, na ordem e com as cores do IE): vareta de ferro 16, de alumínio 10, de aço 24, de
  netherite 30 e eletrodo de grafite 30, cada uma com a gravidade dela; no bloco, 25% de chance de se partir, e senão
  fica cravada para ser apanhada. As exóticas: a vareta de blaze (10, põe 5 segundos de fogo e sempre se parte), a de
  breeze (16, o dobro no breeze, a rajada de vento no acerto, sempre se parte), a vareta do End (10, o dobro no
  enderman, que fica 10 segundos atordoado e não se teleporta), o disco de serra (sai como disco), o tridente (sai como
  tridente e gasta 1 de durabilidade) e a pérola do Ender (sai como pérola, mais longe).
- **A busca da munição** (`findAmmo`): a casa guardada, se ainda tiver munição; senão a outra mão, a mão do canhão e o
  inventário. Agachado, a rodinha passa à próxima casa com munição, para frente ou para trás, dando a volta; a tecla de
  trocar a lâmina da serra serve também ao canhão e passou a se chamar «Trocar a lâmina ou a munição».
- **Disco de serra** (`SawbladeShot`): fere 12 e atravessa: passa por quatro e some no quinto (que ainda leva o
  golpe); cada acerto, em bicho ou em bloco, gasta 5% da lâmina. Gira no ar, crava onde bate e se apanha de volta.
- **Melhorias**: os dissipadores avançados (velocidade 1: a carga cai para 20 tiques) e a luneta da 8g (o zoom com os
  oito degraus do IE). Na malha, a luneta e os dissipadores aparecem, e o cano perde a tampa de cima com os dissipadores.
- **Tipos de dano**: `railgun` (atravessa a armadura) e `railgun_turret`, `sawblade` (atravessa a armadura) e
  `sawblade_turret`, todos de projétil; o da torreta vale quando quem atirou não é um jogador (ou é um jogador de
  mentira).
- **Desvios:**
  - o tiro comum do IE cala o som de bater no chão (`setSoundEvent(EMPTY)`); o Nexus não tinha isso e os tiros do
    revólver também batiam com o som da flecha. Agora o primeiro pouso de todo projétil do Steelworks é calado;
  - o disco de serra disparado sem jogador (uma torreta) quebraria o jogo no IE; aqui sai o tiro comum;
  - a vareta em voo se desenha com a luz do lugar, num tipo de desenho com normal (no IE só cor e luz);
  - os textos que o IE não tem — as legendas dos dois zumbidos de carga, a mensagem de morte do canhão da torreta e as
    duas do disco — são do Nexus;
  - mantidos do IE, de propósito: a vareta do End com o tipo de dano da torreta quando quem atirou está por perto (e
    de projétil: o enderman não leva dano dela, só fica atordoado); e a casa 0 da munição achada na outra mão e lida
    depois como a mão principal;
  - ficam de fora: as conquistas do canhão e os efeitos de shader; os ajustes do canhão na mão do Fuzileiro vieram
    com ele, na 8s.
- **Livro**: capítulo novo, «Canhão Elétrico», saindo do revólver, com o texto do manual do IE (800 Flux por disparo,
  8.000 guardados) e as receitas do canhão, do cabo de madeira, dos dissipadores e da luneta. O «Capacitor Portátil»
  do IE (a mochila de energia) se chama aqui Mochila Acumuladora, e vem na 8l.
- Provas: `RailgunGameTest` (8: a carga e o disparo, os 800 Flux e a estação que aceita o canhão; as melhorias; a busca
  da munição e a rodinha; o dano de cada vareta e as etiquetas de dano; a vareta de blaze; o disco que atravessa quatro
  e some no quinto, e o desgaste; a vareta do End no enderman e as contas da de breeze; o tridente e a pérola). Fotos:
  o canhão na mão com o quadro e as varetas de aço; carregando; a vareta e o disco em voo; em terceira pessoa; e no
  suporte, o comum e o com a luneta e os dissipadores.

### Fatia 8i — lança-químicos ✅

- **Lança-químicos** (`ChemthrowerItem`): o tanque leva 2.000 CL de qualquer fluido, líquido ou gás (4.000 com o tanque
  grande), e os canos o enchem como enchem a furadeira. Segurando o uso, lança oito gotas por tique do fluido do tanque e,
  ao soltar, perde 10 CL por tique de uso; sem fluido para o tempo de uso, o jato para. As gotas saem com o espalhamento
  do IE (0,15 no líquido, 0,25 no gás) e o alcance (1 e 0,5); no ar, o jato empurra quem atira para trás. Agachado, o uso
  liga e desliga a chama piloto, que acende só os fluidos inflamáveis (creosoto, biodiesel, etanol e acetaldeído). O
  barulho do jato, com e sem chama, toca a cada quatro tiques. O braço que segura vai na pose da furadeira.
- **Melhorias**: o tanque grande da 8d; o **Bocal Focado** (espalhamento 0,025 e +0,25 de alcance); e o **Multitanque**,
  que guarda mais dois fluidos — agachado, a rodinha (ou a tecla de troca) gira os três tanques — e não entra com o
  tanque grande. Na malha, o tanque grande e o multitanque aparecem.
- **O quadro no canto da mão**: o mostrador do IE, com o ponteiro do tanque (que desce enquanto o jato dura), a chama
  piloto acesa ou apagada e a etiqueta com o nome do fluido.
- **As gotas** (`ChemthrowerShot`): caem como o fluido (gás pela metade; o que é mais leve que o ar cai para cima),
  pegam fogo na lava e no fogo se forem inflamáveis e se desenham com a textura e a cor do fluido, brilhando quando
  acesas. Cada fluido faz uma coisa (`ChemthrowerEffects`): a água apaga quem queima, afoga um pouco o blaze e o
  enderman (3 de dano), endurece o pó de concreto e apaga o fogo da face atingida; o concreto líquido, com oito gotas
  num bloco vazio, vira **Concreto de Secagem Rápida**, e no bicho endurece onde ele está e lhe dá pés de concreto sem
  prazo; o herbicida tira folhas, faz da grama e da terra arada terra e leva a planta de cima; o creosoto deixa o alvo
  inflamável I, o biodiesel inflamável II, a resina fenólica pegajoso II e o ácido de redstone condutivo II, todos por 7
  segundos, e o ácido ainda envelhece o cobre. Sem efeito próprio, o fluido acima de 500 K queima como lava, e acima de
  1000 K põe fogo.
- **Efeitos novos** (`SWEffects`): **Inflamável** (dano de fogo ×1,5 no I, ×2 no II, ×(1,5 + n²/2) em geral),
  **Condutivo** (o mesmo para o choque: a bobina de Tesla, os fios e o arame farpado, juntados no rótulo
  `industrialnexus:electric`) e **Pegajoso** (por nível, −20% de velocidade e 0,2 a menos no pulo).
- **Blocos de fluido**: como no IE, entrar no creosoto ou no biodiesel deixa inflamável, no etanol ou no acetaldeído dá
  náusea, no concreto líquido lentidão IV, no ácido de redstone condutivo e na resina fenólica pegajoso.
- **Concreto de Secagem Rápida**: a bola de 198 triângulos do IE, desenhada por um modelo de malha próprio
  (`ObjBlockModel`, `fabric:type industrialnexus:obj`, com as faces escritas pelo gerador no próprio modelo); quebra
  com qualquer coisa e não deixa nada. O mesmo modelo serve de item, com as poses do IE.
- **Rótulos `c:` de fluido**: creosoto, etanol, concreto, herbicida, ácido de redstone, acetaldeído, resina fenólica,
  óleo vegetal e gasoso, com os fluidos do Nexus.
- **Desvios:**
  - o dano maior de inflamável e condutivo entra onde o NeoForge solta o `LivingDamageEvent.Pre` (depois da armadura e
    da proteção, antes da absorção), por um mixin no `actuallyHurt`; o pulo pegajoso, no fim do `jumpFromGround`, onde
    o NeoForge solta o `LivingJumpEvent`;
  - o IE deixa o próximo jato ferir mais cedo (`invulnerableTime *= 0.75`); na 26.4 a espera dos vivos é o
    `damageCooldownTime`, e é ele que encurta;
  - o rótulo gasoso do IE só tem o acetaldeído; aqui entram também os gases do Industrial Core (ar, biogás, vapor,
    vapor superaquecido, oxigênio, hidrogênio e deutério), que saem como gás;
  - os efeitos dos blocos de fluido valem também nos fluidos que o Industrial Core divide com o Steelworks (são os
    mesmos blocos);
  - como as bolas de neve do vanilla, a gota não se desenha nos dois primeiros tiques perto da câmara: recém-saída, um
    palmo abaixo dos olhos, ela cobria a tela;
  - mantido do IE, de propósito: a gota que bate num bloco faz o efeito duas vezes no mesmo tique (a batida da flecha e
    a do teste de bloco da gota); e o concreto que só vira bloco com oito gotas no mesmo bloco;
  - ficam de fora as conquistas e a torreta química (vem na 8p); o biodiesel de alto cetano e a poção líquida vieram
    na 8w.
- **Livro**: capítulo novo, «Lança-Químicos», saindo do canhão elétrico, com o texto do manual do IE e as receitas do
  lança-químicos, do tanque grande, do bocal e do multitanque. A tecla de troca passou a se chamar «Trocar a lâmina, a
  munição ou o tanque».
- Provas: `ChemthrowerGameTest` (10: o jato de oito gotas e os 10 CL por tique, a chama piloto agachado; só o
  inflamável acende, e a gravidade do líquido e do gás; o tanque, o tanque grande, o bocal, o multitanque e a rodinha;
  a água que apaga, afoga o blaze, endurece o pó e apaga o fogo; o jato de verdade que apaga o zumbi em chamas; o
  concreto que endurece com oito gotas e dá pés de concreto; o herbicida; as marcas de cada fluido e o cobre; o dano
  maior e o pulo pegajoso; os blocos de fluido). As provas de acerto do canhão elétrico (8h) falhavam de vez em quando:
  a prova da carga apagava toda vareta a 40 blocos, também as das arenas do lado, disparadas no mesmo tique; agora só
  apaga as do seu jogador, e as de acerto esperam o acerto em vez de olhar o tique 4. Fotos: o lança-químicos na mão com o quadro e
  os três efeitos novos; o jato aceso; em terceira pessoa; no suporte, com o tanque grande e com o multitanque e o bocal;
  e o concreto de secagem rápida.

### Fatia 8j — gancho do engenheiro ✅

- **Gancho do Engenheiro** (`SkyhookItem`): 5 de dano e −2,4 de velocidade de golpe, como uma arma; duas casas de
  melhoria na prancheta. Segurando o uso, o fio que os olhos cruzarem (de um tique para o outro, ou onde estão) pendura
  o jogador num gancho invisível (`SkylineHook`), no ponto do fio mais perto dos olhos. O botão pode ser solto na
  viagem; usar de novo, agachar, um dano no próprio gancho ou largar o gancho da mão soltam o fio, e o gancho esfria dez
  tiques. Agachado, o uso liga e desliga o limite de velocidade (0,25 bloco por tique; sem ele, até 2,5), com o aviso
  na barra e a linha na dica.
- **A física do IE**: o gancho corre pela catenária do fio; sem tecla, a gravidade o puxa ao longo da curva (com a força
  centrípeta), e as teclas de andar o levam para o lado em que o jogador olha, mais devagar na subida forte. No fim do
  fio, segue pelo fio daquela ponta que mais se alinha com o olhar, com a velocidade convertida; sem outro fio, solta.
  Quem solta sai com a velocidade do gancho, caindo se ele descia. Agarrar o fio caindo dói como queda, a 40%. A
  distância vai para a estatística «Distância de gancho», e o som do gancho no fio cresce com a velocidade.
- **Melhorias**: o **Motor de Alto Torque** põe a inclinação pela metade; a **Empunhadura Isolada** segura o choque de
  fio desencapado de quem vai pendurado ou segura o uso (só o do fio: o da bobina de Tesla passa); os **Ganchos de
  Impacto Pesado**, de netherite, fazem o golpe de quem cai crescer como o da maça (4 por bloco até 3, 2 até 8, 1 dali
  em diante) e zeram a queda depois do golpe.
- **Desenho**: o jogador pendurado vai de pé, não sentado (o `AvatarRendererMixin` desliga o `isPassenger` do estado
  quando o veículo é o gancho), e o gancho não se desenha.
- **Rede**: a cada cinco tiques o servidor manda ao jogador pendurado o fio, a ponta, a posição e a velocidade
  (`SkyhookSyncPayload`); o cliente roda a mesma física no meio, com os fios que já conhece (`ClientWires`).
- **Desvios:**
  - o servidor da 26.4 não recebe as teclas de quem vai montado; o gancho lê o último pacote de teclas
    (`getLastClientInput`), como o vanilla monta o vetor de andar;
  - quem solta fica onde estava pendurado (`getDismountLocationForPassenger`); no IE o vanilla o punha em cima do
    gancho e o cliente o puxava de volta;
  - sem o `resetFloatingState` do IE: a 26.4 já não expulsa por voo quem vai montado;
  - no servidor, a soltura (posição, velocidade, queda, gancho esfriando) corre na hora, e não no tique seguinte; o
    estado final do gancho é o mesmo;
  - o limite de velocidade lê o componente com padrão desligado, em vez de um componente padrão no item;
  - fica de fora a conquista.
- **Mantido do IE, de propósito:**
  - a velocidade do gancho guarda o y e o z trocados (pesa na velocidade de quem solta);
  - o teste de espaço do jogador pendurado soma a posição do gancho duas vezes e olha um lugar longe dali, de modo que
    quase nunca acha bloco; e as formas de bloco entram duas vezes (as do IE, que pulam as casas do conector, e as do
    vanilla, que não pulam);
  - ao agarrar, o deslocamento de cada ponta do fio vai somado à outra (só pesa no ponto em que se pega o fio);
  - o jogador que solta o fio agachando continua com o gancho preso no estado até usar de novo: o primeiro uso depois
    disso só limpa.
- **Livro**: capítulo novo, «Gancho do Engenheiro», saindo do lança-químicos, com o texto do manual do IE e as receitas
  do gancho, da empunhadura de madeira e das três melhorias.
- Provas: `SkyhookGameTest` (6: pegar o fio com os olhos, pendurado embaixo dele, soltar o botão e seguir, usar de
  novo e soltar esfriando, o dano no gancho; a gravidade que leva até a ponta de baixo, solta ali e conta a
  distância; o cruzamento que segue o olhar e a ponta sem fio que solta; o limite de velocidade agachado e a
  velocidade que para em 0,25; a queda que dói ao agarrar, num zumbi, e a conta da altura pela velocidade; as três
  melhorias, só do gancho, o motor, a maça e a empunhadura). O gancho deixou de ser `noSave`: na 26.4 o servidor não
  deixa montar entidade que não se salva (o IE também não o marcava). Fotos: o gancho na mão; o jogador pendurado num
  fio de cobre, de frente e de costas.

### Fatia 8k — escudo de placas pesadas ✅

- **Escudo de Placas Pesadas** (`PlatedShieldItem`): apara como o escudo de madeira (o componente de bloqueio da 26.4,
  copiado do vanilla: 90° para cada lado, cinco tiques para erguer, o machado o derruba), com 1.024 de durabilidade,
  conserto com aço, a mão secundária e a etiqueta `c:tools/shield`; duas casas de melhoria na prancheta.
- **Lâmpada de Clarão**: o golpe de 3 ou mais, aparado pela frente, ofusca os vivos num cone de 45° para cada lado e
  nove blocos à frente (`getTargetsInCone`, a partir de um bloco atrás do jogador): «Ofuscado» II por 100 tiques
  (15% mais lento por nível, 30% no II), e o bicho perde o alvo. No cliente, a vista do ofuscado fica branca e curta e volta a abrir no último
  segundo (`FogRendererMixin`, a conta do `onFogUpdate`).
- **Emissores de Choque**: o projétil aparado some e o golpe vai a zero; quem bateu a menos de dois blocos leva 1 de
  choque da bobina, que o traje de Faraday segura; com faísca.
- **Recarga e carga**: a lâmpada e os emissores esfriam 40 tiques cada; fora da mão, ou na mão sem aparar, cada tique
  gasta 10 Flux da carga, que é de 3.200 Flux só com um deles (sem eles o escudo não tem carga). A recarga e a casa da
  luva vão no mesmo mapa das melhorias (`ToolUpgrades`), como o `UPGRADE_DATA` do IE.
- **Luva Magnética**: a tecla «Luva Magnética do Escudo» (de fábrica o S, como no IE; tem de levar dois toques em sete
  tiques) traz o escudo com luva do inventário para a mão secundária, guardando a casa (`MagnetEquipPayload`), e com o
  escudo na mão devolve-o à casa. Sem o escudo na mão, pede cada escudo com luva que achar, como o IE (o último fica).
- **Desenho** (`ShieldRenderer`): a malha do IE, com a lâmpada e os emissores só com as melhorias, na camada
  translúcida. Aparando, a pose de cada mão do `handlePerspective` do IE; na tela, o giro `right_rotation` do modelo do
  IE, que a 26.4 não lê no JSON. O modelo do item sabe quem o segura (`ItemModelUnbaked`, como o do canhão).
- **Mostrador**: com alguma melhoria, a base no canto da mão do escudo, a lâmpada e os emissores, cobertos de cima para
  baixo enquanto esfriam (`renderShieldOverlay`).
- **Desvios:**
  - o escudo é um item comum com o componente de bloqueio, e não uma extensão do escudo do vanilla (a 26.4 já não tem
    classe de escudo com comportamento);
  - o golpe aparado chega ao escudo logo antes do `actuallyHurt` (`LivingEntityMixin`), e não dentro dele, onde o
    NeoForge solta o `LivingDamageEvent.Pre`: o dano de antes do escudo, a espera de dano e o zero do projétil saem
    iguais;
  - a tecla da luva detecta os dois toques pela própria tecla; o IE lia a tecla de andar para trás (as duas no S de
    fábrica), de modo que só muda para quem trocar uma delas;
  - fica de fora o tom do escudo (os sombreadores ficam para o fim) e a legenda deslocada com o mostrador.
- **Corrigido de passagem** (da 8i): o inflamável e o condutivo não aumentavam o dano do jogador, porque o
  `actuallyHurt` do jogador não chama o dos vivos; o `PlayerMixin` aplica a mesma conta no mesmo ponto. E «rato» virou
  «mouse» nas páginas do livro e nos comentários (era português de Portugal).
- **Livro**: capítulo novo, «Escudo de Placas Pesadas», saindo do gancho, com o texto do manual do IE, uma página da
  carga e da recarga, e as receitas do escudo e das três melhorias.
- Provas: `ShieldGameTest` (7: o escudo que apara pela frente e se gasta, e fere pelas costas; a lâmpada que ofusca o
  cone, tira o alvo, esfria e não acende com golpe fraco, e as bordas do cone; os emissores que dão choque de perto, não
  de longe, e desmancham a flecha; a carga só com a lâmpada ou os emissores, os 10 Flux por tique e a recarga parada
  aparando; a luva que traz e devolve; as melhorias só do escudo; o inflamável no jogador). Para levar dano, o jogador
  de mentira tem a ligação dada por carregada (`handleAcceptPlayerLoad`) e perde a invulnerabilidade do criativo.
  Fotos: o escudo na mão secundária com o mostrador (a lâmpada pela metade, esfriando); aparando, em primeira pessoa e
  de frente; de frente sem aparar; e a vista branca do ofuscado. A coisa que boiava perto do fio na foto do gancho na mão
  (8j) é o suporte de armadura invisível da cena da furadeira, com a ferramenta na mão: sobra da cena, não defeito.

### Fatia 8l — mochila acumuladora ✅

- **Mochila Acumuladora** (`PowerpackItem`): veste-se no peito (usar na mão veste, só com o peito livre; não troca) e
  leva na prancheta um capacitor (BT, MT, AT ou o criativo), um estandarte e duas melhorias, nas posições do IE. A
  energia fica no capacitor, como no IE: a capacidade é a dele (100.000, 1.000.000 ou 4.000.000 Flux) e o que entra vai
  para o componente do capacitor, que sai da mochila carregado. O criativo entra na casa mas, como no IE (o item dele não
  tem energia), a mochila com ele não faz nada.
- **Carga**: a cada tique, cada peça de equipamento (as mãos e a armadura) recebe até 256 Flux, fora outra mochila e os
  blocos (o capacitor na mão). A mochila se carrega como as outras ferramentas, na estação de carga.
- **Carregador por Indução**: de quatro em quatro tiques, o inventário todo também, fora a casa escolhida (essa já vai
  pela mão). Como no IE, usa o mesmo limite de 256 por peça; a constante de 8 do IE para a indução não é usada por ele.
- **Antena de Carga**: com os pés no chão (ou num carrinho nos trilhos), prende-se ao fio desencapado pouco inclinado
  (menos de 0,5 de subida por bloco) que passa no bloco quatro acima dos pés, e tira dele 32 Flux por tique, da fonte da
  rede com mais para dar; solta quando a ponta (2,5 acima dos pés) passa das pontas do fio ou fica a mais de √8 dele.
  Todos os clientes ficam sabendo (`PowerpackAntennaPayload`), para curvar a antena até o fio. O carrinho a mais de dois
  blocos por tique que prende a antena tira 4.096 Flux da rede, chama um relâmpago e deixa dois rastros de fogo.
- **Eletroímã Portátil**: os itens soltos num raio de seis blocos, sem espera para apanhar e sem marca de outro ímã, vêm
  na direção do jogador (0,2 da distância, limitada a um bloco só do lado positivo, como no eletroímã), 8 Flux cada um
  por tique; o primeiro puxão faz o som do eletroímã e marca o item com o jogador.
- **Bobina de Tesla em Miniatura**: quem bate de menos de dois blocos leva um choque de meia força de 2 a 5 (o traje de
  Faraday segura) e fica atordoado por 60 tiques, com faísca; 1.024 Flux por choque. Não entra com a antena.
- **Peitoral**: a mochila prende num peitoral na bancada (`PowerpackAttachRecipe`) e o peitoral sozinho a solta,
  devolvendo a mochila na grade. Presa, trabalha a cada tique do jogador (`PlayerMixin`), e a dica do peitoral mostra a
  mochila, a carga e o aviso de que presa ela não se carrega. A etiqueta `industrialnexus:powerpack/forbid_attach`
  barra peitorais, como a do IE.
- **Desenho** (`PowerpackRenderer`, `PowerpackLayer`): a malha do IE, com a antena, a indução e a bobina só com as
  melhorias, na camada translúcida. Nas costas, virada como no `ModelPowerpack` do IE (um pouco curvada com o jogador
  agachado), com o mastro e o pano do estandarte; um cabo de cobre da mochila até cada mão que segura uma ferramenta de
  energia, seguindo o braço; e a antena, de pé ou curvada até o fio.
- **Mantido do IE de propósito**: o pano do estandarte só desenha os padrões, sem a cor de fundo (o IE da 1.21 calcula a
  cor de fundo e não a usa, porque a lista de padrões não a traz mais); o ímã que gasta o resto quando falta para os
  8 Flux.
- **Desvios:**
  - a energia das ferramentas tem tensão no Nexus: a mochila é de baixa tensão (para a estação de carga a carregar) e
    carrega as peças como a estação, na baixa; ferramentas de tensão maior ficam de fora;
  - a antena tira da fonte da rede do Craft Energy fora do tique da rede (`drawPower`); com geradores que não guardam
    nada, os 32 Flux saem da sobra do tique;
  - sem o mundo dos acessórios (o `curios` do IE): a mochila vai só no peito ou presa ao peitoral;
  - o peitoral (na 26.4 não há `ArmorItem`) é o que se veste no peito e dá armadura; a mochila presa volta ao
    peitoral só quando muda (o IE gravava todo tique);
  - a casa de filtro da prancheta guarda um só (`IESlot.WithPredicate`), o que vale também para a ponta da furadeira;
  - ficam de fora as conquistas, o pano grande dos sombreadores e a casa do estandarte para sombreadores.
- **No núcleo** (Craft Energy): `EnergyItem` ganhou `storedEnergy`/`setStoredEnergy`, que por padrão leem e gravam o
  componente do próprio item; a mochila os sobrescreve para usar o capacitor.
- **Livro**: capítulo novo, «Mochila Acumuladora», saindo do escudo, com o texto do manual do IE e as receitas da
  mochila e das quatro melhorias.
- Provas: `PowerpackGameTest` (8: a energia no capacitor, sem capacitor ou com o criativo nada, e as casas da prancheta;
  as melhorias, a antena e a bobina que não entram juntas; vestir pelo uso, os 256 Flux em cada mão e o inventário e o
  capacitor de fora; a indução de quatro em quatro tiques, fora a casa escolhida; prender ao peitoral e soltar, a élitra
  recusada, e a mochila presa que trabalha e guarda a carga no peitoral; o ímã que puxa e marca, e deixa o item com
  espera ou de outro ímã; o choque de perto, nada de longe nem sem carga; a antena que se prende ao fio, tira 32 Flux
  por tique e solta longe dele). O contador de tiques do jogador sobe no `commonTick` do nível e não no `doTick`, de
  modo que a prova da indução o avança à mão.
  Fotos: a mochila nas costas com a antena, a indução e o estandarte, um cabo até cada mão (o escudo e o canhão de
  trilhos); de frente; agachado, com a mochila curvada; de três quartos (a câmara virada com a cabeça e o corpo
  parado), com o pano do estandarte de lado; e debaixo do fio do gancho, de costas e de frente, com a antena curvada
  até ele. A primeira corrida mostrou o mastro sem o pano: o material do pano usa UV absoluto no IE (o V da malha vai
  cru para o rosto do escudo), e a leitura do OBJ virava o V, caindo no fundo vazio da textura; o pano agora usa o
  `drawAbsoluteUv` do `ObjMesh`.

### Fatia 8m — itens pequenos (1ª parte: galão, protetor de ouvido e planador)

- **Galão** (`JerrycanItem`): 10.000 mB de qualquer fluido, no tanque que canos, tanques e máquinas veem
  (`FluidStorage.ITEM`); a dica mostra o fluido e quanto. Usado num bloco sem tanque, despeja um balde na casa da
  face (`Utils.placeFluidBlock`: só com um balde inteiro; onde a água evapora, ela some com fumaça e o balde se
  perde, como no IE; num bloco que aceita água, ela entra nele; o resto quebra o que for frágil). Não recolhe fluido do
  mundo.
- **Fluido como ingrediente** (`FluidStackIngredient`, `industrialnexus:fluid_stack`, o `IngredientFluidStack` do IE):
  as 15 receitas de bancada do IE que pedem um balde de fluido (capacitores, concreto, fertilizante, papel, tocha,
  madeira tratada…) aceitam o balde ou o galão com ao menos 1.000 mB; o balde volta vazio e o galão volta com 1.000 mB
  a menos. O gerador escreve o ingrediente no lugar do balde, e o livro o mostra como o balde do fluido. Com isso entra
  o **Alvaiade** (`lead_white`: etanol, três carnes podres e pó de chumbo dão 16 tinturas brancas), que faltava por
  não haver balde de etanol na receita.
- **Encher pela bancada** (`JerrycanRefillRecipe`): o galão com fluido e outro recipiente que não esteja cheio e aceite
  o fluido (a furadeira, a serra, o lança-químicos, um balde vazio…) dão o recipiente com o que coube; o galão fica na
  grade com isso a menos. Um terceiro item desfaz o par.
- **Ácido de redstone** pela bancada (`redstone_acid`: quatro pós de redstone e um balde de água).
- **Protetor de Ouvido** (`EarmuffsItem`): na cabeça, ou preso num capacete, abafa no cliente os sons das categorias
  marcadas (`EarmuffsClient` e `SoundEngineMixin`, como o `EarmuffHandler` e o mixin do IE): o som começa e é refeito
  com o volume que fica (10% de fábrica, nunca abaixo de 5%). Tinge-se como a armadura de couro (a receita de tingir do
  jogo) e a dica mostra a cor. Na bancada, com um capacete (o que se veste na cabeça e dá armadura: o casco de tartaruga
  entra, a abóbora não), fica preso (`EarmuffsAttachRecipe`); o capacete sozinho solta e devolve o protetor, e a dica
  do capacete mostra o nome dele.
- **Ajuste na prancheta** (`ConfigurableTool`, o `IConfigurableTool` do IE): a ferramenta que se ajusta entra na
  casa da esquerda e esconde as entradas; a tela mostra as caixinhas (o `GuiButtonCheckbox`) e as barras (o
  `GuiSliderIE`) nas posições do IE, muda a pilha na hora e manda o mesmo ao servidor (`ToolConfigPayload`, que só
  vale para a ferramenta da primeira casa do menu aberto). O protetor tem as sete categorias e o limiar de ruído.
- **Planador Dobrável** (`GliderItem`): 216 de durabilidade, conserta-se com tecido de cânhamo, veste-se no peito
  (usar na mão veste só com o peito livre) e plana como o élitro (o componente de planar do jogo). O desgaste é o do
  IE (`elytraFlightTick`, que no NeoForge toma o lugar do do élitro; aqui um gancho no `updateFallFlying`): a cada
  meio segundo vê a velocidade; acima de 1,5 bloco por tique avisa na barra e, de três em três segundos, range; a cada
  segundo gasta 1, ou 3 quando rápido, com um a mais se chegou ao fim. Quase quebrado não plana mais.
- **Desenho** (`WornGearLayer`, o `IEBipedLayerRenderer`): em todo bicho de corpo humano, no suporte de armadura e no
  jogador, o protetor (a armação e as conchas tingidas, no modelo do IE) e o planador (a mochila dobrada e, planando, a
  asa aberta com a armação, translúcida). O item do protetor fica invisível na cabeça (a pose `head` do IE, de escala
  zero), porque quem desenha é a camada.
- **Mantido do IE de propósito**: o galão que despeja água onde ela evapora perde o balde; o protetor que vale em
  qualquer capacete; o planador sem encantamentos; o nome da barra do limiar, que o IE desenha nove pontos acima
  dela, por cima do título da prancheta.
- Provas: `SmallItemsGameTest` (9: os dez baldes do galão; despejar no chão; o fluido como ingrediente com o galão e
  com o balde; encher a furadeira pela bancada; prender o protetor no capacete e soltar; ajustar o protetor pela
  prancheta; vestir o planador pelo uso; o desgaste do IE, lento e rápido, e o quase quebrado que não plana).
  Fotos: o galão, o protetor e o planador na barra; o protetor na cabeça e preso num capacete de ferro, de frente
  (abafando os blocos a 10% e a música não); o planador dobrado nas costas e aberto, planando; e a tela da prancheta
  com o protetor (discos desmarcado).
- **Desvios:**
  - a barra do limiar de ruído: o IE gravava o valor da barra (de 0 a 1) direto como o volume que fica, de modo que
    quanto mais alto o limiar, menos o protetor abafava; aqui o volume que fica é 95% menos o limiar, como a barra
    mostra;
  - o fluido como ingrediente lista no livro e no assistente só o balde e o galão; células e recipientes de outros
    mods com o fluido servem na grade, mas voltam como as receitas deles mandam (a célula do Core se gasta inteira, onde
    o IE a devolveria vazia);
  - a lista de sons ignorados do protetor (configuração do IE, vazia de fábrica) não existe;
  - o desgaste do planador fica só no peito (não há o mundo dos acessórios do IE).

### Fatia 8m — itens pequenos (2ª parte: kit de manutenção, lâmpada fluorescente e figuras para estandarte)

- **Kit de Manutenção** (`MaintenanceKitItem` e `MaintenanceKitMenu`, o `MaintenanceKitContainer` do IE): 50 usos;
  usado na mão, abre a tela do IE com o espaço da ferramenta em cima (o `IESlot.Maintenance`: o que se monta ou o que
  se ajusta) e as casas dela embaixo, nas posições da prancheta. Ferramenta que se monta passou pelo espaço: ao fechar,
  o kit gasta um; só ajustar (o protetor, a lâmpada) não gasta. O kit na mão fica preso (nem o clique nem a tecla da
  barra o tiram), a tela fecha se ele sair da mão, e a ferramenta volta para o jogador ao fechar.
- **Prancheta e kit juntos** (`ToolModificationMenu` e `ToolModificationScreen`): as casas da ferramenta, as barras e
  as caixinhas saíram da prancheta para uma base comum, como no IE (`ItemModificationContainer`); a prancheta só
  acrescenta as plantas e as entradas.
- **Lâmpada Fluorescente** (`FluorescentTubeItem` e `FluorescentTubeEntity`): no topo de um bloco, fica de pé (nasce
  1,5 acima do clique, cai e quica como no IE) num suporte de ferro, virada para onde o jogador olha. A bobina de Tesla
  a acende por 35 tiques, tirando 1 Flux por pulso (o `ITeslaEntity` do IE); o martelo a gira 1° (agachado, 10°);
  agachado com a mão vazia, ela cai parada aos pés do jogador; um golpe a derruba como item. Na mão ou vestida, o campo
  da bobina (ou um choque) a acende pela regra do equipamento elétrico, com a força da fonte. A cor se ajusta na
  prancheta ou no kit, em três barras, e a dica mostra a cor. O desenho é o do IE: a malha `fluorescent_tube.obj`, o
  tubo com a cor (acesa: em brilho máximo e tremendo um pouco) e as pontas pretas, num desenhista de item próprio.
- **O campo da bobina** (`TC_FIELD` do IE): a cada pulso, quem está no alcance maior (uma vez e meia o do raio) e não
  levou o raio recebe o campo; o Nexus não tinha o campo, que só a lâmpada usa (a roupa de Faraday ignora o que não
  machuca).
- **Figuras para Estandarte** (`BannerPatternItem`): as nove do IE (martelo, cortador, chave de fenda, chapeado,
  moldura ornamentada, painel de madeira, moinho de vento, placas de aviso e lobo), com as 28 estampas e as etiquetas
  do IE (o martelo, o cortador e a chave de fenda inteiros, só a cabeça e só o cabo; o lobo inteiro e cada lado; o
  aviso simples e mais onze), as texturas do estandarte e do escudo e o rótulo do tear. A planta delas sai da bancada
  (estandarte, três corantes azuis e três papéis); na prancheta, cada figura pede papel e o que ela mostra. Os nomes
  das estampas em pt-BR concordam a cor com a figura, como o jogo faz («Moldura Ornamentada Vermelha», «Aviso Preto
  (Proteção Auricular)»).
- **Livro**: o capítulo do kit e o das figuras saem da prancheta; a lâmpada entra no capítulo da bobina de Tesla.
- **Mantido do IE de propósito**: acesa pelo campo na mão, a lâmpada brilha no mínimo (o campo tem força 0, e só
  um choque de verdade a acende mais); as figuras empilham até 64; as estampas do martelo, do cortador, da chave de
  fenda, do lobo e dos avisos só pintam a frente do pano: de trás o estandarte fica liso, porque as texturas do IE só
  desenham essa metade (a moldura, o chapeado, o painel e o moinho pintam as duas, como as do jogo); o kit no criativo não gasta (o desgaste do jogo ignora o criativo).
- Provas: `MaintenanceKitGameTest` (3: a furadeira montada pelo kit, que gasta um e devolve a ferramenta, com o kit
  preso na mão; ajustar o protetor e a lâmpada sem gastar; a tela que fecha sem o kit na mão),
  `FluorescentTubeGameTest` (4: posta no topo, com a cor e o rumo; acesa pela bobina por 35 tiques, com 1 Flux;
  o martelo, a mão vazia e o golpe; acesa na mão pelo campo) e `BannerPatternGameTest` (3: as estampas de cada
  figura, no tear; o martelo pintado no estandarte; a planta e as nove receitas). A lâmpada posta das provas vive só
  dentro de um tique: viva, uma bobina da arena do lado a acenderia e mudaria a conta de energia da prova dela.
  Fotos: o kit, a lâmpada e duas figuras na barra; cinco estandartes com as estampas do IE, de frente e de trás; o
  escudo com o martelo; a tela do kit com a furadeira montada e com as barras da lâmpada; e quatro lâmpadas coloridas
  acesas em volta da bobina de Tesla, com a da mão acesa pelo campo.
- **Desvios:**
  - a textura do tubo: o IE aponta `immersiveengineering:item/white16`, que não existe no jar dele (o tubo sairia
    com a textura de falta); aqui vai a textura branca que as plantas já usam;
  - o giro da lâmpada posta: o IE gravava o giro lendo da gravação nova (vazia) e o zerava ao recarregar o mundo; aqui
    ele fica;
  - os nomes das barras da lâmpada: o IE escreve o nome cru da opção (`red`, `green`, `blue`); aqui vêm traduzidos;
  - a dica da figura com o nome dela (o jogo 26.4 não mostra mais a dica das figuras; o IE 1.21 mostrava).

### Fatia 8n — caixa de ferramentas do engenheiro

- **Caixa de Ferramentas do Engenheiro** (`ToolboxItem`, com o `ToolboxHandler` do IE dentro): 23 casas guardadas no
  item (o mesmo componente das casas da furadeira), em quatro grupos — três de comida, sete de ferramentas, seis de
  fiação e sete de qualquer coisa. Comida é o que se come ou está na etiqueta `toolbox/food` (vazia, como no IE);
  ferramenta é o que está na etiqueta `toolbox/tools` ou cava como picareta, machado, pá ou enxada, ou corta como
  tesoura; fiação, a etiqueta `toolbox/wiring` (bobinas, conectores, transformadores…). Nada que não caiba num caixote
  entra. Usada na mão, abre a tela do IE (176×238, com a tampa aberta 17 pixels acima); sobre uma casa vazia, a dica
  diz o grupo. Na tela, com uma pilha na mão, o botão direito em cima da caixa guarda a pilha no primeiro grupo que a
  aceita (com o som da bolsa); a dica da caixa mostra o conteúdo como a da bolsa.
- **Aberta da mão** (`ToolboxMenu`): as casas escrevem direto no item; o clique rápido acha o grupo; a casa da barra
  que estava escolhida fica presa (nem o clique nem a tecla de número a tiram), e a tela fecha se a caixa sair da mão.
- **Posta** (`ToolboxBlock` e `ToolboxBlockEntity`, o `toolbox_block` do IE): agachado, o clique num bloco põe a caixa
  ali (ou no vizinho), de frente para o jogador, com o conteúdo, o nome e os encantamentos do item; a malha do IE, com
  a caixa de colisão estreita dele. O clique abre o conteúdo; agachado e de mão vazia, ela cai aos pés do jogador com
  tudo dentro; quebrada (picareta), volta inteira; o meio do mouse dá a caixa cheia. Sem item de bloco próprio.
- **Livro**: o capítulo da caixa sai do dos caixotes, com o texto do manual do IE.
- **Consertos de fatias antigas** que a caixa mostrou:
  - a etiqueta `toolbox/tools` tinha perdido o `#c:tools` do IE (espadas, arcos, escudos, tridentes, isqueiros…), porque
    o gerador não conhecia essa etiqueta do Fabric, e as duas referências opcionais; voltaram, e o manual do IE, que
    também está nela, virou o livro do Nexus;
  - o caixote, o caixote reforçado e os carrinhos com caixote não entram em recipiente nenhum no IE (`fitsIntoContainer`
    falso); no Nexus entravam: um caixote ia dentro de outro, e agora não vai. Os carrinhos com barril continuam
    entrando, como no IE.
- **Mantido do IE de propósito**: a caixa posta não se liga a funis nem a canos (o IE não lhe dá capacidade de
  itens); a explosão que a desfaz leva o conteúdo junto (o saque só tem o `tile_drop`, sem o `drop_inv` do caixote), e
  com resistência 15 quase nenhuma explosão de TNT a desfaz; posta, não olha se há alguém no lugar; aberta da outra
  mão, a casa presa ainda é a da barra escolhida; o martelo não a gira; o balde vazio cabe nas ferramentas (pela
  etiqueta opcional do IE), embora o manual diga que baldes não cabem.
- Provas: `ToolboxGameTest` (7: o que cabe em cada grupo; o botão direito com a pilha, que enche só o primeiro grupo
  que aceita, e a dica de bolsa; a tela da mão, que escreve no item, com a casa presa; pôr agachado e pegar de volta
  com a mão vazia, e o meio do mouse; quebrar, com conteúdo, nome e encantamento; a explosão que não espalha o
  conteúdo; a tela do bloco, que fecha sem a caixa, e o funil que não a enche). Fotos: duas caixas postas, de frente e
  de lado, e uma na mão; a tela da caixa inteira (escala 1, com a tampa), com a dica da casa de comida vazia; e a dica
  de bolsa da caixa presa na barra.
- **Desvios:**
  - as ações de ferramenta do NeoForge (`ItemAbilities.DEFAULT_*_ACTIONS`) viraram as etiquetas do jogo de picaretas,
    machados, pás e enxadas e a de tesouras do Fabric: uma ferramenta de outro mod que cava como picareta sem estar
    nessas etiquetas não é ferramenta para a caixa;
  - a referência opcional `#c:tools/wrenches` do IE fica, mas não acha nada (o Fabric e o NeoForge chamam a etiqueta
    de `c:tools/wrench`);
  - a malha da alça tem nove faces tortas, que viram retângulos (no bloco e no item);
  - a dica de bolsa é a da 26.4, com a barra de quanto a bolsa encheu: a caixa não tem esse limite, e com uma ou duas
    ferramentas dentro a barra já marca «Cheia» (a bolsa do 1.21.1 do IE desenhava só a grade).

### Fatia 8o — torreta de balas

- **Torreta de Balas** (`TurretBlock`, `TurretBlockEntity` e `TurretGunBlockEntity`, o `turret_gun` do IE): dois blocos
  de altura, a base com a entidade e a de cima vazia, com a forma do canhão; virada para onde o jogador olhava; sem
  lugar em cima, não é posta. Quem põe vira o dono e entra na lista, que por padrão poupa quem está nela.
- **Funcionamento** (o `TurretBlockEntity` do IE inteiro): ligada pela redstone na base, gasta 64 Flux por tique vigiando
  (16000 de capacidade, energia pela base, por qualquer lado); procura o primeiro alvo válido numa caixa de 16 blocos
  para os lados e 3 para cima; confere a visada (nada sólido no caminho, fora a própria parte de cima, e ninguém que ela
  não deva atingir na linha, com a caixa de cada um engordada em 0,4625); carrega 5 tiques, atira, recua 5. O alvo vai
  ao cliente pelo UUID e o canhão gira para ele (no primeiro quadro, só até a metade); sem alvo, volta devagar.
- **Alvos**: a lista vale pelo nome de quem é e pelo nome do tipo; com «Poupados» marcado (o `blacklist` do IE, o
  padrão) quem está nela não é atacado, desmarcado só ela é atacada; o bicho domado segue o nome do dono. Monstros
  sempre; animais, jogadores e neutros, com as caixas.
- **O tiro** (o `activate` da torreta de balas): 32 Flux; qualquer cartucho do revólver (todos valem para a torreta,
  como no IE); o chumbinho espalha os dez com desvio gaussiano de 0,1; o dono do projétil é o jogador de mentira, então o
  dano é o de torreta de cada cartucho (`revolver_*_turret`, que já existiam desde a 8f). A cápsula vai para a casa de
  baixo — se ela estiver ocupada por outra coisa ou cheia, a torreta mira e não atira — ou, com a ejeção ligada, cai ao
  lado do canhão. O som é o do cartucho, ou o do revólver. O ferrolho corre para trás nos 5 quadros depois do tiro.
- **Tela** (`TurretMenu` e `TurretScreen`, 176×190): a lista de nomes (clicar numa linha tira o nome, a roda rola, o nome
  comprido corre sob o mouse), o campo de 30 letras com o botão «Pôr» (ou Enter), as quatro caixas, a energia, e na de
  balas as duas casas (cartuchos em cima, só de entrada; cápsulas embaixo, só de saída) e o botão de ejetar, com a dica.
  Só o dono, ou quem está no criativo, abre a tela; os outros ouvem de quem é.
- **Dono**: quem não é o dono não consegue quebrar a torreta (nem pela parte de cima). A chave de fenda agachado inverte
  a redstone — sem olhar o dono, como no IE; em pé, não faz nada, mas também não abre a tela.
- **Funis e canos**: por baixo e por trás da base, cartuchos entram na casa de cima e cápsulas saem da de baixo.
- **Quebrada**: a base solta a torreta com a configuração (o `TURRET_DATA` do IE, que volta quando é posta de novo) e o
  que tinha dentro.
- **Livro**: o capítulo «Torretas», depois dos cartuchos, com o texto do manual do IE (as páginas da torreta
  lança-químicos chegam na 8p) e a receita.
- **Mantido do IE de propósito**: quebrando a parte de cima, a base some sem soltar os cartuchos e as cápsulas, e a
  torreta volta de fábrica (o IE tira a base com `removeBlock`, sem o `drop_inv`); sem alvo atual, a visada do alvo novo
  só é conferida no tique seguinte; o nome vazio também entra na lista; o funil põe na casa de cima qualquer cartucho; o
  título da tela fica por cima da moldura da lista; o martelo não a gira; a chave de fenda não pergunta pelo dono; o
  título e o inventário usam o laranja das outras telas.
- Provas: `TurretGameTest` (7: posta pela mão, com o dono poupado e sem lugar em cima; quebrar a base e a de cima, e
  pôr de novo com a configuração; o tiro no creeper da lista, com a cápsula guardada e a energia de vigiar e de atirar;
  a chave de fenda que inverte, e a ejeção; a casa de cápsulas ocupada, que segura o tiro; as regras de alvo e o dono; a
  tela, o Shift, a energia e as entradas por baixo e por trás). Como o alcance passa das arenas vizinhas, as torretas
  que atiram só miram no nome do bicho da própria prova. Fotos: duas torretas, uma parada, de lado (o cano de perfil),
  e uma ligada pela redstone invertida, mirando num creeper a nordeste; a tela com a lista, as casas e a dica do botão
  de ejetar.
- **Desvios:**
  - no IE 12.4.2, pôr ou tirar nome da lista dá erro no servidor (a lista da configuração é imutável e a tela tenta
    mexer nela direto); aqui funciona, como o manual descreve;
  - no IE as casas da torreta vêm depois do inventário e o Shift as confunde com as duas primeiras casas dele (o cartucho
    ia parar no inventário); aqui vêm antes, e o Shift leva o cartucho para a torreta;
  - a energia entra só pela base (no IE, também pela parte de cima, que lá tem entidade; aqui a de cima não tem);
  - a partícula de redstone da cápsula ejetada não aparece — no IE ela sai pelo `addParticle` do servidor, que não manda
    nada, então também não aparece lá;
  - o rótulo «Poupados» é a tradução da ideia, não da palavra (`Blacklist`), e «Pôr» cabe no botão de 24 pixels;
    «Jogadores» encostava de leve no canto da casa das cápsulas (`Players` cabia folgado) — na 8p virou «Pessoas»;
  - o ferrolho corre pelo evento de bloco do jogo, que chega a quem está a até 64 blocos (no IE, a quem vê o pedaço).

### Fatia 8p — torreta lança-químicos

- **Torreta Lança-Químicos** (`TurretChemBlockEntity`, o `turret_chem` do IE): o mesmo bloco de dois andares, o mesmo
  dono, a mesma lista, as mesmas caixas e a mesma chave de fenda da torreta de balas (a 8o fez a base comum). Tanque de
  4000 CL; o fluido entra por baixo e por trás da base (só entra; nenhum cano tira).
- **O jato** (o `activate` dela): alcance 8; carrega 10 tiques e daí solta um jato por tique enquanto tiver alvo. Cada
  jato gasta 10 CL (o `chemthrower_consumption` do lança-químicos) e 32 Flux, além dos 64 de vigiar, e solta oito gotas
  a 0,875 do canhão, com desvio gaussiano de 0,05 (o gás, 0,15) e a velocidade 1 (o gás, 0,5). Com a chama piloto
  ligada e o fluido inflamável, as gotas saem acesas por 10 segundos. O dono das gotas é o jogador de mentira; o chiado
  toca a cada quatro tiques (o do fogo, se acesas).
- **Tela** (`TurretMenu.Chem` e `TurretScreen.Chem`): sem casas; a moldura do tanque sai da própria textura (em 176,0),
  com o fluido, a régua por cima e a dica do nome e da quantidade; embaixo, o botão da chama piloto, com a dica.
- **Desenho**: só o canhão gira (não há ferrolho).
- **Quebrada**: volta com a configuração, sem o fluido — o IE também não guarda o tanque no item (o saque só tem o
  `tile_drop`).
- **Livro**: as páginas da lança-químicos entram antes das da torreta de balas, como no manual do IE, e as receitas das
  duas.
- **Mantido do IE de propósito**: o fluido se perde quando ela é quebrada; com menos de 10 CL no tanque ela mira e
  carrega, gastando a energia de vigiar, mas não solta nada; o tanque aceita qualquer fluido, até os que o lança-químicos
  não faz nada; a dica do botão diz sempre «Acender o fluido», ligado ou desligado; o chiado conta pelo contador de
  carga, não pelo relógio.
- Provas: `TurretGameTest` ganhou 3 (o jato no creeper da lista, com 10 CL e 32 Flux por jato e a água que não acende;
  o etanol aceso pela chama; o tanque por baixo e por trás, só de entrada, a energia, a tela, e a lança-químicos
  quebrada, que volta com a configuração). Fotos: a lança-químicos jogando água num creeper; a tela com a dica do tanque
  e a chama ligada.
- **Desvios:**
  - a caixa de atacar jogadores diz «Pessoas»: «Jogadores» passava por baixo da moldura do tanque e aparecia cortado
    (na torreta de balas, encostava na casa das cápsulas);
  - o manual do IE diz que o botão da chama fica «à esquerda», mas ele fica embaixo do tanque, à direita; o livro diz
    onde ele está;
  - a dica do tanque mostra só o nome e a quantidade (em CL no português), como os outros tanques do porte; a do IE, com
    as dicas avançadas ligadas e o Shift, mostrava também o registro, a densidade, a temperatura e a viscosidade.

### Fatia 8q — aldeões do IE

- **Quatro profissões** (`steelworks/village/SWVillagers`, o `Villages` do IE): o **Engenheiro Estrutural** trabalha na
  Mesa Giratória, o **Mecânico** na Bancada de Trabalho do Engenheiro, o **Eletricista** na Bancada de Circuitos do
  Engenheiro e o **Espingardeiro** na Prancheta do Engenheiro. Um aldeão por bloco (só a peça principal das bancadas de
  duas peças conta), e os quatro blocos entram na etiqueta `acquirable_job_site`, a dos lugares que um aldeão sem
  profissão procura. O som de trabalho é o do IE: o do pedreiro, o do ferramenteiro, a faísca e a recarga do revólver.
  A roupa de cada um vem do IE, no aldeão e no aldeão-zumbi.
- **As trocas** são as do IE, nível por nível, com os preços, as vezes, a experiência e o peso da fama de cada uma; cada
  nível dá duas diferentes, sorteadas da lista do nível, como na 1.21.1. Na 26.4 as trocas viraram dados (os
  `trade_set`), mas três das do IE não cabem lá: a que sorteia uma entre várias de custos diferentes, a peça de revólver
  com as qualidades sorteadas pela sorte de quem troca e o mapa de veio. Então elas ficam em código, como no IE: o
  `VillagerMixin` troca o `updateTrades` das quatro profissões pelo do IE (e no fim aplica o preço especial de quem está
  trocando, como a 26.4 faz), e o `AbstractVillagerMixin` faz o papel do `TradeWithVillagerEvent`.
- **As que se refazem** (o `RerollingItemListing`): depois de cada troca, a peça de revólver e o mapa de veio são
  trocados por uma oferta nova, já com uma troca contada — então ficam esgotados até o aldeão repor, e na reposição a
  oferta já é outra. A posição delas e os veios já vendidos ficam num anexo persistente do aldeão (os dados
  persistentes do NeoForge no IE).
- **Mapa de veio** (o `OreveinMapForEmeralds`, do engenheiro nos níveis 4 e 5): um mapa travado, na escala 1, com um X
  vermelho no centro de um veio a até 256 blocos que ele ainda não vendeu (um dos dez de mistura mais rara), o nome do
  mineral na descrição; custa de 8 a 15 esmeraldas e uma bússola.
- **Presente ao herói da aldeia**: as tabelas do IE (varas de metal, componentes, peças da roupa de Faraday, cartuchos e
  o carregador do revólver); na 26.4 o mapa de presentes do jogo é imutável, e o `GiveGiftToHeroMixin` escolhe a tabela
  das quatro profissões.
- **Casas** (`structure/village/houses`): as 20 casas do IE (cinco aldeias × quatro profissões), com os blocos do Nexus,
  entram com peso 1 na lista de casas da aldeia de cada bioma quando o servidor começa (o `addToPool` do IE, pelo
  `StructureTemplatePoolAccessor`). O gerador converte os moldes: os blocos do IE viram os do Nexus (o
  `multiblockslave` é o `dummy`), as bancadas vazias perdem os dados (o bloco cria os seus) e o caixote leva o baú
  `chests/engineers_house`, convertido do IE — com a brincadeira das plantas: uma em oito sai como «PlantaZ
  Superespeciais» (`secret_bluprintz`, aqui traduzida). O DataVersion fica o da 1.21.1, e o jogo atualiza sozinho o que
  é dele.
- **Livro**: o capítulo «Outros Engenheiros» do manual do IE, saindo da mesa giratória (o lugar de trabalho do
  engenheiro), com uma página para cada profissão.
- **Mantido do IE de propósito**: o mapa de veio só olha os veios já gerados; a lista do nível 5 do espingardeiro tem a
  peça de revólver duas vezes (são sempre duas peças); a casa usa a peça simples (`single_pool_element`), não a antiga
  das casas do jogo.
- Provas: `VillagerGameTest`, 6 (os blocos de trabalho, a etiqueta, o nome e o som de cada profissão, e as peças de
  enfeite fora; toda troca de todo nível com itens que existem, e umas conferidas uma a uma; duas trocas diferentes por
  nível; a peça de revólver que se refaz depois da troca; o mapa de veio, longe de tudo, com o X no veio, o nome, o preço
  e o veio que não se vende duas vezes; o presente do espingardeiro pelo mixin, o baú, e as 20 casas nas listas das
  aldeias com o torno, os caixotes e a prancheta dentro). Fotos: os quatro aldeões; a tela de trocas do espingardeiro com
  a dica de uma peça de revólver; a casa do engenheiro da planície.
- **Desvios:**
  - o **Alfaiate** (o `outfitter`) ficou de fora: o lugar de trabalho dele é o estandarte de shader e ele vende sacos de
    shader, e os shaders ficaram de fora do porte (decidido no fim). As casas dele também não vieram;
  - os nomes: o «Gunsmith» é o **Espingardeiro**, porque «Armeiro» já é o nome do armorer do jogo em português; o
    «Machinist» é o **Mecânico** («Maquinista», no Brasil, é quem conduz trem);
  - o IE anota a posição de uma oferta que se refaz antes de saber se ela veio; se o mapa de veio não acha veio, a
    posição fica anotada e a próxima oferta herda a marca — e, trocada, quebra o jogo (a função devolve nada). Aqui só
    se anota a oferta que entrou na lista, e, se depois da troca não há veio novo, a oferta velha fica, esgotada;
  - o texto das «PlantaZ Superespeciais» é fixo em inglês no IE; aqui é traduzido;
  - as funções de saque que o NeoForge escreve em todo item do baú (os componentes padrão: tamanho da pilha, raridade,
    encantamentos vazios…) não vieram — a 26.4 já dá esses valores, e eles apagariam os do Nexus.

### Fatia 8r — lobos autômatos

- **O item** (`robot_wolf`, «Lobo Autômato»; o `RobotWolfItem`): não empilha; usado num bloco, põe um lobo no lugar
  clicado (ou ao lado, se o bloco tem colisão), da variante `industrialnexus:robot`, domado por quem o pôs, sentado, com
  50 de vida e 6 de ataque (o lobo domado comum tem 40 e 4). O item se gasta mesmo no criativo, como no IE. Fica no fim
  da aba, como no IE, que o põe com os ovos.
- **A variante** (`wolf_variant/robot.json`): as três peles do IE (selvagem, domada e brava), no formato da 26.4. Sem
  condições de nascimento, nunca é sorteada para um lobo da natureza (no IE, a lista de biomas vazia).
- **Não come**: comida e ovo não fazem nada no lobo autômato (o `onWolfInteract` do IE, aqui o `RobotWolfMixin`, que vem
  antes de tudo o que o bicho faria com o item na mão). O corante na coleira e a armadura de lobo seguem como no lobo
  comum.
- **Conserto**: ferido, com o martelo numa mão e uma chapa de metal (a etiqueta `repairs_automaton`, que é `#c:plates`)
  na outra, em qualquer ordem: 16 de vida, uma chapa e um ponto do martelo, com o som da bigorna.
- **A planta dos autômatos** (`automatons`, «Autômatos»): faz o lobo na prancheta (gerador termoelétrico, bloco
  radiador, 3 lingotes de urânio, 2 chapas de aço, o componente eletrônico avançado e 2 componentes de aço). Ela não se
  fabrica: sai do cofre das Câmaras do Desafio, em 6,2% das vezes que a tabela rola no lugar de um cofre — na
  recompensa e no item que o cofre mostra, como no IE. O `trial_vault_blueprint` do IE é um modificador de saque do
  NeoForge; aqui o `LootTableMixin` faz o mesmo no mesmo ponto (a lista final do rolar de cima), e as tabelas que a
  recompensa chama por dentro não ganham chance própria.
- **Livro**: o capítulo «Lobos Autômatos» (K-9 Mark I) do manual do IE, saindo do observador ressonante, como na
  «ciência estranha» do IE, com a receita da planta.
- Provas: `RobotWolfGameTest`, 5 (o item põe o lobo certo e se gasta; a carne e o ovo param no autômato e a carne cura
  o lobo comum, e o corante tinge a coleira; o martelo e a chapa nas duas ordens, até a vida máxima, e sem gastar nada
  com ele inteiro ou sem a chapa; a variante sem condições de nascimento e com as peles certas; o cofre: entre 8 e 45
  plantas em 400 recompensas — 6,2% dá uns 25, e uma chance por tabela de dentro daria umas três vezes isso — e
  nenhuma longe do cofre, e a planta só faz o lobo). Foto: três lobos autômatos — um domado de armadura, o que o item
  acabou de pôr (sentado, coleira azul) e um selvagem.
- **Desvio:** o IE não tem desenho de filhote, e a 26.4 desenha o filhote com outro molde: o filhote do lobo autômato,
  que só nasce por comando (ele não come, logo não cria), usa as peles do filhote comum.

### Fatia 8s — Fuzileiro

- **O bicho** (`fusilier`, «Fuzileiro»; o `Fusilier` do IE, sobre a base `EngineerIllager`): illager do tamanho do
  saqueador (0,6 × 1,95, sem a altura de montaria dele, como no IE), monstro, 24 de vida, 5 de ataque, velocidade 0,35,
  persegue a 32 blocos. Nasce com o canhão elétrico na mão, a mochila acumuladora no peito e sempre destro. É invasor
  (`#minecraft:raiders`). Do que veste, só o que leva na cabeça cai (o estandarte do capitão, sem estrago); canhão e
  mochila nunca. Os sons são os do saqueador, e o de dano é o de morte dele, como no IE.
- **A mira** (`RailgunAttackGoal`): os mesmos objetivos do saqueador, com a mira do canhão no lugar da da besta. A 8
  blocos do alvo, e depois de vê-lo por 5 tiques, começa a carregar (o zumbido do canhão) e ergue o canhão como a besta;
  com a carga cheia, espera mais 1 a 2 segundos e atira uma vareta de aço quando tem o alvo à vista: velocidade 3, um
  terço da altura do alvo mais a queda pela distância, desvio de 14 menos 4 por nível de dificuldade. Depois, 2 segundos
  de descanso. O canhão do Fuzileiro não gasta energia nem munição.
- **Nos ataques** (`applyRaidBuffs`): com a chance de encantar do ataque, o canhão vem com os dissipadores (a carga pela
  metade).
- **O desenho** (`FusilierRenderer`): o molde do saqueador com a pele do IE e o chapéu à mostra; parado, o braço do
  canhão fica erguido; o que leva nas mãos; e a mochila nas costas com o cabo até o canhão (o `PowerpackLayer` do
  jogador, agora partilhado: no illager, sem agachar e com os braços tirados da raiz). O canhão na mão dele tem os ajustes
  do `RailgunCallbacks` do IE para as três poses: mirando, comemorando e à toa.
- **O saque** (`entities/fusilier`): só se quem matou foi um jogador, uma rolagem entre uma esmeralda (0 a 1, mais a
  pilhagem) e 1 a 4 varetas de aço.
- **O ovo** («Ovo Gerador de Fuzileiro»), antes do lobo autômato na aba, como no IE.
- Provas: `IllagerGameTest`, 4 (nasce armado, com os atributos, a etiqueta, as chances de cair e as três poses; o ovo põe
  um Fuzileiro armado; mira e atira no aldeão a 5 blocos e baixa o canhão; o saque em 300 rolagens, e nada sem jogador).
  Fotos: três Fuzileiros — à toa, mirando e comemorando — e os mesmos de costas, com a mochila e o cabo.
- **Desvio:** os ovos da 26.4 são desenhos por bicho, sem o molde de duas cores que o IE tingia. O ovo do Fuzileiro parte
  do ovo do saqueador da Mojang, e o azul-petróleo dele ganha a cor de destaque do ovo do IE (0xAF6866), com o mesmo claro
  e escuro de cada pixel.

### Fatia 8t — Comando e Baluarte

- **O Comando** (`commando`, «Comando»; o `Commando` do IE): illager do tamanho do saqueador (0,6 × 1,95), com os
  atributos do Fuzileiro (24 de vida, 5 de ataque, velocidade 0,35, persegue a 32 blocos). Nasce com o revólver na mão e
  o escudo comum na outra, e com a munição sorteada, que fica guardada nele: 2% de cartuchos de fogos, 10% de sopro de
  dragão, o resto Casull. Nos ataques, com a chance de encantar, o tambor vai de 4 a 8 balas. Os sons são os do
  vingador, e o de dano é o de morte dele, como no IE.
- **O Baluarte** (`bulwark`, «Baluarte»; o `Bulwark` do IE): mais largo e mais alto (0,7 × 2,25), lento (0,25), 24 de
  vida, 17 de armadura e 4 de resistência dela. Nasce com o lança-químicos e o escudo chapeado. Não ganha nada nos
  ataques. Sons do vingador, como o Comando.
- Os dois são invasores (`#minecraft:raiders`) e, como o Fuzileiro, só deixam cair o que levam na cabeça.
- **O combate de escudo** (`ShieldCombatGoal`): vai até o alvo e, a 18 blocos e depois de vê-lo por 1 segundo, para,
  ergue o escudo e o rodeia devagar (mais rápido de escudo baixo), trocando de sentido e de frente-trás ao acaso e
  mantendo-se entre um quarto e três quartos do raio. A cada 6 a 9 segundos baixa o escudo para atacar e, no fim do
  ataque, volta a ele. Quem bate com machado no escudo erguido o derruba por 5 segundos (o mesmo teste que o jogo faz com
  o escudo do jogador: segundos de escudo derrubado maiores que zero).
- **O revólver** (`RevolverAttackGoal`): de escudo baixo, um tiro a cada 1 a 2 segundos até gastar o tambor; de escudo
  erguido, recarrega uma bala por segundo, e o som da recarga toca quando o tambor fica cheio. O braço do revólver fica
  esticado, seguindo a cabeça, enquanto mira. As balas saem sem dono, como no IE (que só passa o atirador quando é
  jogador).
- **O lança-químicos** (`ChemthrowerAttackGoal`): de escudo baixo, 41 jatos seguidos, um por tique, de oito gotas de
  etanol em chamas cada (o etanol do Industrial Core, o do Nexus), com o espalhamento e o alcance de um líquido, e o som
  do jato a cada quatro. O lança-químicos não gasta nada.
- **O desenho**: o Comando (`CommandoRenderer`) com o molde do saqueador, a pele do IE e o chapéu à mostra; o braço do
  escudo vai à frente quando bloqueia. O Baluarte (`BulwarkRenderer`) com o molde próprio do IE, a armadura numa segunda
  camada sobre peito, braços e pernas; o braço do escudo à frente quando bloqueia, e o do lança-químicos sempre um pouco
  erguido. O lança-químicos na mão do Baluarte tem os ajustes do `ChemthrowerCallbacks` (comemorando ou não), por um
  modelo de item que sabe quem o segura (`industrialnexus:chemthrower`, como o do canhão).
- **O saque**: o Comando (`entities/commando`), só para quem o matou, uma rolagem entre cano, tambor e cão do revólver (0
  a 1), cada peça com qualidades sorteadas pela sorte (`industrialnexus:revolverperk`, o `revolverperk` do IE, as mesmas
  do espingardeiro). O Baluarte (`entities/bulwark`), uma rolagem entre 1 e 2 esmeraldas (mais a pilhagem) e nada.
- **Os ovos** («Ovo Gerador de Comando» e «Ovo Gerador de Baluarte»), depois do do Fuzileiro, como no IE.
- Provas: `IllagerGameTest`, mais 8 (os dois nascem armados, com os atributos, a etiqueta e as chances de cair; os ovos;
  a munição fica guardada; a machadada derruba o escudo e o golpe não passa; o Comando esvazia o tambor de 4 balas e
  volta ao escudo; o Baluarte solta os 41 jatos em chamas e volta ao escudo; os saques em 300 rolagens, e nada sem
  jogador). Fotos: Comando de escudo erguido, Comando mirando, Baluarte de escudo erguido e Baluarte comemorando; e de
  lado, o Comando mirando de perfil, com o braço do revólver esticado.
- **Desvio:** o saco de shaders do saque do Baluarte ficou de fora com os shaders; a entrada dele virou vazia, e as
  chances das esmeraldas não mudam.
- **Desvio:** o IE derruba o escudo com o evento 30, que no cliente tocava o som do escudo quebrando; a 26.4 não tem mais
  esse evento, e o som vai direto do servidor, com o mesmo volume e tom.
- **Desvio:** no IE, um Comando sem munição (o do `/summon` com dados, que não passa pelo sorteio) derruba o jogo ao
  atirar; este só não atira.
- **Desvio:** os ovos seguem as duas cores do ovo do IE (corpo e pintas) sobre o ovo do vingador da Mojang, cujas cores
  antigas eram 959B9B e 275E61: cada pixel vai à cor do IE com o claro na mesma proporção. O Comando fica verde-oliva
  escuro (0x293A1E) com pintas cinza; o Baluarte cinza com pintas vermelho-tijolo (0xC75538).

### Fatia 8u — Ataques dos engenheiros e o capítulo do livro

- **Os ataques** (`EventHandler.onMobSpawn` do IE; aqui `RaidUpgrades`, chamado por um mixin em `Raid.joinRaid` no lugar
  de pôr o invasor no mundo): quando um invasor sorteado entra num ataque e algum jogador no ataque tem a conquista
  «Armas superiores», ele pode dar lugar a um illager do IE, na proporção do IE: metade dos saqueadores vira Fuzileiro; um
  em dez vindicadores Baluarte e um em três Comando; um em cinco devastadores Baluarte; um em três invocadores Comando. O
  novo herda a onda e, se o velho era o capitão e o novo pode ser, a liderança, com o estandarte na cabeça. O
  velho sai do ataque, com a vida dele descontada do total, e não entra no mundo. Os illagers do IE nunca são trocados.
- Mantido do IE: os sorteios não param no primeiro, e um vindicador pode virar Baluarte e Comando de uma vez (entram os
  dois); e o novo nasce no bloco do velho já posto no lugar, um bloco acima do ponto do ataque, e cai.
- **A conquista** «Armas superiores» (`industrialnexus:steelworks/kill_illager`, a `main/kill_illager` do IE): matar um
  invasor com um tiro do revólver ou do canhão, ou com o lança-químicos na mão (do IE: qualquer golpe dado com ele na mão
  vale).
- **O capítulo** «Os Novos Invasores», na aba do Steelworks, depois do lança-químicos: o que abre os ataques, quem troca
  quem e o que deixa, e o machado contra o escudo. O IE não tem página sobre os illagers no manual; o texto é do Nexus.
- Provas: `RaidGameTest`, 2 (num ataque de verdade, sem a conquista só entram saqueadores; com ela, o capitão vira
  Fuzileiro capitão, e 200 de cada tipo dão as proporções do IE, cada trocado fora do mundo e do ataque e cada novo no
  mundo, no ataque e na onda; a conquista vem do lança-químicos na mão e dos tiros de revólver e canhão, e não da espada,
  do revólver usado de perto nem de matar um zumbi). Foto: as páginas do capítulo.
- **Desvio:** a conquista não tem aba, ícone nem prêmio: o Steelworks não tem a árvore de conquistas do IE (a dela vinha
  depois de «Aldeão diplomado»), e o prêmio era um shader. Ela só serve para abrir os ataques, como no IE.
- **Desvio:** no IE, o cavaleiro de um devastador trocado montaria um devastador que nunca entrou no mundo e ficaria
  parado; aqui ele fica a pé.

### Fatia 8v — Reciclagem no forno a arco

- **A conta** (`ArcRecyclingCalculator`, `ArcRecyclingChecker` e `ArcRecyclingRecipe` do IE; aqui `ArcRecycling`):
  quando o servidor sobe e a cada /reload, as receitas de bancada e as da prensa cujo resultado é reciclável viram
  receitas do forno a arco. O que tem etiqueta de lingote, pepita, bloco, chapa, fio, engrenagem, vareta, cerca ou
  bloco cortado vale direto a fração de lingote do IE (`prefixToIngotMap`: a engrenagem 4, a vareta e o fio ½, a cerca
  5/3, o bloco cortado 9/4…); o resto soma as entradas da receita dividido pelo que ela faz. Uma entrada também
  reciclável e sem valor ainda (a chapa de ferro do barril, a laje de chapa) espera o valor dela chegar, em rodadas;
  sem chegar nunca, a receita sai com o que se sabe e o registro avisa.
- **O que se recicla**, como no IE: picaretas, machados, pás, enxadas, espadas, tesouras, baldes e as armaduras
  (também a de cavalo e a de lobo); o martelo, o cortador, a chave de fenda, as pontas de furadeira e o galão;
  as peças de revólver; as chapas, varetas, fios, engrenagens, cercas, andaimes, blocos cortados e chapas de metal
  com as lajes; a decoração e os aparelhos de metal do IE (suportes, braços, postes, porta e alçapão de aço,
  passarelas, arame farpado, barril de metal, cano, válvula, colocador de fluido, conector estrutural e as calhas de
  metal); e do jogo as placas de pressão de peso, o funil, o alçapão, a porta e as barras de ferro, o caldeirão, a
  corrente, o carrinho, as bigornas e o para-raios. As etiquetas `industrialnexus:recycling/whitelist` e
  `/blacklist` põem e tiram; o que está em `recycling/ignored_components` (tijolos e as ferramentas do engenheiro)
  nunca sai.
- **No forno**: a peça vai na entrada, sem aditivo e sem escória; 100 tiques e 51.200 Flux (512 por tique). Sai cada
  metal vezes o quanto resta da durabilidade: a parte inteira em lingotes e o resto, em nonos, em pepitas. A casa de
  entrada aceita as peças recicláveis.
- **O livro**: uma sexta página no capítulo do forno a arco. O manual do IE não fala da reciclagem; o texto é do Nexus.
- Mantido do IE: a conta da durabilidade em `float`; a pepita mostrada só com sobra de mais de 0,11 de lingote; a
  primeira receita que faz o item vale (as outras que fazem o mesmo item ficam de fora); a prensa só conta pelo que
  sai, sem as entradas (o IE não as dá à conta); e uma peça com entrada de etiqueta vazia fica de fora inteira.
- Provas: `ArcFurnaceGameTest`, 2 (a conta: espada, peitoral e capacete de ouro, balde, tesoura, carrinho, funil sem
  o baú, bigorna com os blocos, para-raios de cobre, ponta de furadeira com o bloco, a espada de aço sem a vareta
  tratada, as barras em três pepitas, o barril de metal esperando a chapa e a laje, 100 tiques e 512 Flux, e nada para
  a espada de diamante, o lingote e o graveto; no forno, a espada com 63 de 250 de desgaste sai em um lingote e quatro
  pepitas, sem escória, em 100 tiques).
- **Desvio:** o IE escolhe a etiqueta da peça num conjunto sem ordem, e a vareta de ferro, que também é de "todo
  metal", às vezes ficava sem lingote; aqui as etiquetas vão em ordem de nome, e a primeira com lingote ganha.
- **Desvio:** o jogo não tem mais as classes de ferramenta, espada e armadura do IE; vale a etiqueta de ferramenta e
  arma do jogo (picaretas, machados, pás, enxadas, espadas e as lanças, que são novas) e, das armaduras, o que se veste na
  cabeça, no peito, nas pernas, nos pés ou no corpo e dá pontos de armadura (o caixote nas costas e o planador, que
  também se vestem, ficam de fora, como no IE). Do para-raios, só o comum (os de cobre oxidado e encerado são novos).
- **Desvio:** a lista não é uma receita de datapack (`arc_recycling_list` do IE): ela se refaz sozinha, e as receitas
  têm nome pela peça (`industrialnexus:recycling/minecraft/iron_sword`) em vez do número na lista, para um
  processo guardado no forno achar a dele depois do /reload. Elas vêm depois das receitas dos arquivos, em ordem de
  nome (no IE a ordem é a de um mapa).

### Fatia 8w — Poção líquida

- **O fluido** (`industrialnexus:potion`, o `PotionFluid` do IE): um fluido só, sem bloco, que guarda a poção no
  componente de poção do jogo e o frasco (comum, de arremesso ou persistente) num componente novo,
  `industrialnexus:potion_bottle_type`. A água não vira poção: a poção de água é a água do jogo. O nome é o da poção no
  frasco dela («Poção Arremessável de Força»); a cor, a da poção (azul, sem poção); a dica mostra os efeitos, com força
  e duração, e de que mod a poção vem. As texturas são as do IE, tingidas.
- **O balde de poção** (`potion_bucket`, «Balde de Poção de Força»): não empilha; não se bebe nem se derrama, só se
  esvazia em tanques e máquinas (um balde de poção comum; sobra o balde vazio). O balde vazio num tanque de poção vira
  o balde daquela poção. Fica na aba de comidas e bebidas, um de cada poção menos a água, em ordem de nome, como no IE.
  O desenho é o balde do jogo com o líquido do balde de água, em cinza, por cima, tingido pela poção (no IE, o modelo
  de recipiente de fluido do NeoForge).
- **Misturador** (`mixer_potion_list`): cada receita do suporte de poções que leva uma poção comum a outra vira, nos
  três frascos, 1.000 CL da poção de antes com o reagente → 1.000 CL da de depois; para cada poção que sai, a comum com
  pólvora (`c:gunpowders`) vira de arremesso e a de arremesso com bafo do dragão vira persistente. 6.400 Flux em 1.000
  tiques. As que dariam poção mundana ou espessa ficam de fora, como no IE. A água comum é a água do jogo; as outras
  pedem a poção e o frasco certos (outros componentes podem sobrar). As receitas de mistura passaram a comparar o
  fluido com os componentes.
- **Envasadora** (`potion_bottling_list`): para cada poção que sai do misturador, e para a água, o frasco de vidro com
  250 CL vira o frasco da poção, no tipo dela; o cartucho de frasco vazio com 250 CL de poção comum enche dela.
- **Refinaria**: 95 CL de biodiesel e 5 CL de poção de força (de qualquer frasco) dão 100 CL de biodiesel de alto
  cetano (`high_power_biodiesel`) por 80 Flux, sem catalisador; as receitas da refinaria passaram a aceitar
  componentes no fluido. O biodiesel de alto cetano é um fluido do Industrial Core como o biodiesel, com bloco, balde
  e as texturas do biodiesel (como no IE); queima 275 tiques por balde no gerador a diesel (o biodiesel, 250), serve na
  furadeira e na serra circular (`c:high_power_biodiesel`, que já estava no `drill_fuel`), deixa Inflamável III quem
  entra nele e Inflamável II quem leva o jato do lança-químicos, e pega fogo no jato.
- **Lança-químicos e torreta química**: a poção (`c:potion`) dá os efeitos dela — os instantâneos inteiros, os outros
  por um vigésimo do tempo, arredondado para cima.
- **Roteador de fluidos**: o que tem poção (frascos, balde de poção, cartucho de frasco) põe no filtro a poção líquida
  do frasco dele (`Utils.deriveFluidStack`); os filtros vão para o cliente com os componentes, e a tela desenha a cor
  e o nome da poção.
- **Telas**: o tanque do misturador mostra a cor e o nome de cada poção, com os efeitos na dica (como a
  `FluidInfoArea` do IE).
- **O livro**: duas páginas novas no misturador (as poções e o balde), uma na envasadora e uma na refinaria; a página
  dos fluidos do lança-químicos fala da poção e dos dois biodieseis. O manual do IE diz que o alto cetano queima 25% a
  mais; o livro dá o número da receita do IE, 275 contra 250 tiques.
- **Desvios:**
  - a 26.4 não tem mais as conversões do suporte de poções no código: elas são receitas (`minecraft:brewing`). A
    conta sai das receitas que levam o frasco comum de uma poção ao frasco comum de outra (as de arremesso e
    persistentes do jogo repetem as mesmas conversões); uma receita que aceita várias poções de entrada vira uma
    conversão por poção;
  - as listas não são receitas de datapack: refazem-se ao abrir o servidor e a cada recarga, como a reciclagem, e vêm
    depois das receitas dos arquivos. As receitas têm nome pela receita do suporte, pela poção de entrada e pelo frasco
    (`industrialnexus:mixer/potion/minecraft/brewing/potion_awkward_sugar/minecraft/awkward/regular`), para um
    processo guardado no misturador achar a dele depois do /reload; as de pólvora e de bafo do dragão saem uma vez por
    poção (no IE elas se repetem a cada receita que faz a mesma poção);
  - nas telas que só recebem o número do fluido (refinaria, montadora, torreta química, espremedora, fermentador), a
    poção aparece só como «Poção», azul;
  - na carga das receitas os itens ainda não têm componentes; as saídas da envasadora viraram moldes de pilha
    (`ItemStackTemplate`), feitos pilha só na hora.
- Mantido do IE: as receitas de água de arremesso e persistente na envasadora, e as do misturador que partem delas,
  que nunca servem (a água não vira poção líquida); o balde vazio que enche de poção de arremesso vira balde de poção
  comum; o alto cetano com o desenho do biodiesel; a poção do biodiesel de alto cetano de qualquer frasco.
- Provas: `MixerGameTest`, 3 (as receitas: a estranha com açúcar nos três frascos, água com fungo do Nether só com
  1.000 CL, pólvora e bafo do dragão, nada mundano nem espesso, cada uma achada pelo nome; no misturador, a estranha
  com açúcar vira rapidez CL por CL, com o açúcar preso; o balde: dá um balde de poção comum e volta vazio, o vazio
  enche de poção de arremesso de força, e os frascos viram a poção do frasco deles); `BottlingMachineGameTest`, 2
  (poção de arremesso de força em dois frascos, 250 CL cada; o cartucho de frasco com poção de cura e a água no frasco
  de vidro); `RefineryGameTest`, 1 (biodiesel com poção de força de arremesso em 100 CL de alto cetano, a de rapidez
  não serve, 275 tiques no gerador); `ChemthrowerGameTest`, 1 (rapidez por 180 tiques, o dano instantâneo cura o
  zumbi, o alto cetano deixa inflamável e pega fogo).
