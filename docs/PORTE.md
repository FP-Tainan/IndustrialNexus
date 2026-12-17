# Industrial Nexus — plano e histórico

Um mod só que junta os quatro mods industriais do pacote e sobe tudo para o **Minecraft 26.4**, com o
**Fabric Loader 0.20.1**:

| Parte | Veio de | Pacote Java |
|---|---|---|
| Craft Energy | `C:/Projetos/craft-energy` (commit `dd9b06b`) | `net.industrialnexus.energy` |
| IndustrialCraft 2 | `C:/Projetos/ic2-reborn`, branch `craft-energy` (commit `fa2bc91`) | `net.industrialnexus.ic2` |
| BuildCraft | `C:/Projetos/BuildCraft-Reborn` (commit `75e5a7f`) | `net.industrialnexus.buildcraft` |
| Industrial Foregoing | `C:/Projetos/IndustrialMachines` (commit `0ef8945`) | `net.industrialnexus.machines` |

Os quatro projetos antigos ficam **congelados no 26.2**, só para consulta. Todo trabalho novo é feito aqui.

## Decisões (2026-12-09)

- **Um prefixo só:** tudo é `industrialnexus:`. Mundos salvos com os mods antigos perdem os blocos deles.
- **Os repetidos se fundem** quando são a mesma coisa (chave inglesa, engrenagens, livro-guia), e ganham
  nomes distintos quando são coisas diferentes com o mesmo nome:

  | Antes | Agora | Nome no jogo |
  |---|---|---|
  | `ic2reborn:tank` | `basic_tank` | Tanque Básico |
  | `ic2reborn:pump` | `electric_pump` | Bomba Elétrica |
  | `ic2reborn:heat_exchanger` (peça do reator) | `basic_heat_exchanger` | Permutador de Calor |
  | `buildcraftreborn:mining_pipe` (o cano que o poço desce) | `mining_well_pipe` | Tubo do Poço de Mineração |
  | `industrialmachines:fertilizer` | `growth_fertilizer` | Fertilizante de Crescimento |
  | `industrialmachines:gear_*` | some: ficam as engrenagens do BuildCraft | — |
  | `industrialmachines:milk` (fluido) e `milk_bucket` | some: fica o leite do IC2 | Leite |

  **O leite** era o único fluido repetido. Ficou o do IC2 (textura animada e célula), que ganhou do
  Industrial Foregoing o costume de tirar os efeitos de quem entra nele (`ic2/fluid/MilkBlock`). A coletora
  de recursos de animais enche o tanque com ele. O balde de leite do Industrial Foregoing saiu, porque o
  jogo já tem o seu, e o IC2 tinha evitado um segundo de propósito.

  O BuildCraft fica com `tank` e `pump`; o IC2 fica com `mining_pipe`, `fertilizer` e `wrench`.
- **Repositório público** `FP-Tainan/IndustrialNexus`, na licença **CML-FASA-1.0** (a mesma que o
  BuildCraft Reborn passou a usar).
- **Primeiro juntar, depois subir a versão.** A junção é provada no 26.2 com as provas que os quatro já
  tinham; só então troca a versão. Assim, um erro de junção nunca se mistura com um erro de porte.

## Ids que não aparecem no jogo, mas colidiam

O script de junção resolve estes antes de misturar:

- **Abas do criativo:** `energy`, `ic2`, `buildcraft`, `machines` (eram quatro abas com o id do mod).
- **Tela de máquina:** a do IC2 continua `machine`; a do Industrial Foregoing virou `industrial_machine`.
- **Componente de energia guardada:** o do Craft Energy continua `stored_energy`; o das máquinas do
  Industrial Foregoing virou `machine_energy`.
- **Conquistas:** as do BuildCraft foram para `advancement/buildcraft/` e as do Industrial Foregoing para
  `advancement/machines/`, porque as duas árvores tinham uma raiz chamada `root`.
- **Textos:** as chaves dos três livros-guia (`guide.industrialnexus.<parte>.…`), o título de cada livro e a
  dica de modo do laser de mineração (`tooltip.industrialnexus.mining_laser_mode`), que tinha a mesma chave
  da dica do bloco Laser do BuildCraft.
- **Textura:** `item/drill.png` do Industrial Foregoing virou `item/infinity_drill_base.png`.

## Como a junção é feita

O script `juntar.mjs` (guardado em `docs/ferramentas/`) lê os quatro `src/`, faz as trocas acima, renomeia
os pacotes e os prefixos, mistura os recursos (traduções e etiquetas são somadas; qualquer outro arquivo
repetido para tudo com erro) e escreve `src/` do zero. Ele foi rodado **uma vez**, na fatia 1. Depois
disso, o código daqui é a fonte da verdade, e o script fica só como registro do que foi feito.

## Fatias

### Fatia 0 — fundação ✅
Pasta, git, Gradle (ainda no 26.2), ícone (`docs/capa.png` e o `icon.png` de 256 px), licença, README.

### Fatia 1 — juntar no 26.2 ✅
Os quatro códigos num `src/` só, com um `fabric.mod.json` que chama os quatro inicializadores na ordem
energia → IC2 → BuildCraft → Industrial Foregoing. As engrenagens do Industrial Foregoing saem. **Prova:**
compila, e as provas de unidade do Craft Energy mais as 69 classes de prova no mundo dos outros três
passam como passavam em cada mod sozinho.

**Resultado (2026-12-09):** as **303** provas no mundo (140 do IC2, 83 do BuildCraft, 80 do Industrial
Foregoing) e as **23** de unidade do Craft Energy passam. Depois do script, foram à mão:
- as engrenagens do Industrial Foregoing (registro e aba);
- o leite único (o registro em dobro só apareceu ao rodar: o script compara arquivos, e o fluido não tem
  arquivo próprio);
- três provas que conferiam ids que a junção mudou de propósito: o multímetro (agora é um só, o do Craft
  Energy), a aba do BuildCraft (`buildcraft`) e as conquistas dele (`buildcraft/…`).

### Fatia 2 — fundir os repetidos ✅
- **Uma chave inglesa**, a do IC2 (`wrench`, e com ela a `wrench_new` e a elétrica). Nas máquinas do IC2
  faz o que fazia: gira, desmonta e gasta durabilidade. Em qualquer outro bloco faz o que a do BuildCraft
  fazia, sem gastar: gira motores, bombas e blocos do jogo, e mexe nos tubos e nas portas lógicas. A lógica
  do BuildCraft virou `buildcraft/core/item/BuildCraftWrench`, uma rotina sem item. A receita que vale é a do
  IC2; o conector de marcadores e a receita da copiadora de portas lógicas pedem essa chave.
- **Um livro-guia**, o `guide_book`, dado uma vez só na primeira entrada. A tela é uma só
  (`nexus/client/GuideBookScreen`), com três abas em cima (IndustrialCraft 2, BuildCraft, Industrial
  Foregoing) e os mesmos capítulos e textos que cada livro tinha.
- **Nomes no jogo:** Tanque Básico, Bomba Elétrica, Tubo do Poço de Mineração, Fertilizante de
  Crescimento; em inglês, o trocador de calor do BuildCraft virou *Refinery Heat Exchanger*, porque o
  permutador do reator do IC2 também se chama *Heat Exchanger*.
- **Prova nova:** `nexus/test/NexusGameTest` (306 provas no mundo passam). Os itens repetidos sumiram, a chave do IC2 gira uma fornalha
  sem se gastar, e o leite é um só e tira os efeitos de um porco.
- **Não verificado em tela:** o livro com abas compila e abre pelo mesmo caminho do antigo, mas só o teste
  em jogo mostra se as abas ficaram bem postas.

### Fatia 3 — subir para o 26.4 ✅
Gradle 9.8.2, o daemon do Gradle em Java 25 (`gradle/gradle-daemon-jvm.properties`), Loom 1.19, Fabric
API `0.169.3+26.4`, loader `0.20.1`. Os nomes se conferiram nas fontes descompiladas e na jar remapeada antes
de escrever. O `build.gradle` passou a pedir `-Xmaxerrs 10000`, para a troca de versão mostrar a lista inteira
de erros de uma vez (eram 418).

**O que o 26.4 mudou e como ficou aqui:**
- **Fluidos:** um objeto por fluido em vez do par parado/corrente. `IC2Fluid`, `IMFluid` e `BCFluid` viraram
  uma classe cada, com as mesmas inclinações e velocidades de antes.
- **Combustível em dados:** `nexus/Fuel` lê o componente `cooking_fuel` com o contexto de máquina do próprio
  jogo; o coque ganhou `context_int_provider/cooking/time_coke.json` (o dobro do carvão, como no IC2).
- **Dispensador em dados:** a caixa de sucata virou `ScrapBoxDispenseBehavior` com `dispense_behavior/scrap_box.json`;
  o fertilizante de crescimento usa o comportamento da farinha de osso do próprio jogo.
- **Geração do mundo:** `SpringFeature` e `OilWellFeature` viraram o novo `Feature`, e `worldgen/configured_feature`
  virou `worldgen/feature` no formato novo (minérios, seringueiras, fonte e poço de petróleo).
- **Tabelas de saque:** as 275 que tinham condição ou função foram reescritas no formato novo. O antigo era
  ignorado sem erro: a BatBox e a unidade de armazenamento perdiam o que guardavam ao quebrar.
- **Enxada elétrica:** arar virou o componente `block_transformer`; ela ganhou o mesmo das enxadas comuns.
- **Tags de reparo:** `advanced_alloy` e `no_repair` passaram a existir como arquivo (o 26.4 não carrega sem elas).
- **Telas, encaixes, sons, teclas e desenho:** telas sem mouse nos parâmetros, `Slot.Section` nos 52
  encaixes, `BlockSoundSets`, teclas por `InputConstants`, giros por `rotate(Axis, ...)`, os registros de tela e
  de desenho por `nexus/client/ClientRegistries`.
- **Poções:** o Potion Enervator usa as receitas `brewing` do jogo.
- **Limpeza:** a pasta morta `data/minecraft/tags/blocks` (no plural, ignorada desde a 1.21) saiu; tudo dela
  já estava em `tags/block`.

**Prova:** 306 provas no mundo e 23 testes JUnit passam no 26.4. A do fungo do Nether mudou: o mundo de
provas do 26.4 é um deserto plano (era planície), onde a muda comum morre de seca na primeira batida, fiel ao
IC2. A prova planta com resistência máxima para medir só a areia das almas.

**Não verificado em tela:** os fluidos com o desenho novo, as telas e a geração do mundo só o teste em jogo mostra.

### Fatia 4 — acabamento ✅
- **Abas do criativo:** Craft Energy, IndustrialCraft 2, BuildCraft e Industrial Foregoing, os mesmos nomes
  das abas do livro-guia (antes eram IndustrialCraft 2 Reborn, BuildCraft Reborn e Industrial Machines).
- **Conquistas:** as duas árvores se chamam BuildCraft e Industrial Foregoing; a raiz do BuildCraft mostra a
  engrenagem de madeira, como a aba dele, em vez da chave inglesa que agora é a do IC2. As 36 conquistas
  apontam para pais, itens, fundos e textos que existem, nos dois idiomas.
- **Livro-guia:** a abertura de cada parte fala da parte, não de um mod à parte ("Bem-vindo à parte do
  BuildCraft!"); o fertilizante e o canudo citam o nome certo. No inglês, os números estavam no jeito
  brasileiro (`0,1 CWh`, `13.800 MV`, `2.147.483.647`) e passaram para o inglês.
- **README:** a frase do Tainan, e só ela.
- **Versão `1.0.0`.**

**Falta:** o teste em jogo do Tainan (fluidos, telas, livro com abas e geração do mundo).

### Depois da 1.0.0 — primeiro teste em jogo
- **O jogo não abria:** os registros de cliente do 26.4 recusam o mesmo objeto ou a mesma chave duas vezes
  (no 26.2 o segundo sobrescrevia). `ClientRegistries` agora embrulha cada registro num objeto novo, e a
  perfuratriz a laser não recebe mais a prévia de área por cima do feixe dela. As provas não pegam isso porque
  não carregam o cliente.
- **Modelos dos fluidos:** os 20 fluidos do IC2 ganharam estado de bloco e modelo só de partícula (faltavam
  desde o ic2-reborn no 26.2 e enchiam o log de avisos).
- **Conquista "Mergulho Pegajoso":** era dada ao entrar no mundo. No 26.4 o `enter_block` lê `blocks`, e o
  `block` antigo era ignorado calado. Corrigido, com prova.
- **Nomes:** nada de nome original à vista do jogador. IndustrialCraft 2 → **Industrial Core**, BuildCraft →
  **BuildWorks**, Industrial Foregoing → **Foreworks**, nas abas do livro e do criativo, nas conquistas, nas
  teclas e nos textos. Os créditos de licença da descrição do mod continuam com os nomes originais.
- **Livro-guia em seis abas:** Bem-vindo (o que é o mod e as três partes: Core, Build e Following),
  Energia (tudo de energia, juntando os capítulos que estavam espalhados nas três partes, mais as unidades
  antigas MJ e FE), Nuclear (14 capítulos só do reator, escritos a partir do `ReactorLogic` e do
  `ReactorComponentItem`), Core, Build e Following. O Foreworks passou a se chamar **Following Machines**.
  A tabela das abas mora em `nexus/GuideContents` e uma prova JUnit confere os dois idiomas contra ela.
- **Tamanho do livro:** era 360×232 e, na escala automática de uma tela larga e baixa, as abas saíam do
  alto da tela. Agora é 296×180, as abas têm o tamanho do nome, e o texto que não cabe no papel continua
  na página seguinte.
- **Prova dos números do livro:** o "Primeiro reator" (barra dupla com quatro ventilações) fica frio e dá
  10.000 CW, e cada barra dá a energia e o calor que o capítulo "Energia e calor" diz.
- **Tradução total do pt-BR:** nenhum nome em inglês no jogo em português, nem nome próprio nem sigla.
  Siglas tiradas das palavras em português: Caixa de Baterias, Unidade de Energia de Cobre (UEC), Unidade
  Elétrica Multifuncional (UEM), Unidade de Armazenamento Multifuncional (UAM), transformadores BT/MT/AT/EAT,
  Gerador Termoelétrico de Radioisótopos (GTR) e a **Unidade Única de Matéria (UUM)** no lugar da UU-matter.
  Os termos seguem o pt-BR oficial do Minecraft: upgrade = melhoria, slot = espaço, mob = criatura,
  tick = tique; Redstone, Slime, Ender, Nether, Wither e TNT ficam como no jogo. Addon virou módulo, chipset
  virou chip, hazmat virou antirradiação, jetpack virou mochila a jato, sunnarium virou solário e as plantas
  de nome latino ganharam forma portuguesa (Cíprio, Estânio, Plumbisco...). O livro foi reescrito com os
  nomes novos. Uma prova JUnit confere que o pt-BR tem todas as chaves do inglês e nenhuma das palavras
  antigas.
- **Livro-guia em planta de engenharia:** papel azul quadriculado com moldura, marcas de canto e carimbo
  ("Folha N de 7", numa plaquinha embaixo do livro), desenhado à mão em `client/guide/Blueprint` (nada de
  textura do Thaumcraft). Cada aba é um mapa de capítulos ligados por linhas em ângulo reto; o que não cabe na
  folha ganha barras de rolagem embaixo e do lado, e anda também com a roda do mouse (Shift para os lados)
  ou arrastado; o capítulo
  lido ganha um canto marcado. O capítulo abre em páginas duplas: texto, depois as receitas de bancada e de
  fornalha lidas do próprio `data/industrialnexus/recipe` (os rótulos trocam de item a cada segundo), e por
  fim as estruturas em 3D, giráveis com o mouse, mostradas camada por camada, com a lista de materiais ao
  lado. As estruturas (primeira instalação, reator com seis câmaras, reator a fluido e perfuração a laser)
  ficam em `nexus/GuideStructures` e são desenhadas por um `PictureInPictureRenderer` do Fabric; o estado do
  desenho é entregue por um acessor de mixin, porque o 26.4 não tem caminho público para isso.
  **Paginação em fluxo** (`client/guide/PageFlow`, depois do primeiro teste do Tainan): nada começa página à
  força. A receita entra logo abaixo do fim do texto se couber, nome comprido quebra em duas linhas (e ainda
  cabem duas por página), a lista de materiais virou uma fileira de casas com a quantidade no canto e aproveita o
  fim da página da esquerda antes da vista, e a vista estica para ocupar o que sobra. O livro passou a 300×184.
  Capítulos que falavam de uma peça sem mostrar a receita ganharam a receita (o Triturador no "Por onde
  começar", o Reator Nuclear na "Montagem", a manivela e o Stirling cinético, o comprimido de iodo e os blocos
  reforçados, o formador de metal e a enlatadora, os marcadores, o plástico, entre outros).
  **Nome do bloco na vista em 3D:** com o mouse em cima, a vista para de girar e o balão diz que bloco é aquele
  (`client/guide/ViewPick` desfaz o giro do desenho e acha o bloco mais perto de quem olha, pela forma dele).
  Provas: JUnit confere o mapa (ligações só para a coluna seguinte), que cada receita existe nos dados e que
  cada planta é bem formada; uma prova de mundo monta as quatro plantas letra por letra e confere que
  funcionam (nove colunas, reator a fluido formado, perfuratrizes acham a base, energia chega ao triturador);
  e uma prova de cliente (`runClientGameTest`, fora do `build`) fotografa os mapas e alguns capítulos em
  `build/run/clientGameTest/screenshots`.

### v1.0 — fechada em 2026-12-12

- **Steelworks**, o porte do Immersive Engineering 12.4.2-194 (de BluSunrize e Damien A.W. Hazard) para o 26.4,
  entra como quinta parte (`net.industrialnexus.steelworks`, aba própria no criativo e no livro): as 97 fatias do
  porte, os illagers do IE (8s a 8u) e as duas fatias que fecham a versão — a reciclagem no forno a arco (8v) e a
  poção líquida com o biodiesel de alto cetano (8w). Ficam de fora os shaders do IE e o Alfaiate. O passo a passo,
  os desvios e as provas estão em `docs/STEELWORKS.md`.
- O código e as texturas do Steelworks ficam só no repositório local até o contato com os autores do IE; nada dele
  vai para o GitHub sem o repositório ser privado.
- Provas na hora de fechar: 916 provas de mundo no `build` e a prova de cliente com as fotos do livro e das
  máquinas.

### v1.1 — Armazenamento Avançado (em andamento, 2026-12-13)

Sexta parte (`net.industrialnexus.storage`, aba **Armazenamento Avançado** no criativo): rede de armazenamento
digital, com a ideia do Applied Energistics 2 (26.1.15-beta, NeoForge). **Não é cópia do código nem das texturas
dele:** o jar não foi descompilado, o código foi escrito do zero no jeito das outras partes, os nomes são daqui e
as texturas são desenhadas por `docs/ferramentas/armazenamento.mjs`, que também gera modelos, estados de bloco,
saque, receitas e traduções (pode rodar de novo à vontade).

**Fatia 1 — a rede básica**
- **Controlador de Rede:** recebe energia do Craft Energy (220 MV, até 4.400 CW, reserva de 50 CWh) e paga a rede a
  cada tique: 200 CW dele, 50 por aparelho e 25 por disco. Sem energia, ou com dois controladores, a rede para; os
  discos não perdem nada.
- **Cabo de Dados:** liga blocos de rede que não estão encostados (blocos encostados já se ligam sozinhos).
- **Baia de Discos:** dez discos. Canos podem pôr discos, mas não tirar.
- **Discos de Armazenamento** de 1k, 4k, 16k, 64k e 256k: 8.192 itens por "k" e até 63 tipos cada. O conteúdo mora
  no próprio item (componente `disk_contents`), então o disco pode ser levado para outra rede.
- **Terminal de Armazenamento:** grade de 9 × 6 em ordem alfabética, busca (`@` procura pelo mod), rolagem,
  clique esquerdo (pilha), direito (meia pilha, ou guarda um) e shift (direto para o inventário, e do inventário
  para a rede).
- **Barramentos de Importação e de Exportação:** 64 itens a cada 10 tiques, com nove amostras de filtro.
- **Receitas** só com materiais do jogo (quartzo, redstone, ferro, ouro, diamante, netherita).

**Como a rede é achada:** `StorageNetworks` anda de bloco em bloco a partir de qualquer peça (até 4.096 blocos),
guarda o resultado e joga fora quando um bloco de rede é posto ou tirado, ou depois de 100 tiques.

**Fatia 2 — fabricar e automatizar**
- **Terminal de Fabricação:** o terminal com quatro linhas de rede e uma bancada 3 × 3. A cada item fabricado, as
  casas que esvaziaram pegam outro igual na rede; ao fechar a tela, o que sobrou na bancada volta para a rede (ou
  para o jogador, se não couber). A bancada mora no menu, não no bloco. O menu e a tela do terminal passaram a
  aceitar outra arrumação (`TerminalMenu.rows()` e `inventoryY()`, `TerminalScreen.extractExtras`).
- **Porta de Rede:** mostra a rede a canos e funis por qualquer face (`network/NetworkStorage`). Os discos gravam na
  hora e não sabem desfazer, então durante a transação nada toca neles: fica anotado e só vai para os discos quando
  a transação de fora fecha. Se nesse meio-tempo faltar espaço, a sobra cai no chão ao lado da porta.
- **Livro-guia:** oitava aba, **Armazém** (`storage`), com cinco capítulos e as receitas de tudo.

**Fatia 3 — acesso sem fio**
- **Ponto de Acesso Sem Fio** (aparelho da rede) e **Terminal Sem Fio** (item): clicar no ponto vincula o terminal
  (componente `linked_point`); usado em outro lugar, abre o terminal da rede se estiver na mesma dimensão e a até
  48 blocos. Para o cliente é o menu do terminal comum; só o servidor usa `WirelessTerminalMenu`, que fecha fora do
  alcance ou sem o aparelho na mão. O terminal sem fio não gasta energia própria: o ponto conta como aparelho.
- **Livro-guia:** capítulo "Acesso sem fio"; as abas, que com oito nomes ficavam cortadas, agora usam a largura da
  tela antes de encolher.

**Fatia 4 — fabricação automática**
- **Padrão em Branco** e **Padrão Gravado** (`craft/CraftPattern`, componente `crafting_pattern`): o botão Gravar
  do Terminal de Fabricação grava a receita da bancada. Os ingredientes são exatos (sem trocar um tipo de tábua por
  outro) e só valem receitas de bancada; receitas de máquina ficam para depois.
- **Montador de Padrões** (`pattern_assembler`; o nome `assembler` já é da Montadora do Steelworks): guarda nove
  padrões. A fila mora no controlador, que a cada 10 tiques faz uma fabricação por montador, a 1.000 CW cada.
- **Pedidos:** no terminal, Ctrl + clique (ou clique simples no que não há em estoque). `craft/CraftPlanner` monta a
  fila sobre uma cópia do estoque, fabricando antes o ingrediente que falta e tem padrão. Nada é reservado: faltou
  ingrediente na hora, o resto do pedido é largado, sem perder item. A fila passou a ser salva na fatia 10.

**Fatia 5 — barramento de armazenamento**
- O inventário à frente conta como parte da rede (`StorageBusBlockEntity`). Com filtro, o item vai para lá antes dos
  discos; sem filtro, só o que não couber neles. A Porta de Rede não enxerga esses inventários, só os discos: mexer
  neles pede transação própria, que não pode abrir no fecho de outra.

**Fatia 6 — fluidos**
- **Discos de Fluidos** (1k a 64k, 64 baldes por "k", 9 fluidos por disco) na mesma baia. A Porta de Rede serve
  fluidos a canos e tanques (`NetworkFluidStorage`). No terminal os fluidos aparecem na grade; balde vazio enche,
  botão direito com balde cheio despeja. Não há barramentos de fluido ainda.

**Cuidado com o gerador:** `docs/ferramentas/armazenamento.mjs` agora se recusa a sobrescrever arquivo que o git já
guarda (fora as traduções e a tag de picareta), depois de ter pisado nos arquivos da Montadora do Steelworks.

**Fatia 7 — automação fina e energia**
- **Emissor de Nível:** sinal de redstone enquanto a rede tem, somando as amostras, pelo menos o limite dos botões.
- **Barramentos de Fluidos** (importação e exportação): um balde por passo entre a rede e o tanque à frente; as
  amostras são baldes cheios.
- **Plano de Colocação** e **Plano de Quebra:** um bloco por segundo. O de quebra colhe como picareta de diamante,
  não quebra peça de rede nem bloco inquebrável, e não age se o que cair não couber na rede.
- **Célula de Energia da Rede:** 400 CWh; o controlador cobra dela quando a reserva própria não paga o tique.

**Fatia 8 — cabos coloridos**
- Um corante pinta o Cabo de Dados (balde de água limpa). Cabos de cores diferentes não se ligam, nem no desenho
  nem na busca da rede (`DataCableBlock.linked`); cabo sem cor liga com qualquer um. A cor é uma propriedade do
  bloco, não um bloco por cor; o cabo pintado solta o cabo comum ao ser quebrado.

**Fatia 9 — materiais próprios**
- **Minério de Quartzo Ressonante** (pedra e ardósia), gerado no mundo comum da camada -32 à 48; solta 1 ou 2 quartzos.
- **Carregador de Quartzo** e **Prensa de Circuitos** (`MaterialMachineBlockEntity`, máquina elétrica comum, fora da
  rede): quartzo → quartzo carregado; ouro + Cristal de Sinal → Processador de Dados; diamante + Processador de Dados
  → Processador Avançado. As receitas das duas ficam no código, não em arquivos de receita.
- **Cristal de Sinal** (bancada: quartzo carregado + redstone + quartzo do Nether → 2).
- Mudou a progressão: o Processador de Dados **não se faz mais na bancada**, o Cabo de Dados pede Cristal de Sinal, e
  o controlador e os discos de 64k/256k pedem o Processador Avançado.
- O livro-guia passou as abas das partes para uma coluna à esquerda da folha (`GuideBookScreen`).

**Fatia 10 — fila salva**
- A fila de fabricação do controlador é gravada com ele e volta ao recarregar o mundo. Continua sem reserva de
  ingredientes: se alguém tirar um ingrediente no meio, o resto do pedido é largado.

**Fatia 11 — máquinas na fabricação**
- **Padrão de processamento:** o mesmo item do padrão gravado, com `processing`. No Terminal de Fabricação, a grade é
  o que entra (um item por casa) e a pilha no cursor é o que sai; nenhuma receita é conferida.
- **Provedor de Padrões** (seis direções): guarda nove padrões de processamento e põe os ingredientes no inventário à
  frente, tudo ou nada. A fila do controlador espera a rede ter o resultado (contagem na hora do envio + o que o
  padrão dá) antes de seguir; uma máquina por vez. Trazer o resultado de volta é do jogador (barramento de
  importação). O controlador ganhou o botão **Cancelar** para largar uma fila presa.
- **Interface de Rede:** nove casas de estoque com amostra; com amostra a rede mantém a casa cheia, sem amostra o que
  cair nela vai para a rede.

**Fatia 12 — discos avulsos, pontes e melhorias**
- **Porta de E/S de Discos:** quatro casas de entrada e quatro de saída. No modo de esvaziar, o conteúdo do disco vai
  para a rede; no de encher, o que a rede tem vai para o disco (botão Trocar). Vale para discos de itens (8.192 itens
  por passo) e de fluidos (64 baldes por passo). O disco pronto passa para a saída, de onde canos tiram. No modo de
  encher, "pronto" é disco cheio ou um passo sem mover nada: com a rede vazia o disco sai na hora.
- **Ponte de Longa Distância** e **Cristal Vinculado:** a receita dá dois cristais; usar os dois juntos na mão grava
  neles a mesma frequência (componente `bridge_frequency`). Uma ponte com um cristal se anota numa lista por mundo
  (`StorageNetworks.bridges`), e a busca da rede pula de uma ponte para a outra do mesmo par. Só dentro da mesma
  dimensão e com as duas pontas carregadas.
- **Melhorias nos barramentos:** os de importação e de exportação, de itens e de fluidos, têm uma casa de addon que
  aceita as Melhorias de Velocidade que as máquinas já tinham (×4 e ×16 por passo). Não há itens novos de cartão. Com
  melhoria, o de importação passa a varrer várias casas do inventário no mesmo passo.

**Fatia 13 — reserva de ingredientes**
- O plano de fabricação diz quanto do estoque de hoje ele gasta (`Plan.uses`). Feito o pedido, isso sai da rede e
  fica separado no controlador (`held`, salvo com ele); os passos tiram dali antes de tirar da rede, e o que fabricam
  fica separado enquanto um passo adiante ainda precisa. O que sobra volta para a rede a cada passo. Cancelar devolve
  tudo; quebrar o controlador derruba os separados no chão.
- O resultado de um padrão de processamento volta pela rede (barramento de importação), fora da reserva.
- A tela do controlador não mostra quanto está separado.

**Fatia 14 — telas na arrumação do mod original**
- O dono pediu as telas com a mesma disposição do mod original. As texturas continuam desenhadas por código.
- **Terminal:** título curto e busca no cabeçalho; quatro botões do lado de fora, à esquerda (ordem por nome,
  quantidade ou mod; mostrar guardados, fabricáveis ou os dois; sentido; foco da busca). As escolhas valem até fechar
  o jogo. Falta o painel de discos de visão à direita e a aba do estado da fabricação.
- **Prensa de Circuitos:** três entradas (cima, meio, baixo) com setas para a saída grande e a barra de trabalho ao
  lado; sem a barra de energia. O Processador Avançado passou a pedir um Cristal de Sinal na casa de baixo.
- **Baia de Discos:** duas colunas de cinco. **Porta de E/S:** 2×3 de cada lado, com seis discos por lado.
  **Barramentos de importação e exportação:** filtro 3×3 no meio.
- Para isso a tela genérica das máquinas (`machines`) ganhou casas em posições soltas, retângulos de enfeite, barra
  de trabalho solta e altura a mais; quem não pede nada disso fica como estava.

**Fatia 15 — texturas do mod original**
- Decisão do dono (16/12/2026): as texturas passam a vir direto da pasta descompactada do mod original, em vez de
  desenhadas por código. O código e os nomes continuam próprios.
- `docs/ferramentas/armazenamento_originais.mjs` copia 54 imagens (itens, blocos, cabos e cinco folhas de tela) e
  compõe 10 faces (terminais, barramentos, montador, ponte) a partir das peças de lá; `png_leitura.mjs` lê PNG. A
  origem vem de `AE2_ORIGINAL` ou do caminho padrão; sem a pasta, o gerador não redesenha o que já está no projeto.
- **Licença:** as imagens são do Applied Energistics 2, CC BY-NC-SA 3.0 (crédito, sem uso comercial, mesma licença
  ao redistribuir). O crédito está em `textures/block/storage/CREDITOS.txt`. Isso vale para o jar se ele for
  distribuído com essas imagens.
- **Telas com a folha original de fundo:** terminal (fatias de cabeçalho, linhas e pé), prensa, baia, porta de
  discos e interface, com as casas nas posições das definições de tela de lá. A tela genérica ganhou `background` e
  `progressSprite`. Os barramentos voltaram a uma fileira de nove, como na versão que está na pasta.
- **Ainda desenhado por código:** minérios, Porta de Rede, Ponto de Acesso, frentes do Carregador e da Prensa (lá
  são modelos 3D com folha própria), e as telas do terminal de fabricação, barramentos, emissor, provedor,
  montador, controlador e ponte. Barramentos, terminais e planos lá são peças presas ao cabo; aqui seguem cubos.

**Fatia 16 — mais telas e os modelos 3D do original**
- Folha original de fundo também no terminal de fabricação (grade 3×3 e resultado nas posições de lá), nos
  barramentos (duas fileiras de nove filtros), no provedor e no montador (os nove padrões na grade 3×3).
- O provedor ganhou as nove casas de **retorno**: o que a máquina, um cano ou um funil puser ali vai para a rede.
- Prensa, Carregador e Ponto de Acesso usam o modelo 3D e a folha de textura de lá (o gerador copia o modelo e
  troca o caminho da textura); os três blocos passaram a `noOcclusion`.
- **Ainda desenhado por código:** minérios, Porta de Rede, e as telas do carregador, emissor, controlador e ponte.

**Fatia 17 — cartões de melhoria, ferramentas de quartzo e chave**
- `AddonItem.Type` ganhou `REDSTONE_CONTROL`, `FILTER_CAPACITY`, `FILTER_INVERTER` e `FUZZY_MATCH`; os itens são
  `redstone_card`, `capacity_card`, `inverter_card` e `fuzzy_card` (texturas do original).
- Barramentos de importação, exportação e armazenamento têm quatro casas de melhoria. Capacidade libera a segunda
  fileira do filtro (9 → 18); difuso casa pelo item, sem componentes; redstone (importação/exportação) só trabalha
  com sinal; inversor (armazenamento) troca "só estes" por "menos estes". `BusBlockEntity.passes` concentra a regra.
- Ferramentas de Quartzo Ressonante (espada, picareta, machado, pá, enxada; nível de ferro, 250 usos) e a Chave de
  Quartzo (`QuartzWrenchItem`): vira a frente de barramentos/planos/emissores; agachado, desmonta o aparelho.
- Guia: capítulos `cards` e `tools`.

**Fatia 18 — disco portátil**
- `TerminalMenu` ganhou a "fonte" (`sourceOnline/Contents/Insert/Extract`), que por padrão é a rede.
  `PortableDiskMenu` troca a fonte pelo disco da mão: mesmo tipo de menu e mesma tela no cliente, sem fabricação
  nem fluidos; fecha se o disco sair da mão.
- `PortableDiskItem` (`portable_disk_1k…256k`) estende `DiskItem` com metade da capacidade; serve na baia como
  qualquer disco. Modelo em quatro camadas com as texturas do original. Sem energia (lá gasta; aqui não).
- Receita: baú + disco do tamanho + Célula de Energia da Rede (o conteúdo do disco usado não vem junto).

**Fatia 19 — cartão de memória e cartões nos fluidos e planos**
- Barramentos de fluidos aceitam velocidade, redstone e capacidade; planos aceitam redstone, capacidade e difuso
  (o de quebra, também o inversor).
- `MemoryCardItem` (`memory_card`, componente `card_memory`): agachado copia o filtro de um barramento/plano/emissor,
  em pé cola em outro. As melhorias não vão junto.
- `BusBlock.useItemOn` devolve PASS para a chave e o cartão de memória: sem isso o clique em pé abria a tela do
  barramento em vez de girar/colar (a chave da fatia 17 tinha esse defeito em jogo).

**Fatia 20 — disco de visão e bancada de discos**
- `ViewDiskItem` (`view_disk`) guarda uma lista de amostras no componente `card_memory`.
- `DiskWorkbenchBlockEntity` (`disk_workbench`, fora da rede): casa do disco + 18 amostras, botão Gravar. Fundo
  com a folha da bancada do original; `MachineInventory.setFramed` desenha as molduras que a folha não traz.
- Os terminais de bloco ganharam `TerminalBlockEntity` (cinco casas de disco de visão, num painel à direita da
  tela). `TerminalMenu.visible` filtra o que vai para o cliente pelos itens das amostras. O terminal sem fio e o
  disco portátil não têm painel. Terminais postos antes desta fatia precisam ser recolocados para ganhar o painel.
- O painel é desenhado por código (o original monta o dele em tempo de execução, sem folha própria).

**Fatia 21 — estado da fabricação, canais, túneis, conquistas e espacial**
- **Estado da fabricação:** aba no canto de cima do terminal; abre um quadro por cima da grade com a fila da rede
  resumida por item (`TerminalQueuePayload`, `NetworkControllerBlockEntity.queueSummary`) e o botão Cancelar
  (`TerminalActionPayload.CANCEL_QUEUE`).
- **Canais:** `covered_data_cable` (8) e `dense_data_cable` (32), além do cabo fino (8). `StorageNetworks.unchanneled`
  dá um canal por aparelho em cada cabo do caminho mais curto até o controlador, os mais perto primeiro; quem fica
  sem canal sai das listas da rede e `StorageNetworks.find` devolve nulo para ele. Controlador, células de energia e
  pontes não gastam canal; aparelho encostado em aparelho não tem limite. O controlador mostra "Sem canal: N".
  **Redes antigas com mais de oito aparelhos atrás de um cabo fino passam a perder aparelhos.**
- **Túneis ponto a ponto:** `p2p_tunnel` (`TunnelBlockEntity`), itens e fluidos, vinculados pelo Cartão de Memória
  (agachado copia e marca a entrada; em pé cola e marca a saída). Sem energia nem redstone.
- **Conquistas:** 16, em `data/industrialnexus/advancement/storage`, geradas pelo `armazenamento.mjs`.
- **Espacial:** `spatial_io_port` (`SpatialPortBlockEntity`) e `spatial_disk_2/8/16`. O cubo à frente da porta
  troca de lugar com o que o disco guarda; os blocos ficam em `SpatialStore` (salvo com o mundo principal), e o
  disco leva só o número. Diferenças do original: sem pilares (o cubo é fixo pela porta e pelo lado do disco), sem
  dimensão própria, sem gasto de energia, criaturas não vão junto, e os lados são 2/8/16 em vez de 2/16/128.

**Fatia 22 — energia própria, descarte, chave de rede e blocos de construção**
- **Câmara de Vibração:** `vibration_chamber` (`VibrationChamberBlockEntity`, filha da célula de energia): queima
  combustível de fornalha e a rede cobra dela como de uma célula; 1,2 kCW enquanto queima. Não aceita energia de fora.
- **Célula de Energia Densa:** `dense_energy_cell`, oito vezes a comum (`EnergyCellBlockEntity.dense`).
- **Condensador de Matéria:** `matter_condenser` (`CondenserBlockEntity`), fora da rede. Modos lixeira, Esfera de
  Matéria (256 itens) e Singularidade (256.000), trocados por botão (no original o modo depende do componente de
  armazenamento posto na máquina).
- **Chave de Rede:** `toggle_link` e `inverted_toggle_link` (`ToggleLinkBlock`), bloco inteiro; `DataCableBlock.linked`
  nega a ligação quando a chave está desligada.
- **Blocos de construção:** bloco, cortado, liso, tijolos, talhado e pilar de quartzo ressonante; bloco de cristal de
  sinal; pedra meteórica, lisa, tijolos e tijolos pequenos. Sem lajes, escadas e muros. A pedra meteórica sai de
  receita (não há meteoritos no mundo).
- **Conserto:** o modelo da Bancada de Discos usava `cube_top`, que o 26.4 não tem (aparecia sem textura).

**Fatia 23 — formas dos blocos, Baú de Disco e redstone pelo túnel**
- **Lajes, escadas e muros:** 33 blocos (`ASBlocks.SHAPES`, pelo nome), para os 11 blocos de construção. Os estados
  saem dos de `clinker_brick_*` com os modelos trocados; o gerador passou a mexer também em
  `tags/block/{slabs,stairs,walls}.json`.
- **Baú de Disco:** `disk_chest` (`DiskChestBlock`, `DiskChestBlockEntity`, `DiskChestMenu`): um disco, aberto na tela
  do terminal, sem rede nem energia. No original ele também entra na rede e gasta energia.
- **Redstone pelo túnel:** `TunnelBlock` (filho do barramento) solta pela frente da saída o sinal que a entrada lê
  na frente dela (`TunnelBlockEntity.emitted/received`). É o mesmo bloco dos itens e fluidos, não um túnel à parte.

**Fatia 24 — quartzo que cresce e ferramentas de energia**
- **Quartzo brotador:** `budding_resonant_quartz` (`BuddingQuartzBlock`) e os estágios `small/medium/large_quartz_bud`
  e `quartz_cluster` (a classe do aglomerado de ametista do jogo). Um só brotador, que se gasta (1 em 12 por
  crescimento); o original tem quatro graus de brotador. Sai de receita, porque não há meteoritos.
- **Acelerador de Crescimento:** `growth_accelerator` (`GrowthAcceleratorBlockEntity`), aparelho de rede: um tique a
  mais por segundo em cada brotador vizinho. No original é movido a energia própria ou manivela.
- **Manipulador de Entropia** e **Cajado Carregado:** `EntropyManipulatorItem` e `ChargedStaffItem`, filhos do
  `ElectricItem` do Craft Energy (carregam como as outras ferramentas elétricas).

**Fatia 25 — monitor, coprocessador, âncora e cabos inteligentes**
- **Monitor de Armazenamento:** `storage_monitor` (`StorageMonitorBlock`, `StorageMonitorBlockEntity`) e o desenho no
  mundo em `client/StorageMonitorRenderer` (item na frente e contagem numa etiqueta embaixo). Bloco inteiro; no
  original é peça de cabo e dá para tirar itens por ele.
- **Coprocessador de Fabricação:** `crafting_coprocessor` (`NetworkDeviceBlock`); `StorageNetwork.craftSteps()` soma
  montadores e coprocessadores, e é o que a fila do controlador usa. O original tem CPUs em multibloco; aqui a fila
  continua no controlador.
- **Âncora Espacial:** `spatial_anchor` (`SpatialAnchorBlockEntity`): prende o chunk com a rede ligada.
- **Cabos inteligentes:** `smart_data_cable` (8) e `dense_smart_data_cable` (32), só a pele; não mostram o uso dos canais.

**Fatia 26 — meteoritos, canhão de matéria e aplicador de cor**
- **Meteoritos:** `world/MeteoriteFeature` (no 26.4 a feature é uma interface com `codec()`, registrada em
  `Registries.FEATURE_TYPE`), `worldgen/feature` e `placed_feature/meteorite.json` (1 em 160 chunks, na superfície),
  ligada aos biomas do mundo comum em `AdvancedStorage`. Bola de pedra meteórica com o brotador no miolo; sem o baú
  de prensas do original (as prensas daqui não existem como item).
- **Canhão de Matéria:** `MatterCannonItem`: disparo em linha reta com Esfera de Matéria, só dano em criaturas (o
  original aceita outras munições e quebra blocos).
- **Aplicador de Cor:** `ColorApplicatorItem` e o componente `applicator_color`: pinta cabos só com carga (o original
  gasta bolas de tinta e pinta outros blocos).
- Os dois são modelos 3D do original (`item3d` no `armazenamento_originais.mjs`).

**Fatia 27 — ferramentas de quartzo do Nether, vidros, luminária e células**
- **Ferramentas de quartzo do Nether:** `nether_quartz_{sword,pickaxe,axe,shovel,hoe,wrench}`, material `NETHER_QUARTZ`
  (mesmos números do quartzo ressonante), reparo pela etiqueta `nether_quartz_tool_materials`.
- **Vidros:** `quartz_glass` e `vibrant_quartz_glass` (luz 15), `TransparentBlock`. A textura é o vidro com a moldura
  inteira por cima; o original liga as molduras de blocos vizinhos, aqui cada bloco tem a sua.
- **Luminária de Quartzo:** `quartz_fixture` (`QuartzFixtureBlock`), modelos do original, luz 14, cai sem apoio.
- **Energia:** `energy_acceptor` (`EnergyCellBlockEntity.acceptor`, um décimo da célula) e `creative_energy_cell`
  (`CreativeEnergyCellBlockEntity`, sempre cheia, sem receita).

**Fatia 28 — ferramentas de cristal de sinal, detector de luz, TNT minúscula e monitor de conversão**
- **Ferramentas de Cristal de Sinal:** `signal_crystal_{sword,pickaxe,axe,shovel,hoe}`, material `SIGNAL` (nível de
  diamante, 750 usos). Receita sem forma: a ferramenta de quartzo ressonante mais um bloco de cristal de sinal (o
  original usa mesa de ferraria com molde; os números de lá não foram conferidos).
- **Detector de Luz:** `light_detector` (`LightDetectorBlock extends QuartzFixtureBlock`), modelos "odd" da luminária
  do original; pulso de redstone quando a luz muda.
- **TNT Minúscula:** `tiny_tnt` (`TinyTntBlock`): pavio de 2 s no próprio bloco, sem entidade; explosão de força 1,5.
- **Monitor de Conversão:** `conversion_monitor` (`ConversionMonitorBlock extends StorageMonitorBlock`), mesma block
  entity e mesmo desenho do monitor; guarda a pilha da mão e tira uma pilha da amostra.

**Fatia 29 — baús e tanque de pedra meteórica**
- **Baús:** `meteoric_chest` e `smooth_meteoric_chest` (`MeteoricChestBlock`, `MeteoricChestBlockEntity`, uma block
  entity para os dois): 36 espaços, tela do original (`gui/storage/meteoric_chest`, 176x187). O original desenha com
  o modelo de baú do jogo e abre a tampa; aqui é um modelo JSON parado, montado no gerador sobre a textura de 64x64.
- **Tanque:** `meteoric_tank` (`MeteoricTankBlockEntity`, 16 baldes), modelo do original. O fluido não aparece no
  bloco; a quantidade se vê na tela.

**Fatia 30 — disco de fluidos 256k e discos portáteis de fluidos**
- `fluid_disk_256k` e `portable_fluid_disk_{1,4,16,64,256}k` (`disk/PortableFluidDiskItem`, metade da capacidade).
- `disk/HeldFluidDiskStorage`: o disco como recipiente em `FluidStorage.ITEM`; cada movimento troca a pilha pelo
  contexto, então a transação desfaz sozinha. Troca com tanques direto da mão; o original abre um terminal de
  fluidos, aqui não há tela.

**Fatia 31 — manivela e pós**
- **Manivela:** `crank` (`CrankBlock extends QuartzFixtureBlock`), modelos do original (base e cabo, parados): cada
  clique põe 100 FE no Carregador de Quartzo em que está presa. No original o cabo gira e o giro leva tempo.
- **Pós:** `resonant_quartz_dust` e `meteoric_dust`, pelo Macerador do IC2 (`data/.../machine_recipe/macerator_*`,
  escritos pelo gerador). O pó de quartzo faz Vidro de Quartzo (receita do original); quatro pós meteóricos voltam a
  ser pedra. Sem silício nem pó de cristal de sinal.

**Fatia 32 — bússola de meteorito**
- `world/MeteoriteStore` (SavedData no mundo comum): a geração roda fora da linha do servidor, então
  `MeteoriteFeature.place` só põe o lugar numa fila e `MeteoriteStore.of` esvazia a fila antes de responder.
- `meteorite_compass` (`MeteoriteCompassItem`): usada na mão, mostra distância e rumo (oito pontos) do meteorito mais
  perto, até 2048 blocos. Modelos de base e ponteiro do original, mas o ponteiro fica parado: no original ele gira
  apontando o meteorito. Meteoritos de terreno gerado antes desta fatia não estão na lista.

**Fatia 33 — peças da CPU de fabricação**
- `crafting_unit` (`NetworkDeviceBlock`, só ingrediente), `crafting_storage_{1,4,16,64,256}k`
  (`CraftingStorageBlock`) e `crafting_monitor` (`CraftingMonitorBlock extends StorageMonitorBlock`).
- `StorageNetwork.craftStorage()` soma os "k" com canal; o controlador guarda `queueLimit` =
  `MAX_QUEUE + STEPS_PER_KILO × k`. O monitor mostra o primeiro item de `queueSummary()` e quantos faltam.
- No original as peças formam um multibloco, cada CPU é uma fila separada e o armazenamento limita o tamanho do
  pedido. Aqui valem soltas na rede e a fila continua uma só, no controlador.

**Fatia 34 — terminal de acesso a padrões e luz pelo túnel**
- **Terminal de Acesso a Padrões:** `pattern_access_terminal` (`PatternAccessBlockEntity`): mostra um provedor da
  rede por vez (onde está, quantos padrões) e o botão Abrir traz a tela dele. Para a tela ficar aberta de longe,
  `machines/machine/RemoteOpenable` (novo) é consultado em `MachineMenu.stillValid`; o provedor só aceita quem
  abriu pelo terminal e está perto dele. O original mostra todos os provedores numa grade só, com busca.
- **Luz pelo túnel:** `TunnelBlock.LIGHT` (0–15); a entrada mede a luz de bloco à frente e a saída do mesmo canal
  brilha com ela (`TunnelBlockEntity.carryLight`). O original tem um túnel só de luz; aqui o mesmo túnel leva itens,
  fluidos, redstone e luz.

**Fatia 35 — energia pelo túnel, pilar espacial e faca de corte**
- **Energia pelo túnel:** `TunnelBlockEntity.energyTunnel(face)` só na frente: a entrada é um `MachineEnergy`
  (220 MV, 4 400 CW), a saída um `GeneratorEnergy` que puxa das entradas do mesmo canal em `carryPower`. Trocar
  de papel chama `EnergyNetworkManager.invalidate`, porque a rede elétrica guarda o nó antigo.
- **Pilar Espacial:** `spatial_pylon` (`NetworkDeviceBlock`, luz 7). Só enfeita: a Porta Espacial daqui não usa pilares.
- **Faca de Corte:** `resonant_quartz_cutting_knife` e `nether_quartz_cutting_knife` (`CuttingKnifeItem`, 50 usos):
  corta bloco de quartzo em quatro cristais. No original a faca abre uma tela para nomear prensas e corta cabos.

**Fatia 36 — peças presas ao cabo**
- `block/PartShapes` (novo): placa na face da frente + miolo de cabo + um braço por vizinho da rede (menos pela
  frente), usando as seis propriedades de `DataCableBlock.CONNECTIONS`.
- Usam: `BusBlock` (barramentos, planos, túnel, emissor de nível), `StorageTerminalBlock` (os dois terminais) e
  `StorageMonitorBlock` (monitor e monitor de conversão). Ficam blocos inteiros: Provedor de Padrões, Monitor de
  Fabricação e Terminal de Acesso a Padrões.
- É só forma e desenho (`part()` no gerador faz o modelo e o blockstate multipart). A rede não mudou: cada peça ainda
  ocupa a posição inteira e liga por todos os lados; não dá para pôr duas peças no mesmo bloco, nem há fachadas.

**Fatia 37 — CPU, fachadas, terminal de acesso e peças no cabo, como no original**
- **CPU de fabricação:** `StorageNetworks.build` agrupa peças de fabricação encostadas; só vale como
  `StorageNetwork.Cpu(kilo, coprocessors)` o grupo que enche a própria caixa (bloco fechado) e tem armazenamento.
  O controlador não fabrica sozinho: `enqueue` pede uma CPU livre em que o pedido caiba (`kilo × STEPS_PER_KILO`).
  A primeira CPU usa a fila `main`, as outras uma `Job` em `extras`; salvas em `Queue`/`ExtraQueues`/`ExtraWaits`.
- **Fachadas:** todo cabo tem um `CableFacadesBlockEntity`. A fachada é o item `facade` que já existia para os
  tubos (`FacadeItem`/`FacadeRecipe`): uma placa fina por face, tirada com a Chave de Quartzo. Desenho em
  `client/CableFacadesRenderer` (o bloco copiado, achatado, por `submitMovingBlock`).
- **Terminal de Acesso a Padrões:** `PatternAccessBlock` abre `menu/PatternAccessMenu` +
  `client/PatternAccessScreen`: grade única, uma linha de nove espaços por provedor, com rolagem e busca pelo nome
  do bloco que o provedor atende. A tela escolhe o provedor de cada linha e avisa o servidor por
  `clickMenuButton(button(linha, provedor))`; os espaços leem e escrevem direto no provedor.
- **Várias peças no mesmo bloco:** o mesmo `CableFacadesBlockEntity` guarda peças por face: o block entity normal
  do aparelho, criado com o estado do bloco da peça virado para a face, salvo junto (`part_<face>`,
  `part_data_<face>`) e rodado pelo ticker do cabo. Aceita: barramentos (itens, fluidos, armazenamento), planos e
  os dois terminais (`hostable`). A rede conta uma peça como um aparelho e um canal. Para a tela:
  `machines/machine/MachineHost` (novo) é consultado em `MachineMenu`, e `PartFacePayload` diz ao cliente de
  que face é a peça. Emissor de nível, túnel e monitores ainda só existem como bloco próprio (precisam de sinal de
  redstone e de desenho por block entity vindos de dentro do cabo).

**Prova:** `storage/test/StorageNetworkGameTest` (62 provas de mundo) e `storage/test/client/AdvancedStorageClientTest`
(fotos da rede e das telas, fora do `build`).

**Não verificado em tela:** os cliques, a rolagem e a busca com o mouse de verdade. As fotos da prova de cliente
mostram que os modelos, as texturas e as telas desenham; as provas de mundo cobrem a lógica do servidor.

**Fica para as próximas fatias:** os outros cartões de melhoria (capacidade, imprecisão, redstone), canais, cabos cobertos e densos,
túneis ponto a ponto, discos portáteis, ponte entre dimensões,
armazenamento espacial, conquistas, e o envio da lista do terminal só com o que mudou (hoje vai inteira a cada
mudança).
