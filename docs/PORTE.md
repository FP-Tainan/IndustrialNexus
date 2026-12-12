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
