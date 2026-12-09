# Industrial Machines — roteiro do port

Port do **Industrial Foregoing 1.12.13** (Buuz135, MIT) para **Minecraft 26.2 Fabric**, com energia do **Craft Energy**.
Mod id `industrialmachines`, pacote `net.industrialmachines`. Especificação extraída do bytecode em
`scratchpad/if/` (seções por grupo de máquinas).

## Decisões gerais

- **Energia:** mesma conversão do BuildCraft Reborn (1 MJ = 10 FE): **1 FE/t = 100 CW** e **1 FE = 0,1 CWh**.
  - Buffer padrão das máquinas: 50.000 FE → **5.000 CWh**.
  - Entrada máxima por tick: o dobro do consumo de trabalho (padrão do IC2 Reborn), não os 4.000 FE/t fixos do original.
- **Tensão pela potência de trabalho:** até 4.000 CW → 220 MV; até 20.000 CW → 1.000 MV; até 100.000 CW → 2.400 MV; acima → 13.800 MV.
  Geradores saem na tensão da própria potência.
- **Ciclo de trabalho (TeslaCoreLib, reconstruído):** a máquina puxa `energyRate` por tick do buffer para a barra de trabalho;
  cheia (`energyForWork`, mínimo 4 ticks), chama `work()`, que devolve a fração gasta (0 = nada feito, não gasta).
- **Sem TeslaCoreLib:** framework próprio (bloco orientado, block entity base, inventários coloridos, tanques, addons,
  área de trabalho) e GUI própria desenhada por código (painel, slots tingidos pela cor do inventário, tanques 18×54,
  barra de energia à esquerda). Carcaça de máquina (`machine_frame`) e engrenagens de ferro/ouro/diamante próprias.
- **Upgrades de velocidade** (nível 1/2) próprios, no lugar dos da TeslaCoreLib.
- **Descartado:** receitas de EnderIO/Mekanism/Thermal, controlador de buraco negro antigo, orelhas de gato, JEI,
  CraftTweaker, Baubles, download de colaboradores.
- **Ore dictionary → tags `c:`**; dicionário de fluidos e conversor de minério usam tags.
- **Borracha:** esta versão não tem árvore de borracha, folhas nem tábuas; o extrator aceita qualquer tronco e também
  o tronco de borracha do Craft Energy.
- **Bugs do original não copiados** (anotados nas seções da especificação): duplicação no controlador antigo,
  configuração do divisor perdida, esteira preta que dropa branca, base do laser que perde minério, etc.

## Sessões

| # | Sessão | Conteúdo |
|---|---|---|
| ✅ 1 | Fundação | framework de máquinas, GUI, carcaça e engrenagens, plástico e borracha, 11 fluidos com balde, addons de alcance e velocidade, lang EN/PT, gametests |
| ✅ 2 | Látex e plástico | extrator de fluido de árvore, unidade de processamento de látex, fertilizante |
| ✅ 3 | Geradores | gerador petrificado e "pitiful", biorreator, gerador de biocombustível, reator e gerador de proteína, fabricador de lava |
| ✅ 4 | Plantação | semeador, coletor de plantas (+ tosquia de folhas), injetor de fertilizante, hidratador, interagente de plantas, recriador de esporos, pescador |
| ✅ 5 | Animais e lodo | coletor de subprodutos, acelerador de crescimento, separador de filhotes, rancheiro, alimentador, abatedouro, slime rosa, compostor de esgoto, refinador de lodo |
| ✅ 6 | Mobs | detector, duplicador, triturador de mobs, trocador de aldeão, construtor de wither, ferramenta de captura |
| ✅ 7 | Magia | aplicador, extrator, invocador e refinador de encantamentos, enervador de poções, fornalha de recursos |
| ✅ 8 | Processamento | misturador de corante (+ corante artificial), fabricante por fluido, conversores de fluido e de tags, congelador, condensador de água, fábrica de pedra |
| ✅ 9 | Minério | lavadora, fermentador, peneira e processador de minério com fluidos de minério |
| ✅ 10 | Mundo | quebrador e colocador de blocos, bomba de fluido, provedor de campo de energia (+ addon), base e perfuratriz a laser com lentes |
| ✅ 11 | Armazenamento | unidade e tanque de buraco negro, controlador, etiqueta, divisor de itens |
| ✅ 12 | Esteiras | esteira (rampas, cores, fluido) e os 7 upgrades |
| ✅ 13 | Ferramentas e addons | broca infinita, alimentador de carne, canudo, addons de transferência, fortuna |
| ✅ 14 | Guia e acabamento | livro guia EN/PT, conquistas, README, ícone |
