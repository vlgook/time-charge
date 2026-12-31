# Час і заряд / Time & Charge

Один віджет Android на ширину екрана: поточний час, заряд телефона, заряд годинника з Wear OS.

- Час іде сам. Дотик до нього відкриває застосунок «Годинник», до кільця телефона – налаштування батареї, до кільця годинника оновлює заряд.
- Заряд оновлюється приблизно раз на 5 хвилин, поки телефон не спить, і одразу після пробудження. Сплячий телефон віджет не будить.
- На Xiaomi (HyperOS, MIUI) дозвольте автозапуск і зніміть обмеження батареї: обидві кнопки є в застосунку. Без цього прошивка зупиняє оновлення.
- Застосунок і плитка на годиннику показують обидва заряди. Дотик до кільця телефона оновлює заряд, до кільця годинника відкриває системний екран батареї.
- Телефон питає, годинник відповідає. Власних фонових завдань на годиннику немає.
- Кольори Material You: палітра зі шпалер на Android 12+. Від 30% і нижче кільце бурштинове, від 15% червоне. Під час заряджання колір звичайний.
- Фон віджета можна зробити прозорим: перемикач «Прозорий фон» у застосунку.
- Порожнє кільце: годинник не відповідав понад 20 хвилин.
- Інтернет не потрібен, дозволу на нього застосунок не має.

**Встановлення:** обидва APK у [Releases](https://github.com/vlgook/time-charge/releases/latest): `Time-Charge-Phone.apk` для телефона (Android 10+) і `Time-Charge-Watch.apk` для годинника (Wear OS 3+). Потім один раз відкрити застосунок на годиннику.

На годинник APK можна поставити двома способами:

- [WearLoad](https://wearload.github.io/): режим Classic передає файл через Bluetooth, без Wi-Fi. Перевірено на OnePlus Watch 4.
- Wear Installer 2: через ADB по Wi-Fi.

Це сторонні застосунки. Після встановлення вимкніть на годиннику налагодження і дозвіл на невідомі застосунки.

One full-width Android widget: time, phone battery, Wear OS watch battery. Both APKs are in [Releases](https://github.com/vlgook/time-charge/releases/latest) (Android 10+, Wear OS 3+); open the watch app once after installing. The watch app and tile show both charges: tap the phone ring to refresh, the watch ring for battery settings. To put the APK on the watch, use [WearLoad](https://wearload.github.io/) (Classic mode, Bluetooth, no Wi-Fi) or Wear Installer 2 (ADB over Wi-Fi). Both are third-party apps.

Автор / Author: [Володимир Гук](https://www.linkedin.com/in/vladimirguk/)  
Ліцензія / License: [MIT](LICENSE)
