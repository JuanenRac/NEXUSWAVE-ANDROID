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
  <b>Español</b> |
  <a href="README_deu.md">Deutsch</a> |
  <a href="README_fra.md">Français</a> |
  <a href="README_ita.md">Italiano</a> |
  <a href="README_jpn.md">日本語</a> |
  <a href="README_zho.md">简体中文</a> |
  <a href="README_por.md">Português</a>
</p>

### Operación remota y supervisión en Android

<p align="center">
  <img src="https://img.shields.io/badge/License-GPL--3.0--or--later-0284c7.svg" alt="License">
  <img src="https://img.shields.io/badge/Version-0.0.6-1d4ed8.svg" alt="Version">
  <img src="https://img.shields.io/badge/Maturity-functional-94a3b8.svg" alt="Maturity">
</p>

---

**Dónde está:** versión 0.0.6. Por ahora hay unas primeras piezas que funcionan, probadas solo con pruebas automáticas en un PC; el resto de las funciones de abajo están previstas. Nada se ha probado en hardware real.

## Resumen

NEXUSWAVE es una plataforma modular de nodos, subsistemas y herramientas para generar, procesar, distribuir, supervisar y controlar radiodifusión FM analógica. Trabaja con MPX en banda base; no genera ni amplifica RF.

La app de móvil y tableta para supervisar y operar el sistema a través del servidor, sin funciones críticas de tiempo real. Hoy se conecta a NEXUSWAVE-SERVER solo por HTTPS, con el certificado propio del servidor fijado por su huella, y muestra el estado del enlace y de los nodos; los datos antiguos nunca se muestran como el estado actual. Tiene inicio de sesión con roles y segundo factor opcional (o un token de lectura opcional), varios servidores guardados, actualizaciones y copia cifrada según el rol, páginas de ayuda y acerca de, y puede pasar la sesión a la app del reloj tras una confirmación. Muestra las alarmas, el audio y el RDS de cada nodo y las cadenas principal y de reserva; los roles autorizados reconocen alarmas, eligen un camino y envían órdenes a los nodos, cada una tras una confirmación. Arrancar un transmisor enciende la RF y exige marcar además una casilla. Probada solo contra dobles de prueba, no contra un servidor instalado ni en un aparato. La primera pantalla tiene además un selector de temas de color, el mismo catálogo que NEXUSWAVE-STUDIO, con el tema de la marca primero; la elección se recuerda en el móvil. No se ha visto en un dispositivo. Tiene además un bloqueo opcional con el móvil, apagado de fábrica, medidores de nivel de cada nodo cuando el servidor los da, el histórico de lecturas y el registro de emisión, solo para leer, con un interruptor por cada sección nueva; los valores simulados van marcados. No se ha probado en un dispositivo. El servidor también se puede configurar escaneando el QR de emparejado de Studio o buscando en la red local, cada cosa con su interruptor, apagado de fábrica; ninguna inicia sesión. La página de emisión muestra los silencios que informan los nodos. Solo pruebas unitarias; no probado en un teléfono. Mientras hay un aviso de emergencia activo, todas las páginas muestran una banda con el botón para terminarlo; una prueba o una alarma solo se inician desde la página RDS, con una casilla marcada y una confirmación. La página RDS edita los ajustes de una emisora con las mismas reglas que NEXUSWAVE-STUDIO, con cinco perfiles de vista, ficheros y emisoras guardadas, textos en vivo y el envío a un nodo tras una confirmación. RDS2 se muestra apagado y simulado. La página de emisión tiene el registro de avisos, y un administrador cambia los interruptores del servidor de avisos y mensajes de tráfico (apagados de fábrica) y el del registro de silencios. No comprobado con ningún receptor; solo pruebas unitarias.

## Capturas de pantalla

<p align="center">
  <img src="docs/screenshots/android-app.png" alt="La página de estado de la aplicación en un emulador, con lecturas inventadas; no es un teléfono real ni un servidor." width="35%">
</p>

<p align="center"><em>La página de estado de la aplicación en un emulador, con lecturas inventadas; no es un teléfono real ni un servidor.</em></p>

## Estado del proyecto

🟢 Hecho y verificado · 🟡 Funciona, con límites conocidos · 🟠 Hecho en parte o sin verificar · 🔴 Sin hacer

| Área | Estado | Qué significa aquí |
|---|---|---|
| Software | 🟠 | Escrito en parte: existen las primeras piezas; el resto de las funciones previstas no está escrito. |
| Pruebas | 🟠 | Pruebas automáticas en un PC con datos inventados; sin equipos reales. |
| Hardware | 🔴 | Nada ha funcionado en hardware real. |
| Documentación | 🟠 | Ocho README y primeras notas; crecerá con el código. |

## Alcance previsto

- Estado de nodos y alarmas
- Comandos confirmados a través del servidor
- Ocho idiomas

## Arquitectura

<p align="center">
  <img src="images/architecture.svg" alt="NEXUSWAVE-ANDROID - Arquitectura" width="100%">
</p>

Partes principales: Server address policy, Status screen.

## Estructura del repositorio

<p align="center">
  <img src="images/repository-structure.svg" alt="NEXUSWAVE-ANDROID - Estructura del repositorio" width="100%">
</p>

## Primeros pasos

Clona el repositorio y ejecuta la comprobación y las pruebas (Python 3.11 o superior; el resto de herramientas depende del lenguaje del repositorio):

```bash
git clone https://github.com/JuanenRac/NEXUSWAVE-ANDROID.git
cd NEXUSWAVE-ANDROID
python tools/nexuswave_ci_validate.py
python tools/nexuswave_project_tool.py build-test .
```

## Reglas básicas

- Nada de aquí está validado en hardware real; los resultados proceden de documentos, pruebas o simuladores.
- Las protecciones críticas son físicas o de un controlador independiente; ningún rol ni comando las anula y cada nodo conserva autonomía local.
- En el banco, usa carga ficticia o ninguna etapa de RF y cumple la ley de tu país.

## Repositorios relacionados

**NEXUSWAVE** está formado por repositorios independientes. Cada uno tiene su versión, sus pruebas y su README; esta es la familia completa:

* **[NEXUSWAVE-DOCS](https://github.com/JuanenRac/NEXUSWAVE-DOCS)** - Documentación, marca y generador de README de NEXUSWAVE
* **[NEXUSWAVE-CORE](https://github.com/JuanenRac/NEXUSWAVE-CORE)** - Contratos, modelos y esquemas compartidos de NEXUSWAVE
* **[NEXUSWAVE-API](https://github.com/JuanenRac/NEXUSWAVE-API)** - Contrato HTTP, WebSocket y MQTT versionado de NEXUSWAVE
* **[NEXUSWAVE-SDK](https://github.com/JuanenRac/NEXUSWAVE-SDK)** - Librerías cliente del API de NEXUSWAVE
* **[NEXUSWAVE-TEST](https://github.com/JuanenRac/NEXUSWAVE-TEST)** - Simuladores, vectores de conformidad y bancos de NEXUSWAVE
* **[NEXUSWAVE-AUDIO-DSP](https://github.com/JuanenRac/NEXUSWAVE-AUDIO-DSP)** - Algoritmos DSP reutilizables y motores MPX y RDS
* **[NEXUSWAVE-FIRMWARE](https://github.com/JuanenRac/NEXUSWAVE-FIRMWARE)** - Software embebido común de los nodos NEXUSWAVE
* **[NEXUSWAVE-NODE-IP-MPX](https://github.com/JuanenRac/NEXUSWAVE-NODE-IP-MPX)** - Audio IP a MPX estéreo y RDS
* **[NEXUSWAVE-NODE-RDS](https://github.com/JuanenRac/NEXUSWAVE-NODE-RDS)** - Nodo de generación RDS
* **[NEXUSWAVE-NODE-AUDIO-PROCESSOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-AUDIO-PROCESSOR)** - Nodo de procesado de audio y redundancia de fuentes
* **[NEXUSWAVE-NODE-MONITOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-MONITOR)** - Monitor y analizador de audio, MPX y RDS
* **[NEXUSWAVE-NODE-TRANSMITTER-CONTROL](https://github.com/JuanenRac/NEXUSWAVE-NODE-TRANSMITTER-CONTROL)** - Telemetría, alarmas y control autorizado de transmisores
* **[NEXUSWAVE-SERVER](https://github.com/JuanenRac/NEXUSWAVE-SERVER)** - Servidor del API de NEXUSWAVE
* **[NEXUSWAVE-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-NETWORK)** - Transporte, descubrimiento y comunicación segura
* **[NEXUSWAVE-MONITORING](https://github.com/JuanenRac/NEXUSWAVE-MONITORING)** - Servicio de telemetría y alarmas del servidor
* **[NEXUSWAVE-UI](https://github.com/JuanenRac/NEXUSWAVE-UI)** - Componentes web compartidos y reglas de diseño
* **[NEXUSWAVE-STUDIO](https://github.com/JuanenRac/NEXUSWAVE-STUDIO)** - Consola web de NEXUSWAVE
* **[NEXUSWAVE-HMI-LOCAL](https://github.com/JuanenRac/NEXUSWAVE-HMI-LOCAL)** - Pantalla táctil local de operación
* **[NEXUSWAVE-HMI-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-HMI-NETWORK)** - Un panel independiente para el banco o la pared: una pantalla táctil ESP32-P4 de 10,1 pulgadas que funciona sola y llega al servidor por Ethernet o Wi-Fi
* **[NEXUSWAVE-HARDWARE](https://github.com/JuanenRac/NEXUSWAVE-HARDWARE)** - Electrónica, mecánica y cadena MPX analógica
* **[NEXUSWAVE-TOOLS](https://github.com/JuanenRac/NEXUSWAVE-TOOLS)** - Utilidades de prueba, diagnóstico y mantenimiento
* **[NEXUSWAVE-UPDATER](https://github.com/JuanenRac/NEXUSWAVE-UPDATER)** - Instala y actualiza NEXUSWAVE en un ordenador
* **NEXUSWAVE-ANDROID** (este repositorio) - Operación remota y supervisión en Android
* **[NEXUSWAVE-IOS](https://github.com/JuanenRac/NEXUSWAVE-IOS)** - Operación remota y supervisión en iPhone
* **[NEXUSWAVE-WATCH-ANDROID](https://github.com/JuanenRac/NEXUSWAVE-WATCH-ANDROID)** - Estado y alarmas en un reloj Wear OS

## 👤 Autor

**JuanenRac (Electro Hobby 3D)** · electrohobby3d@gmail.com

## Licencia

GPL-3.0-or-later. Ver [LICENSE](LICENSE). Revisa las licencias del código de terceros antes de reutilizarlo.
