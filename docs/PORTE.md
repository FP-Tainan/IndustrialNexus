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

### Fatia 3 — subir para o 26.4
Gradle 9.8.2, o daemon do Gradle em Java 25 (`gradle/gradle-daemon-jvm.properties`), Loom da 26.4, Fabric
API `0.169.3+26.4`, loader `0.20.1`. Os renomes da 26.3 já são conhecidos (`ResourceLocation` → `Identifier`,
blocos tingidos num item só com o componente `DYE`, `ClickType` → `ContainerInput`...); os da 26.4 se
conferem na jar remapeada antes de escrever. **Prova:** as mesmas provas, agora no 26.4.

### Fatia 4 — acabamento
Nomes das abas, livro e conquistas revistos, README final, versão `1.0.0` e o teste em jogo do Tainan.
