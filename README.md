# Industrial Nexus

<p align="center"><img src="docs/capa.png" alt="Industrial Nexus" width="320"></p>

Um mod industrial só para o Minecraft moderno (Fabric), juntando quatro mods num jar:

- **Craft Energy** — energia elétrica de verdade: potência em CW (Craft Watts), tensão em MV (Mine Volts),
  corrente em RA (Red Ampères) e energia guardada em CWh. Cabos, borracha, estanho e o multímetro.
- **IndustrialCraft 2** — máquinas, geradores, reator nuclear, sistema cinético e de calor, matéria UU,
  cultivo, armaduras e ferramentas elétricas, mais o Advanced Machines e o Advanced Solar Panels.
- **BuildCraft** — tubos de itens e fluidos, motores, pedreira, bombas, refino de petróleo, portas lógicas,
  lasers e construtores.
- **Industrial Foregoing** — fazendas automáticas, animais, mobs, encantamento, minério líquido, laser de
  mineração, armazenamento de buraco negro e esteiras.

As quatro partes falam a mesma energia: um motor do BuildCraft alimenta uma máquina do IC2 sem conversor.

A single industrial mod for modern Minecraft (Fabric) that merges Craft Energy, IndustrialCraft 2,
BuildCraft and Industrial Foregoing, all running on the Craft Energy power system.

Requer / Requires: Minecraft 26.4, Fabric Loader 0.20.1, Fabric API.

Plano e histórico / Roadmap: [docs/PORTE.md](docs/PORTE.md).

## Créditos / Credits

- **IndustrialCraft 2**: porte feito com autorização do dev original.
- **BuildCraft**: criado por **SpaceToad** e mantido pela **BuildCraft Team**
  (https://www.mod-buildcraft.com/), sob a Minecraft Mod Public License.
- **Industrial Foregoing**: criado por **Buuz135**, sob a licença MIT.

Este projeto não é afiliado nem endossado pelos autores originais.
This project is not affiliated with or endorsed by the original authors.

Porte e Craft Energy: Tainan Fermino Peres

## Licença / License

**Community Mod License – Free Access & Share-Alike 1.0** ([LICENSE](LICENSE)). O código fica público e o
mod fica gratuito; material de terceiros continua sob a licença original dele (seção 15).

## Como compilar / Building

```bash
git clone https://github.com/FP-Tainan/IndustrialNexus.git
cd IndustrialNexus
./gradlew build
```

O build roda as provas no mundo (`src/gametest`) num servidor de teste; o jar sai em `build/libs`.
