<!-- =============================================================================
NEXUSWAVE-ANDROID
Copyright (C) JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>
GPL-3.0-or-later - see LICENSE
============================================================================= -->

<p align="center">
  <img src="images/NEXUSWAVE_BANNER.svg" alt="NEXUSWAVE-ANDROID banner" width="100%">
</p>

# NEXUSWAVE-ANDROID

<p align="center">
  <a href="README.md">English</a> |
  <a href="README_spa.md">Español</a> |
  <a href="README_deu.md">Deutsch</a> |
  <a href="README_fra.md">Français</a> |
  <a href="README_ita.md">Italiano</a> |
  <a href="README_jpn.md">日本語</a> |
  <a href="README_zho.md">简体中文</a> |
  <b>Português</b>
</p>

### Operação remota e supervisão em Android

<p align="center">
  <img src="https://img.shields.io/badge/License-GPL--3.0--or--later-0284c7.svg" alt="License">
  <img src="https://img.shields.io/badge/Version-0.0.6-1d4ed8.svg" alt="Version">
  <img src="https://img.shields.io/badge/Maturity-functional-94a3b8.svg" alt="Maturity">
</p>

---

**Ponto da situação:** versão 0.0.6. Por agora, há umas primeiras peças que funcionam, experimentadas apenas com testes automáticos num PC; as restantes funções descritas abaixo estão previstas. Nada foi experimentado em hardware real.

## Resumo

O NEXUSWAVE é uma plataforma modular de nós, subsistemas e ferramentas para gerar, processar, distribuir, supervisionar e controlar a radiodifusão FM analógica. Trabalha com MPX em banda base; não gera nem amplifica RF.

A aplicação de telemóvel e tablet para supervisionar e operar o sistema através do servidor, sem funções críticas em tempo real. Hoje liga-se ao NEXUSWAVE-SERVER apenas por HTTPS, com o certificado próprio do servidor fixado pela sua impressão digital, e mostra o estado da ligação e dos nós; os dados antigos nunca são mostrados como o estado atual. Tem início de sessão com funções e segundo fator opcional (ou um token de leitura opcional), vários servidores guardados, atualizações e cópia cifrada conforme a função, páginas de ajuda e acerca de, e pode passar a sessão à aplicação do relógio após uma confirmação. Mostra os alarmes, o áudio e o RDS de cada nó e as cadeias principal e de reserva; os papéis autorizados confirmam alarmes, escolhem um caminho e enviam ordens aos nós, cada uma após uma confirmação. Arrancar um emissor liga a RF e exige ainda assinalar uma caixa. Experimentada apenas contra substitutos de teste, não contra um servidor instalado nem num dispositivo. O primeiro ecrã tem ainda um seletor de temas de cor, o mesmo catálogo do NEXUSWAVE-STUDIO, com o tema da marca em primeiro; a escolha é recordada no telemóvel. Não foi visto num dispositivo. Tem ainda um bloqueio opcional com o telemóvel, desligado de origem, medidores de nível de cada nó quando o servidor os dá, o histórico das leituras e o registo de emissão, só de leitura, com um interruptor para cada nova secção; os valores simulados são marcados. Não foi experimentado num dispositivo. O servidor também pode ser configurado lendo o QR de emparelhamento do Studio ou procurando na rede local, cada um com o seu interruptor, desligado de fábrica; nenhum inicia sessão. A página de emissão mostra os silêncios que os nós comunicam. Apenas testes unitários; não experimentado num telemóvel. Enquanto um aviso de emergência está ativo, todas as páginas mostram uma faixa com o botão para o terminar; um teste ou um alarme só se iniciam a partir da página RDS, com uma caixa assinalada e uma confirmação. A página RDS edita as definições de uma estação com as mesmas regras do NEXUSWAVE-STUDIO, com cinco perfis de vista, ficheiros e estações guardadas, textos em direto e o envio a um nó após confirmação. O RDS2 aparece desligado e simulado. A página de emissão tem o registo de avisos, e um administrador altera os interruptores do servidor de avisos e mensagens de trânsito (desligados de fábrica) e o do registo de silêncios. Não verificado com nenhum recetor; apenas testes unitários.

## Capturas de ecrã

<p align="center">
  <img src="docs/screenshots/android-app.png" alt="A página de estado da aplicação num emulador, com leituras inventadas; não é um telefone real nem um servidor." width="35%">
</p>

<p align="center"><em>A página de estado da aplicação num emulador, com leituras inventadas; não é um telefone real nem um servidor.</em></p>

## Estado do projeto

🟢 Feito e verificado · 🟡 Funciona, com limites conhecidos · 🟠 Feito em parte ou por verificar · 🔴 Por fazer

| Área | Estado | O que significa aqui |
|---|---|---|
| Software | 🟠 | Escrito em parte: existem as primeiras peças; as restantes funções previstas não estão escritas. |
| Testes | 🟠 | Testes automáticos num PC com dados inventados; sem equipamento real. |
| Hardware | 🔴 | Nada correu em hardware real. |
| Documentação | 🟠 | Oito README e primeiras notas; crescerá com o código. |

## Âmbito previsto

- Estado dos nós e alarmes
- Comandos confirmados através do servidor
- Oito idiomas

## Arquitetura

<p align="center">
  <img src="images/architecture.svg" alt="NEXUSWAVE-ANDROID - Arquitetura" width="100%">
</p>

Partes principais: Server address policy, Status screen.

## Estrutura do repositório

<p align="center">
  <img src="images/repository-structure.svg" alt="NEXUSWAVE-ANDROID - Estrutura do repositório" width="100%">
</p>

## Primeiros passos

Clone o repositório e execute a verificação e os testes (Python 3.11 ou superior; as restantes ferramentas dependem da linguagem do repositório):

```bash
git clone https://github.com/JuanenRac/NEXUSWAVE-ANDROID.git
cd NEXUSWAVE-ANDROID
python tools/nexuswave_ci_validate.py
python tools/nexuswave_project_tool.py build-test .
```

## Regras básicas

- Nada aqui está validado em hardware real; os resultados vêm de documentos, testes ou simuladores.
- As proteções críticas são físicas ou de um controlador independente; nenhuma função ou comando as anula e cada nó mantém autonomia local.
- Na bancada, use carga fictícia ou nenhum andar de RF e cumpra a lei do seu país.

## Repositórios relacionados

**NEXUSWAVE** é composto por repositórios independentes. Cada um tem a sua versão, os seus testes e o seu README; esta é a família completa:

* **[NEXUSWAVE-DOCS](https://github.com/JuanenRac/NEXUSWAVE-DOCS)** - Documentação, marca e gerador de README do NEXUSWAVE
* **[NEXUSWAVE-CORE](https://github.com/JuanenRac/NEXUSWAVE-CORE)** - Contratos, modelos e esquemas partilhados do NEXUSWAVE
* **[NEXUSWAVE-API](https://github.com/JuanenRac/NEXUSWAVE-API)** - Contrato HTTP, WebSocket e MQTT com versão do NEXUSWAVE
* **[NEXUSWAVE-SDK](https://github.com/JuanenRac/NEXUSWAVE-SDK)** - Bibliotecas cliente da API do NEXUSWAVE
* **[NEXUSWAVE-TEST](https://github.com/JuanenRac/NEXUSWAVE-TEST)** - Simuladores, vetores de conformidade e bancadas do NEXUSWAVE
* **[NEXUSWAVE-AUDIO-DSP](https://github.com/JuanenRac/NEXUSWAVE-AUDIO-DSP)** - Algoritmos DSP reutilizáveis e motores MPX e RDS
* **[NEXUSWAVE-FIRMWARE](https://github.com/JuanenRac/NEXUSWAVE-FIRMWARE)** - Software embebido comum dos nós NEXUSWAVE
* **[NEXUSWAVE-NODE-IP-MPX](https://github.com/JuanenRac/NEXUSWAVE-NODE-IP-MPX)** - Áudio IP para MPX estéreo e RDS
* **[NEXUSWAVE-NODE-RDS](https://github.com/JuanenRac/NEXUSWAVE-NODE-RDS)** - Nó de geração RDS
* **[NEXUSWAVE-NODE-AUDIO-PROCESSOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-AUDIO-PROCESSOR)** - Nó de processamento de áudio e redundância de fontes
* **[NEXUSWAVE-NODE-MONITOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-MONITOR)** - Monitor e analisador de áudio, MPX e RDS
* **[NEXUSWAVE-NODE-TRANSMITTER-CONTROL](https://github.com/JuanenRac/NEXUSWAVE-NODE-TRANSMITTER-CONTROL)** - Telemetria, alarmes e controlo autorizado de transmissores
* **[NEXUSWAVE-SERVER](https://github.com/JuanenRac/NEXUSWAVE-SERVER)** - Servidor de API do NEXUSWAVE
* **[NEXUSWAVE-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-NETWORK)** - Transporte, descoberta e comunicação segura
* **[NEXUSWAVE-MONITORING](https://github.com/JuanenRac/NEXUSWAVE-MONITORING)** - Serviço de telemetria e alarmes do servidor
* **[NEXUSWAVE-UI](https://github.com/JuanenRac/NEXUSWAVE-UI)** - Componentes web partilhados e regras de design
* **[NEXUSWAVE-STUDIO](https://github.com/JuanenRac/NEXUSWAVE-STUDIO)** - Consola web do NEXUSWAVE
* **[NEXUSWAVE-HMI-LOCAL](https://github.com/JuanenRac/NEXUSWAVE-HMI-LOCAL)** - Ecrã tátil local de operação
* **[NEXUSWAVE-HMI-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-HMI-NETWORK)** - Um painel autónomo para a bancada ou a parede: um ecrã tátil ESP32-P4 de 10,1 polegadas que funciona sozinho e chega ao servidor por Ethernet ou Wi-Fi
* **[NEXUSWAVE-HARDWARE](https://github.com/JuanenRac/NEXUSWAVE-HARDWARE)** - Eletrónica, mecânica e cadeia MPX analógica
* **[NEXUSWAVE-TOOLS](https://github.com/JuanenRac/NEXUSWAVE-TOOLS)** - Utilitários de teste, diagnóstico e manutenção
* **[NEXUSWAVE-UPDATER](https://github.com/JuanenRac/NEXUSWAVE-UPDATER)** - Instala e atualiza o NEXUSWAVE num computador
* **NEXUSWAVE-ANDROID** (este repositório) - Operação remota e supervisão em Android
* **[NEXUSWAVE-IOS](https://github.com/JuanenRac/NEXUSWAVE-IOS)** - Operação e supervisão remotas no iPhone
* **[NEXUSWAVE-WATCH-ANDROID](https://github.com/JuanenRac/NEXUSWAVE-WATCH-ANDROID)** - Estado e alarmes num relógio Wear OS

## 👤 Autor

**JuanenRac (Electro Hobby 3D)** · electrohobby3d@gmail.com

## Licença

GPL-3.0-or-later. Ver [LICENSE](LICENSE). Verifique as licenças do código de terceiros antes de o reutilizar.
