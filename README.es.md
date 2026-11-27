<div align="center">

<img src="docs/logo.png" width="112" alt="Icono de Calculadora Científica">

# Calculadora Científica

**Una calculadora científica para Android sencilla, gratuita y privada.**<br>
Sin anuncios. Sin rastreo. Ni siquiera pide permiso de Internet.

[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](#requisitos)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](#tecnologías)
[![Sin permisos](https://img.shields.io/badge/permisos-ninguno-0F7B5F)](#privacidad)
[![Sin anuncios](https://img.shields.io/badge/anuncios-ninguno-0F7B5F)](#qué-no-hace)
[![Idiomas](https://img.shields.io/badge/idiomas-7-0F7B5F)](#idiomas)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-0F7B5F)](LICENSE)
[![100 % código escrito por IA](https://img.shields.io/badge/c%C3%B3digo-100%25%20escrito%20por%20IA-8A5CF6?logo=anthropic&logoColor=white)](#desarrollo)

[English](README.md) · **Español**

</div>

---

<table>
  <tr>
    <td align="center"><img src="docs/screenshot-basic.png" width="200" alt="Formato básico con un cálculo y su resultado"><br><sub><b>Básica</b></sub></td>
    <td align="center"><img src="docs/screenshot-scientific.png" width="200" alt="Formato científico con el panel de funciones"><br><sub><b>Científica</b></sub></td>
    <td align="center"><img src="docs/screenshot-history.png" width="200" alt="Historial agrupado por día"><br><sub><b>Historial</b></sub></td>
    <td align="center"><img src="docs/screenshot-settings.png" width="200" alt="Pantalla de ajustes"><br><sub><b>Ajustes</b></sub></td>
  </tr>
</table>

## Por qué Calculadora Científica

Una calculadora debería calcular. Muchas apps muestran anuncios, piden acceso a
la red o recogen datos de uso. Esta hace las cuentas y nada más:

- 🔒 **Privada de serie**: la app **no pide ningún permiso**, así que nada puede salir del móvil.
- 🪶 **Ligera**: sin librerías para las matemáticas, el motor de cálculo está escrito desde cero. Funciona desde Android 7.0 (2016) en móviles modestos o antiguos.
- 🎓 **Pensada para estudiantes**: de primaria a la universidad, con formato básico y científico.
- 🌍 **Código abierto**: licencia MIT, todo el código está aquí.

## Qué hace

- **Dos formatos**, que se eligen arriba de la pantalla y se recuerdan entre sesiones:
  - **Básica**: números, + − × ÷, %, paréntesis, borrar e igual.
  - **Científica**: el teclado básico más un panel de 5×5 con trigonometría, logaritmos, potencias y raíces, factorial, combinaciones y permutaciones, constantes, memoria y fracciones.
- **Resultado en vivo** mientras escribes y expresión editable: toca donde quieras para mover el cursor y corregir un error.
- Teclas **2nd** e **hyp** para las funciones inversas e hiperbólicas, y unidades de ángulo **DEG/RAD**.
- **Memoria** (MC, MR, M+, M−), **Ans** (respuesta anterior) y **S⇔D** para pasar un resultado de decimal a fracción.
- **Historial** de los últimos 100 cálculos, agrupados por día: toca uno para reutilizarlo, pulsación larga para copiarlo.
- **Ajustes**: formato del resultado (automático, 2, 4 o 6 decimales, notación científica), separador decimal, separador de miles, vibración de las teclas y opciones del historial.
- Porcentajes como en el móvil (`200 + 10%` = 220), multiplicación implícita (`2π`, `3(4+1)`) y errores claros (sintaxis, matemático, desbordamiento).
- Tema claro y oscuro según tu móvil, solo en vertical.

## Qué NO hace

- ❌ Sin anuncios, compras ni avisos de "valora esta app"
- ❌ Sin permisos (ni Internet ni vibración)
- ❌ Sin recogida de datos, analíticas ni telemetría
- ❌ Sin copia de seguridad en la nube de tu historial (puede contener cálculos personales)

## Privacidad

Sin permisos y sin recogida de datos, todo ocurre en tu móvil. El historial, la
memoria y tus ajustes se quedan en el almacenamiento local de la app.

Lee la [política de privacidad](https://ziracode.github.io/calculator/privacidad.html) completa.

## Requisitos

Android **7.0 (API 24)** o posterior.

## Idiomas

La app sigue automáticamente el idioma de tu móvil:

**English** (por defecto) · **Español** · **Deutsch** · **Français** · **Italiano** · **日本語** · **中文**

En Android 13 o posterior puedes elegir otro idioma solo para esta app en los
ajustes del sistema.

## Descarga

Próximamente en Google Play. Mientras tanto puedes compilarla desde el código.

## Compilar

Necesitas **JDK 17** y el **SDK de Android (plataforma 36)**; Android Studio
incluye ambos.

```bash
git clone https://github.com/ziracode/calculator.git
cd calculator

./gradlew assembleDebug        # macOS / Linux
gradlew.bat assembleDebug      # Windows
```

El APK de depuración queda en `app/build/outputs/apk/debug/app-debug.apk`.
Instálalo en un móvil conectado con:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Ejecuta los tests unitarios (el motor de cálculo) con `./gradlew test`.

<details>
<summary>Compilación firmada para publicar</summary>

`./gradlew bundleRelease` genera el paquete de Play con R8 y reducción de
recursos. Los datos de firma se leen de variables de entorno
(`CALCULADORA_STORE_FILE`, `CALCULADORA_STORE_PASSWORD`, `CALCULADORA_KEY_ALIAS`,
`CALCULADORA_KEY_PASSWORD`) o, si faltan, de un fichero `keystore.properties` en
la raíz del proyecto (ignorado por git). Sin ellos, el release se compila sin firmar.

</details>

## Tecnologías

| | |
|---|---|
| Lenguaje | Kotlin 2.2 |
| Interfaz | Views de Android + ViewBinding, Material 3 (DayNight) |
| Matemáticas | Motor propio en Kotlin puro (tokenizador, parser, evaluador, formateador), con tests en la JVM |
| Destino | minSdk 24 · targetSdk 36 · Java 17 |

Sin Jetpack Compose, sin librerías de expresiones y sin dependencias extra: el
sistema clásico de Views mantiene la app pequeña y rápida en móviles antiguos.

## Desarrollo

Calculadora Científica la ha construido un pequeño equipo de humano e IA:

| Rol | Quién |
|---|---|
| Líder de proyecto | [Ziracode](https://ziracode.github.io) |
| Programador senior | **Claude Sonnet 5.5** (Anthropic) |

Ziracode y Claude Sonnet 5.5 planificaron el proyecto juntos, y el **100 % del
código lo escribió Claude Sonnet 5.5**.

## Licencia

Publicada bajo la [licencia MIT](LICENSE).

---

<div align="center">
<sub>Hecha por <a href="https://ziracode.github.io">Ziracode</a></sub>
</div>
