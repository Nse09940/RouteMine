# Экраны RouteMine

## Обновлённый интерфейс

Снимки сделаны с тестовыми данными на Android API 37 и в Compose Desktop.

| Сценарий | Android | Desktop |
| --- | --- | --- |
| Вход | [Android](android/blue-login.png) | [Desktop](desktop/blue-login.png) |
| Заказы | [Android](android/blue-orders.png) | [Desktop](desktop/blue-orders.png) |
| Карточка заказа и быстрый старт | [Android](android/blue-details.png) | [Desktop](desktop/blue-details.png) |
| Шаг 1. Курьер | [Android](android/blue-courier.png) | [Desktop](desktop/blue-courier.png) |
| Шаг 2. Заказы | [Android](android/blue-selection.png) | [Desktop](desktop/blue-selection.png) |
| Шаг 3. Старт | [Android](android/blue-start.png) | [Desktop](desktop/blue-start.png) |
| Шаг 4. Проверка маршрута | [Android](android/blue-review.png) | [Desktop](desktop/blue-review.png) |
| После назначения | [Android](android/blue-assigned.png) | [Desktop](desktop/blue-assigned.png) |
| Получение посылки | [Android](android/blue-pickup.png) | [Desktop](desktop/blue-pickup.png) |
| Профиль диспетчера | [Android](android/blue-dispatcher.png) | [Desktop](desktop/blue-dispatcher.png) |
| Профиль курьера | [Android](android/blue-courier-profile.png) | [Desktop](desktop/blue-courier-profile.png) |

В узком окне Desktop 480 × 600 показаны [поиск](desktop/blue-narrow-search.png) и [выбор точки старта](desktop/blue-narrow-start.png). На Android также показано [вручение посылки](android/blue-deliver.png).

## Дополнительные сценарии и архив предыдущей версии

Обе версии подключены к локальному Spring Boot с тестовыми данными. Для воспроизведения 401 и потери ответа использован локальный тестовый прокси. Снимки Android сделаны на эмуляторе API 37. [Окно приложения на macOS](desktop/00-mac.png) снято при запуске собранного RouteMine.app. Остальные снимки Desktop получены из интерфейса Compose во время проверки сценариев через Compose UI Test на JVM при размере 960 × 760.

| Сценарий | Android | Desktop |
| --- | --- | --- |
| Один заказ на двух устройствах | [Курьер получил маршрут](android/35-courier.png) | [Диспетчер назначил заказ](desktop/35-dispatcher.png) |
| Авторизация | [Вход](android/01-login.png) · [Сервер](android/02-server.png) | [Вход](desktop/01-login.png) · [Сервер](desktop/02-server.png) |
| Повторный вход после 401 | [Вход](android/36-expired.png) · [Восстановление формы курьера](android/37-restored.png) | [Вход](desktop/36-expired.png) · [Восстановление заказа](desktop/37-restored.png) |
| Курьеры | [Новая учётная запись](android/04-new-courier.png) · [Список](android/05-couriers.png) | [Новая учётная запись](desktop/04-new-courier.png) · [Список](desktop/05-couriers.png) |
| Заказы | [Пустой список](android/03-orders-empty.png) · [Список и фильтры](android/10-orders.png) · [Карточка](android/08-order.png) · [Подтверждение отмены](android/09-cancel.png) · [После отмены](android/34-cancelled.png) | [Пустой список](desktop/03-orders-empty.png) · [Список и фильтры](desktop/10-orders.png) · [Карточка](desktop/08-order.png) · [Подтверждение отмены](desktop/09-cancel.png) · [После отмены](desktop/34-cancelled.png) |
| Создание заказа | [Получатель](android/06-new-order.png) · [Точки](android/06-points.png) · [Проверка полей](android/07-validation.png) | [Получатель](desktop/06-new-order.png) · [Точки](desktop/06-points.png) · [Проверка полей](desktop/07-validation.png) |
| Потеря ответа при записи | [Предупреждение](android/29-unknown.png) · [Проверка результата](android/30-checked.png) | [Предупреждение](desktop/29-unknown.png) · [Проверка результата](desktop/30-checked.png) |
| Смена | [До открытия](android/11-shift-closed.png) · [Нет маршрута](android/12-shift-open.png) · [После закрытия](android/26-shift-close.png) | [До открытия](desktop/11-shift-closed.png) · [Нет маршрута](desktop/12-shift-open.png) · [После закрытия](desktop/26-shift-close.png) |
| Планирование | [Выбор курьера, заказов и старта](android/13-plan.png) · [Ожидание](android/14-wait.png) · [Ошибка и повтор](android/15-timeout.png) | [Выбор курьера, заказов и старта](desktop/13-plan.png) · [Ожидание](desktop/14-wait.png) · [Ошибка и повтор](desktop/15-timeout.png) |
| Назначение | [Черновик](android/16-preview.png) · [Подтверждение](android/17-route-confirm.png) · [Результат](android/18-assigned.png) | [Черновик](desktop/16-preview.png) · [Подтверждение](desktop/17-route-confirm.png) · [Результат](desktop/18-assigned.png) |
| Маршрут курьера | [Остановки](android/19-route.png) · [Забор](android/20-pickup.png) · [Выезд](android/21-picked.png) | [Остановки](desktop/19-route.png) · [Забор](desktop/20-pickup.png) · [Выезд](desktop/21-picked.png) |
| Подтверждения курьера | [Начало маршрута](android/19-start-confirm.png) · [Выезд](android/21-depart-confirm.png) | [Начало маршрута](desktop/19-start-confirm.png) · [Выезд](desktop/21-depart-confirm.png) |
| Вручение | [Ввод кода](android/22-deliver.png) · [Неверный код](android/23-bad-code.png) · [Успех](android/24-delivered.png) | [Ввод кода](desktop/22-deliver.png) · [Неверный код](desktop/23-bad-code.png) · [Успех](desktop/24-delivered.png) |
| Возврат | [Неудачное вручение](android/31-failure.png) · [Ожидается возврат](android/32-return.png) · [Подтверждённый возврат](android/33-returned.png) | [Неудачное вручение](desktop/31-failure.png) · [Ожидается возврат](desktop/32-return.png) · [Подтверждённый возврат](desktop/33-returned.png) |
| Завершение | [Маршрут завершён](android/25-complete.png) · [Заказ доставлен](android/27-result.png) · [История после повторного входа](android/28-history.png) | [Маршрут завершён](desktop/25-complete.png) · [Заказ доставлен](desktop/27-result.png) · [История после повторного входа](desktop/28-history.png) |

[Быстрый выбор мест на узком экране](desktop/40-places.png) (Compose Desktop, 360 × 396).

Дополнительные снимки Desktop при проверке Compose UI на JVM (780 × 600, учебные точки, реальные данные карты) — [выбор координат](desktop/38-point-map.png) и [пеший путь](desktop/39-walking.png). Данные [© OpenStreetMap contributors](https://www.openstreetmap.org/copyright), путь OSRM / FOSSGIS.

[Карта в «Моей смене»](desktop/41-courier-map.png) — Compose Desktop, 392 × 720, тестовое назначение и реальные данные OpenStreetMap и OSRM.

Текущий этап курьера на [Android](android/42-courier-leg.png) и [Desktop](desktop/42-courier-leg.png) — путь между первой и второй точками из десяти. На эмуляторе использован локальный сервер, на Desktop — тестовое назначение.
