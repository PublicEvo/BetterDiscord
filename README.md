# BetterDiscord для Minecraft

![](promo.gif)

Мод показывает в чате Minecraft то, что пишут в Discord-канале сервера PublicEvo, так, как это выглядит в самом Discord. Без мода игрок видит `[Изображение]` или `[Стикер]`, с модом видит саму картинку.

- **Картинки, гифки, стикеры** прямо в чате. Нажатие открывает картинку на весь экран: колесо мыши приближает, зажатая кнопка двигает.
- **Видео**: кадр с кнопкой, само видео открывается в браузере.
- **Эмодзи** обычные и серверные, в том числе анимированные.
- **Ответы**: над сообщением видно, кому и на что отвечают.
- **Оформление Discord**: жирный, курсив, код, спойлеры (открываются нажатием), цветные роли, упоминания игроков и каналов, ссылки.

## Установка

| Minecraft | Загрузчик | Файл |
|---|---|---|
| 1.6.4 – 1.12.2 | Forge | `BetterDiscord-…-forge-1.6.4-1.12.2.jar` |
| 1.14.4 – 1.21.11 | Fabric Loader (Fabric API не нужен) | `BetterDiscord-…-fabric-1.14.4-1.21.11.jar` |
| 26.1 – 26.3 | Fabric Loader (Fabric API не нужен) | `BetterDiscord-…-fabric-26.1-26.3.jar` |

Скачай файл из [Releases](../../releases) и положи в папку `mods`. Настраивать ничего не нужно. На других серверах мод ничего не делает.

Серверная часть мода появится на PublicEvo в обновлении ядра 1.70.0. До него мод можно поставить, но чат выглядит как раньше.

Проверено в игре: 1.6.4, 1.7.10, 1.8.9, 1.12.2 на Forge и 1.14.4, 1.16.1, 1.18.2, 1.20.1, 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 на Fabric. Forge 1.13 и новее пока не поддерживается.

## Безопасность

Мод не подключается к Discord и не просит вход в аккаунт. Все картинки приходят от игрового сервера, твой IP-адрес Discord не видит. Ссылка открывается в браузере только после подтверждения.

## Сборка

Нужны JDK 21 и Python 3, для версии под 26.1 – 26.3 ещё JDK 25 или новее и клиент Minecraft 26.1. `build.py` описывает, какие библиотеки он ждёт.

---

**English.** Shows the Discord side of the PublicEvo server's chat inside Minecraft with its images, GIFs, stickers, emoji, replies and formatting. Pick the Forge jar for 1.6.4 – 1.12.2 or one of the Fabric jars for 1.14.4 – 1.21.11 and 26.1 – 26.3 (no Fabric API needed) and put it into `mods`. The mod never talks to Discord itself: everything comes through the game server.

Мод не связан с Discord Inc. и с одноимённым клиентским модом BetterDiscord. Not affiliated with Discord Inc. or with the BetterDiscord client mod.
