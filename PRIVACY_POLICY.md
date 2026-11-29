# Política de privacidad — AeroLaunch

*Última actualización: 29 de noviembre de 2026* · *Responsable: Maez · Contacto: maezno@gmail.com*

> Versión publicada: https://maezno.github.io/TvLauncher/privacy.html

## Resumen

AeroLaunch **no recopila, no transmite y no comparte ningún dato personal**. No incluye publicidad, analíticas, seguimiento ni cuentas. Usa Internet únicamente para las propinas opcionales, que procesa Google Play.

## Qué información procesa la app (siempre en tu dispositivo)

| Información | Para qué | Dónde se guarda |
|---|---|---|
| Lista de aplicaciones instaladas que se pueden abrir | Mostrarte la grilla de apps | Solo en memoria, se consulta al sistema en cada inicio; no se guarda ni se envía |
| Orden elegido, apps favoritas, apps ocultas y opciones de apariencia | Recordar tus preferencias | Almacenamiento privado de la app en el dispositivo |
| Contador de aperturas y fecha de última apertura de cada app (solo las abiertas desde este launcher) | Ordenar por "Más usadas" y mostrar primero la última app abierta | Almacenamiento privado de la app en el dispositivo |

Esta información **nunca sale del dispositivo**, no se incluye en copias de seguridad y se elimina al desinstalar la app. Podés borrar el historial de uso en cualquier momento desde *Ajustes → Borrar historial de uso*.

## Permisos y Accesibilidad (AccessibilityService API)

La app solo declara dos permisos normales, que Android concede sin preguntar: `ACCESS_NETWORK_STATE` y `ACCESS_WIFI_STATE`. Los usa únicamente para mostrar en la pantalla principal el ícono de red (tipo de conexión, intensidad de la señal y si hay internet). No lee el nombre de la red, no accede a la ubicación y no guarda ni envía esa información. No accede al almacenamiento, la ubicación, el micrófono ni la cámara.

Si el dispositivo tiene entradas de TV (HDMI), la app lee su lista del sistema solo para mostrarlas y abrirlas; no se guarda ni se envía.

### Uso del Servicio de Accesibilidad
Para habilitar la función de **"Mapeo de botones del control"** (que te permite asignar acciones como abrir apps o volver al inicio al presionar botones específicos del control remoto físico), AeroLaunch utiliza la **API de Servicio de Accesibilidad** (`AccessibilityService`).
*   **¿Para qué se usa?**: El servicio se usa exclusivamente para escuchar los eventos físicos del control remoto (las teclas presionadas) y ejecutar la acción de navegación que vos hayas configurado (abrir una app o volver al inicio).
*   **¿Qué datos recopila o comparte?**: El Servicio de Accesibilidad **no recopila, no almacena, no graba y no comparte** ninguna información personal, textos introducidos ni el contenido que aparece en tu pantalla. El servicio se limita a detectar pulsaciones de hardware de tu control remoto de forma completamente local y anónima.

## Propinas opcionales (Google Play Billing)

Podés dejar propinas opcionales que no desbloquean nada. Para eso la app usa la biblioteca oficial de Google Play Billing, que agrega los permisos INTERNET y com.android.vending.BILLING. El pago lo procesa íntegramente Google Play según su política de privacidad (https://policies.google.com/privacy): AeroLaunch no recibe ni guarda tus datos de pago ni ningún otro dato personal, y no hace ninguna otra conexión a Internet.

## Terceros

El único tercero es Google Play, solo si elegís dejar una propina. La app no se comunica con ningún otro servidor.

## Niños

La app no está dirigida a niños ni recopila información de nadie, incluidos menores.

## Cambios

Si esta política cambia, se publicará la nueva versión en esta misma dirección con la fecha de actualización.

## Contacto

maezno@gmail.com

---

# Privacy Policy — AeroLaunch (English summary)

AeroLaunch does **not collect, transmit or share any personal data**. It has no ads, analytics, tracking or accounts. You can leave optional tips that unlock nothing. For this the app uses the official Google Play Billing library, which adds the INTERNET and com.android.vending.BILLING permissions. Payments are processed entirely by Google Play under its privacy policy (https://policies.google.com/privacy): AeroLaunch never receives or stores your payment data or any other personal data, and makes no other Internet connection. The list of launchable apps is read from the system on-device only to display it; your sort choice, favorites, hidden apps, appearance options and local launch counters are stored in the app's private storage, excluded from backups, never leave the device, and are deleted on uninstall.

**Network permissions:** the app declares only `ACCESS_NETWORK_STATE` and `ACCESS_WIFI_STATE` (normal, install-time permissions) to show the network icon on the home screen: connection type, signal strength and whether there is internet. It does not read the network name or location, and this information is never stored or sent.

**AccessibilityService API usage:** The app optionally uses the AccessibilityService API strictly to enable the "Remote button mapping" feature. When enabled, this service only intercepts hardware remote control button presses to launch custom apps or go home as configured by you. It **does not collect, store or share** any personal data, typed text or screen content. The service operates 100% locally on the device.

Contact: maezno@gmail.com.
