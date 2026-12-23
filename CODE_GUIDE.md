# Как читать код «Спорт рядом»

Путеводитель по проекту SportNearby. Для первого знакомства достаточно разделов 1 и 2. Дальше можно искать нужную функцию или имя файла через **⌘F**.

## 1. Как связаны XML и Java

В Android Studio выбери вид **Project** и раскрой [app/src/main](app/src/main). Здесь рядом лежат три разные части приложения.

| Куда смотреть | Зачем |
| --- | --- |
| [AndroidManifest.xml](app/src/main/AndroidManifest.xml) | Сообщает системе, какие компоненты есть у приложения, как его запустить и какие разрешения оно запрашивает. |
| [res/layout](app/src/main/res/layout) | XML-макеты. В них можно задать элементы, размеры и расположение. Их можно открыть в режиме Design. |
| [java/com/example/sportnearby](app/src/main/java/com/example/sportnearby) | Java-классы. Здесь обрабатываются нажатия, читаются данные и создаётся большая часть интерфейса. |

**Activity** — отдельное окно приложения, которым управляет Android. Внутри одной Activity можно сменить много страниц. **View** — один элемент, например надпись или кнопка. **Метод** — именованный участок кода, например `draw()`. Скобки означают вызов, когда метод используют в другой части программы.

### Кнопка «Начать» из XML

Открой [activity_main.xml](app/src/main/res/layout/activity_main.xml) и найди `btnRegister`. В XML кнопке даны идентификатор `@+id/btnRegister`, высота `52dp` и ссылка на надпись `@string/get_started`. Сам текст «Начать» находится в [strings.xml](app/src/main/res/values/strings.xml). Открой [MainActivity.java](app/src/main/java/com/example/sportnearby/MainActivity.java) и найди тот же `btnRegister`. Основные строки из `onCreate()` приведены ниже.

```java
setContentView(R.layout.activity_main);
Button btnRegister = findViewById(R.id.btnRegister);

btnRegister.setOnClickListener(v -> {
    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
    intent.putExtra("openRegistration", true);
    startActivity(intent);
});
```

1. `setContentView` загружает макет. Android создаёт из XML настоящие элементы интерфейса.
2. `R` — автоматически созданный каталог идентификаторов ресурсов. Через `R.id.btnRegister` Java находит именно ту кнопку, которая описана в XML.
3. `setOnClickListener` задаёт действие на будущее. Код после стрелки выполнится при нажатии. `v` обозначает нажатый элемент.
4. `Intent` указывает, какую Activity открыть. `putExtra` передаёт ей параметр. Значение `true` включает регистрацию, `false` у второй кнопки открывает вход. Переход запускает `startActivity`.

У двух режимов один [activity_login.xml](app/src/main/res/layout/activity_login.xml). В [LoginActivity.java](app/src/main/java/com/example/sportnearby/LoginActivity.java) метод `render()` меняет видимые поля. Ещё два макета — [activity_role.xml](app/src/main/res/layout/activity_role.xml) для выбора роли и [dialog_review.xml](app/src/main/res/layout/dialog_review.xml) для окна отзыва.

### Кнопка «Открыть поиск» из Java

В [CatalogPage.java](app/src/main/java/com/example/sportnearby/CatalogPage.java) найди метод `savedPage()`. Если избранное пустое, он показывает кнопку.

```java
a.ui.action("Открыть поиск", () -> a.show(Screen.SEARCH));
```

- `a` — текущее окно [AthleteHomeActivity.java](app/src/main/java/com/example/sportnearby/AthleteHomeActivity.java). `ui` — объект [PageViews.java](app/src/main/java/com/example/sportnearby/PageViews.java), который добавляет элементы в нужную часть страницы.
- `action()` создаёт кликабельную надпись с фоном и передаёт ей обработчик.
- `() -> a.show(Screen.SEARCH)` выполнится при нажатии. Окно откроет страницу поиска. В `drawPage()` строка `case SEARCH` направит управление в `CatalogPage.search()`.
- `search()` загрузит [page_search.xml](app/src/main/res/layout/page_search.xml) через `a.ui.addLayout()`, найдёт поле `query` и добавит в `results` карточки подходящих тренеров.

Так в одной вкладке сочетаются XML и Java. В режиме Design можно увидеть постоянные элементы страницы. Результаты поиска зависят от введённого текста и появляются во время работы приложения.

### Зачем нужен манифест

В [AndroidManifest.xml](app/src/main/AndroidManifest.xml) найди `MAIN` и `LAUNCHER`. Они находятся внутри объявления `MainActivity`. Поэтому Android знает, какую Activity открыть по нажатию на иконку.

- В `<application>` заданы `SportNearbyApp`, название, иконка и тема. При старте процесса `SportNearbyApp.onCreate()` подготавливает доступ к аккаунту и применяет тему.
- В `<activity>` перечислены пять окон — `MainActivity`, `LoginActivity`, `RoleActivity`, `AthleteHomeActivity` и `VenueMapActivity`. Расписание и профиль — внутренние страницы, отдельных объявлений для них не требуется.
- `<service>` объявляет службу шагомера `StepService`. `<receiver>` объявляет `BookingAlerts` для обработки событий, в том числе перезагрузки устройства.
- `<uses-permission>` перечисляет запрашиваемые разрешения. Среди них доступ к интернету для карты, уведомления и распознавание активности. Там, где требуется согласие пользователя, приложение отдельно показывает системный запрос.

**Проверка понимания.** Чтобы поменять надпись «Начать», открой `res/values/strings.xml`. Чтобы изменить высоту кнопки, открой `activity_main.xml`. Переход после нажатия описан в `MainActivity.java`. Стартовое окно выбирает Android по `AndroidManifest.xml`.

## 2. Как пройти по коду от экрана до базы

### Где искать страницу

В [Screen.java](app/src/main/java/com/example/sportnearby/Screen.java) собраны названия страниц, правила перехода назад и привязка к вкладкам. В [AthleteHomeActivity.java](app/src/main/java/com/example/sportnearby/AthleteHomeActivity.java) открой `drawPage(Screen page)`, найди нужный `case` и щёлкни по вызываемому методу с зажатой клавишей ⌘. В Android Studio на Mac файл также можно открыть двойным нажатием Shift и вводом названия.

| Что видит пользователь | XML в `res/layout` | Где находится логика |
| --- | --- | --- |
| Основное окно и нижняя панель | [activity_athlete_home.xml](app/src/main/res/layout/activity_athlete_home.xml) | [AthleteHomeActivity.java](app/src/main/java/com/example/sportnearby/AthleteHomeActivity.java) и [PageHost.java](app/src/main/java/com/example/sportnearby/PageHost.java) |
| Главная спортсмена | [page_home.xml](app/src/main/res/layout/page_home.xml) | [HomePage.java](app/src/main/java/com/example/sportnearby/HomePage.java) |
| Поиск тренеров и площадок | [page_search.xml](app/src/main/res/layout/page_search.xml), [field_venue_search.xml](app/src/main/res/layout/field_venue_search.xml) | [CatalogPage.java](app/src/main/java/com/example/sportnearby/CatalogPage.java) и [SessionSelection.java](app/src/main/java/com/example/sportnearby/SessionSelection.java) |
| Карта района | [page_map.xml](app/src/main/res/layout/page_map.xml) | [MapPage.java](app/src/main/java/com/example/sportnearby/MapPage.java), [DistrictMap.java](app/src/main/java/com/example/sportnearby/DistrictMap.java) |
| Выбор и перенос тренировки | [page_booking.xml](app/src/main/res/layout/page_booking.xml) | [BookingPage.java](app/src/main/java/com/example/sportnearby/BookingPage.java), [Agenda.java](app/src/main/java/com/example/sportnearby/Agenda.java) |
| Статус и действия по заявке | [page_status.xml](app/src/main/res/layout/page_status.xml) и [sheet_booking_actions.xml](app/src/main/res/layout/sheet_booking_actions.xml) | [BookingDetails.java](app/src/main/java/com/example/sportnearby/BookingDetails.java) и [BookingStatus.java](app/src/main/java/com/example/sportnearby/BookingStatus.java) |
| Календарь, предстоящие занятия и история | [page_schedule.xml](app/src/main/res/layout/page_schedule.xml) | [SchedulePage.java](app/src/main/java/com/example/sportnearby/SchedulePage.java), [Agenda.java](app/src/main/java/com/example/sportnearby/Agenda.java) |
| Кабинет тренера или площадки и фильтры заявок | [page_requests.xml](app/src/main/res/layout/page_requests.xml) для фильтров | [ProviderDashboard.java](app/src/main/java/com/example/sportnearby/ProviderDashboard.java) |
| Профиль | [page_profile.xml](app/src/main/res/layout/page_profile.xml) | [SettingsPage.java](app/src/main/java/com/example/sportnearby/SettingsPage.java) вызывает [AthleteProfile.java](app/src/main/java/com/example/sportnearby/AthleteProfile.java) или [ProviderProfile.java](app/src/main/java/com/example/sportnearby/ProviderProfile.java) |
| Настройки и пункты меню | [page_settings.xml](app/src/main/res/layout/page_settings.xml), [item_menu.xml](app/src/main/res/layout/item_menu.xml) | [SettingsPage.java](app/src/main/java/com/example/sportnearby/SettingsPage.java), [NotificationSettings.java](app/src/main/java/com/example/sportnearby/NotificationSettings.java) |

В некоторых макетах есть только шапка страницы. Список тренировок, карты, календарь и содержимое профилей формируются в Java. [PageViews.java](app/src/main/java/com/example/sportnearby/PageViews.java) добавляет повторно используемые элементы. Общий стиль подписей, заголовков и полей лежит в [page_styles.xml](app/src/main/res/values/page_styles.xml), тексты — в [page_strings.xml](app/src/main/res/values/page_strings.xml). Окна входа, приветствия и выбора роли описаны в первом разделе.

### Пример с одной тренировкой

Представь, что спортсмен выбирает Марию Соколову и студию «Пульс».

1. [VenueCatalog.java](app/src/main/java/com/example/sportnearby/VenueCatalog.java) содержит исходные цены. `cost()` складывает 1 500 ₽ за занятие и 800 ₽ за зал. Итог 2 300 ₽. Деньги приложение не списывает.
2. [BookingPage.java](app/src/main/java/com/example/sportnearby/BookingPage.java) в `startPair()` проверяет, доступно ли сочетание тренера и площадки. Выбор сохраняется в [SessionSelection.java](app/src/main/java/com/example/sportnearby/SessionSelection.java). Окно получает команду `show(Screen.BOOKING)`.
3. Метод `BookingPage.draw()` показывает участников и через `Agenda.choose()` предлагает время. Нажатие «Отправить заявку» вызывает `submit()`.
4. `submit()` обращается к `a.bookings.reserve(...)`. В [LocalDb.java](app/src/main/java/com/example/sportnearby/LocalDb.java) найди вложенный класс `Bookings` и его метод `reserve()`. В одной транзакции проверяется график, время начала и отсутствие пересечений с активными записями. При неудаче форма предлагает выбрать другое время.
5. Если всё получилось, в таблице `bookings` появляется строка, вызывается `BookingAlerts.changed()` и открывается `Screen.STATUS`. [BookingDetails.java](app/src/main/java/com/example/sportnearby/BookingDetails.java) отвечает за карточку и кнопки. Метод `decide()` сохраняет решение каждой роли, а [BookingStatus.java](app/src/main/java/com/example/sportnearby/BookingStatus.java) вычисляет итог по этим решениям и времени.
6. Нажатие на вкладку «Расписание» в [PageHost.java](app/src/main/java/com/example/sportnearby/PageHost.java) вызывает `a.show(Screen.SCHEDULE)`. В [SchedulePage.java](app/src/main/java/com/example/sportnearby/SchedulePage.java) найди метод `draw()`.

```java
List<LocalDb.Bookings> entries = a.bookings.all(a.role);
a.agenda.calendar(new PageViews(a, page.findViewById(R.id.calendar)), entries);
```

Первая строка читает видимые текущей роли записи аккаунта в список `entries`. Вторая находит в XML область `calendar` и передаёт её календарю вместе с записями. Дальше цикл `for` учитывает вкладку и дату. Каждая карточка получает свою запись через `new BookingDetails(a, item).summary()`. Нажатие на неё вызывает `openBooking()`, который запоминает, куда вернуться по кнопке «Назад».

В `BookingDetails.draw()` спортсмен видит кнопку «Управлять записью». Метод `manage()` открывает нижнюю панель с действиями. В `BookingPage.repeat(true)` запоминается идентификатор переносимой записи, а `repeat(false)` запускает новую запись. В истории повтор доступен сразу. Тренеру и площадке метод `decisions()` показывает кнопки ответа, пока роль ещё не приняла решение.

**Занятия на улице.** Для открытой площадки нужен ответ только тренера. Самостоятельная тренировка сразу попадает в расписание. Перенос меняет время существующей записи, сохраняет цену и сбрасывает подтверждения. Повтор создаёт отдельную запись.

### Что и где сохраняется

| Хранилище | Данные |
| --- | --- |
| SQLite, файл `sportnearby.db`, таблица `users` | Идентификатор `uid`, логин в поле `email` (может быть и телефоном), соль, алгоритм и хеш пароля. |
| SQLite, `bookings` | Номер записи, `uid` владельца, тренер, площадка, дата, время начала, цена, признаки подтверждения, отказа, отмены. |
| SQLite, `work_week` | Доступные часы для конкретного аккаунта, тренера и площадки. Без сохранённого графика используются исходные настройки каталога. |
| `SharedPreferences` | Небольшие значения по ключам. В `offline_session` лежит текущий `uid`. В `local_` с добавленным `uid` — выбранная роль, профиль, избранное, шаги и другие параметры аккаунта. |
| Файлы приложения | Копии аватарок и прикреплённых документов. Сведения о документах хранятся отдельно в настройках аккаунта. |
| [VenueCatalog.java](app/src/main/java/com/example/sportnearby/VenueCatalog.java) | Встроенные тренеры и площадки. Само создание аккаунта не добавляет нового человека в каталог. |

**Роль и аккаунт — разные вещи.** Когда меняешь роль внутри аккаунта, `uid` остаётся прежним. Поэтому можешь создать заявку как спортсмен и ответить на неё как тренер или площадка. У другого аккаунта другой `uid`. Записи между телефонами не синхронизируются. Чтобы увидеть это в коде, найди `WHERE uid=?` внутри `LocalDb.Bookings.all()`.

## 3. Справочник по всем 56 Java-файлам

### Запуск, вход и защита

| Файл | За что отвечает |
| --- | --- |
| [SportNearbyApp.java](app/src/main/java/com/example/sportnearby/SportNearbyApp.java) | Подготавливает доступ к аккаунту и тему при старте процесса. |
| [MainActivity.java](app/src/main/java/com/example/sportnearby/MainActivity.java) | Первое окно. Показывает приветствие или сразу продолжает сохранённый сеанс. |
| [LoginActivity.java](app/src/main/java/com/example/sportnearby/LoginActivity.java) | Управляет общей формой входа и регистрации, проверяет ввод и передаёт данные в `Account.db.authenticate()` в фоновом потоке. |
| [Account.java](app/src/main/java/com/example/sportnearby/Account.java) | Хранит доступ к базе, узнаёт текущий `uid`, открывает настройки аккаунта. `enter()` выбирает между выбором роли и основным окном. `logout()` завершает сеанс. |
| [Identity.java](app/src/main/java/com/example/sportnearby/Identity.java) | Приводит почту и телефон к единому формату для сравнения, проверяет логин. |
| [Password.java](app/src/main/java/com/example/sportnearby/Password.java) | Готовит случайную соль и вычисляет хеш пароля для регистрации и проверки входа. |
| [RoleActivity.java](app/src/main/java/com/example/sportnearby/RoleActivity.java) | Записывает роль в `user_role` и открывает основное окно. Возможные значения — `athlete`, `trainer` и `venue`. |
| [ProtectedActivity.java](app/src/main/java/com/example/sportnearby/ProtectedActivity.java) | Общая основа окон, в которых может потребоваться PIN при возвращении в приложение. |
| [PinDialog.java](app/src/main/java/com/example/sportnearby/PinDialog.java) | Показывает цифровую клавиатуру для установки и проверки четырёхзначного PIN. PIN действует отдельно от пароля аккаунта. |
| [CredentialEditor.java](app/src/main/java/com/example/sportnearby/CredentialEditor.java) | Показывает формы смены логина и пароля аккаунта с проверкой текущего пароля. |

### Интерфейс и оформление

| Файл | За что отвечает |
| --- | --- |
| [AthleteHomeActivity.java](app/src/main/java/com/example/sportnearby/AthleteHomeActivity.java) | Основное окно для всех ролей. Восстанавливает состояние, обрабатывает переходы и выбирает страницу через `drawPage()`. |
| [Screen.java](app/src/main/java/com/example/sportnearby/Screen.java) | Список всех страниц, ключи для сохранения состояния, правила возврата и вкладок. |
| [PageViews.java](app/src/main/java/com/example/sportnearby/PageViews.java) | Загрузка макета в заданный контейнер. Общие кнопки, списки, карточки и пункты меню. |
| [HomePage.java](app/src/main/java/com/example/sportnearby/HomePage.java) | Главная спортсмена, поиск, ближайшее занятие и рекомендации. |
| [SettingsPage.java](app/src/main/java/com/example/sportnearby/SettingsPage.java) | Вход в профиль, редактирование, настройки, смена рабочего профиля и безопасность. |
| [NotificationSettings.java](app/src/main/java/com/example/sportnearby/NotificationSettings.java) | Переключатель уведомлений, запрос разрешения и переход к системным настройкам. |
| [PageHost.java](app/src/main/java/com/example/sportnearby/PageHost.java) | Создаёт нижнюю панель с учётом роли. `item()` задаёт нажатия, `display()` меняет страницу и запускает анимацию. |
| [ThemedActivity.java](app/src/main/java/com/example/sportnearby/ThemedActivity.java) | Общая основа окон с темой. `sportColor()` находит цвет по атрибуту темы. |
| [Appearance.java](app/src/main/java/com/example/sportnearby/Appearance.java) | Определяет выбранную тему — светлую, тёмную или оранжево-белую. |
| [DesignPage.java](app/src/main/java/com/example/sportnearby/DesignPage.java) | Создаёт страницу оформления, переключатели и выбор темы. |
| [Winter.java](app/src/main/java/com/example/sportnearby/Winter.java) | Рисует сезонные элементы — снег, фон и шапку у аватара. |

### Профиль, отзывы и документы

| Файл | За что отвечает |
| --- | --- |
| [AthleteProfile.java](app/src/main/java/com/example/sportnearby/AthleteProfile.java) | Отображает описание спортсмена, цели, спорт и удобное время. Параметр `owner` определяет, доступны ли поля для редактирования. |
| [PrivateProfile.java](app/src/main/java/com/example/sportnearby/PrivateProfile.java) | Первичное заполнение профиля, контактные данные, возраст и поля роста и веса спортсмена. |
| [BodyIndex.java](app/src/main/java/com/example/sportnearby/BodyIndex.java) | Вычисляет и форматирует числовой показатель по заполненным полям роста и веса. |
| [ProviderProfile.java](app/src/main/java/com/example/sportnearby/ProviderProfile.java) | Собирает карточку тренера или площадки, включая связи между ними, документы и отзывы. |
| [ProfilePhoto.java](app/src/main/java/com/example/sportnearby/ProfilePhoto.java) | Загружает и уменьшает фото, сохраняет его, собирает шапку профиля с аватаром. |
| [ProfileFields.java](app/src/main/java/com/example/sportnearby/ProfileFields.java) | Открывает редактор имени или описания и сохраняет изменения. |
| [ProfileChoices.java](app/src/main/java/com/example/sportnearby/ProfileChoices.java) | Показывает списки целей и любимых видов спорта. Ключи хранения — `goals` и `favorites`. |
| [SavedProviders.java](app/src/main/java/com/example/sportnearby/SavedProviders.java) | Управляет сердечками у тренеров и площадок. Сохраняет набор их идентификаторов в `savedProviders`. |
| [Reviews.java](app/src/main/java/com/example/sportnearby/Reviews.java) | Выводит отзывы, открывает редактор и рассчитывает рейтинг с учётом встроенных оценок и своей оценки пользователя. |
| [CredentialFiles.java](app/src/main/java/com/example/sportnearby/CredentialFiles.java) | Импортирует изображение или PDF, сохраняет сведения о документе, показывает его и позволяет удалить копию. Подлинность документа приложение не устанавливает. |

### Поиск и карта

| Файл | За что отвечает |
| --- | --- |
| [VenueCatalog.java](app/src/main/java/com/example/sportnearby/VenueCatalog.java) | Встроенные тренеры, площадки, виды спорта, цены, исходные координаты и связи. |
| [CatalogPage.java](app/src/main/java/com/example/sportnearby/CatalogPage.java) | Поиск тренеров и площадок, карточки результатов, избранное. |
| [SessionSelection.java](app/src/main/java/com/example/sportnearby/SessionSelection.java) | Выбранная площадка и тренер, фильтры по району и типу, строка поиска площадки. |
| [MapPage.java](app/src/main/java/com/example/sportnearby/MapPage.java) | Фильтры и карта района, выбор метки и сведения о площадке. |
| [SessionPicker.java](app/src/main/java/com/example/sportnearby/SessionPicker.java) | Выводит списки для выбора площадки и тренера в нижней части экрана. Передаёт выбранный вариант обратно вызывающему коду. |
| [DistrictMap.java](app/src/main/java/com/example/sportnearby/DistrictMap.java) | Показывает карту района через osmdroid и OpenStreetMap, управляет масштабом и группировкой близких меток. |
| [VenueMapActivity.java](app/src/main/java/com/example/sportnearby/VenueMapActivity.java) | Отдельное окно карты для выбора и сохранения точки. Поддерживает Google Maps при наличии ключа, без него доступен вариант с OpenStreetMap. |
| [MapPoint.java](app/src/main/java/com/example/sportnearby/MapPoint.java) | Хранит координаты. `encode()` превращает их в строку для сохранения, `parse()` читает строку обратно. |
| [MapSearch.java](app/src/main/java/com/example/sportnearby/MapSearch.java) | Составляет ссылку для открытия места во внешних Google Картах. |

### Тренировки, календарь и уведомления

| Файл | За что отвечает |
| --- | --- |
| [BookingPage.java](app/src/main/java/com/example/sportnearby/BookingPage.java) | Выбор пары, повтор, перенос, расчёт стоимости и отправка заявки. |
| [BookingDetails.java](app/src/main/java/com/example/sportnearby/BookingDetails.java) | Карточка отдельной тренировки, статус, подтверждение, отказ или отмена. |
| [SchedulePage.java](app/src/main/java/com/example/sportnearby/SchedulePage.java) | Расписание, фильтр даты и переключение между историей и предстоящими занятиями. |
| [ProviderDashboard.java](app/src/main/java/com/example/sportnearby/ProviderDashboard.java) | Кабинеты тренера и площадки, статистика, заявки и фильтры. |
| [LocalDb.java](app/src/main/java/com/example/sportnearby/LocalDb.java) | Создаёт и обновляет таблицы SQLite. Проверяет данные входа. Вложенный класс `Bookings` читает и сохраняет заявки, решения и рабочий график. |
| [WorkWeek.java](app/src/main/java/com/example/sportnearby/WorkWeek.java) | Описывает 7 дней с вариантами начала каждые 30 минут с 07 до 22 часов по Москве. Длительность занятия — час. |
| [CoachHours.java](app/src/main/java/com/example/sportnearby/CoachHours.java) | Редактор рабочих часов тренера для выбранной площадки. |
| [Agenda.java](app/src/main/java/com/example/sportnearby/Agenda.java) | Рисует календарь, отмечает дни с занятиями, помогает выбирать дату и время и искать следующий доступный интервал. |
| [BookingStatus.java](app/src/main/java/com/example/sportnearby/BookingStatus.java) | Вычисляет текущий статус по подтверждениям, отмене, отказу и времени. Здесь же заданы подписи статусов. |
| [BookingAlerts.java](app/src/main/java/com/example/sportnearby/BookingAlerts.java) | Планирует напоминания, реагирует на изменение заявок и системные события, показывает разрешённые уведомления. |
| [RequestFilter.java](app/src/main/java/com/example/sportnearby/RequestFilter.java) | Решает, подходит ли заявка под выбранную дату, время и статус. |
| [TrainingPrice.java](app/src/main/java/com/example/sportnearby/TrainingPrice.java) | Форматирует цену для показа. Расчёт суммы новой заявки находится в `VenueCatalog.cost()`. |
| [TrainingSlots.java](app/src/main/java/com/example/sportnearby/TrainingSlots.java) | Содержит прежний фиксированный набор времени. Он используется в тестах. Текущую форму записи смотри в `Agenda` и `WorkWeek`. |

### Активность

| Файл | За что отвечает |
| --- | --- |
| [StepService.java](app/src/main/java/com/example/sportnearby/StepService.java) | Принимает события датчика телефона в `onSensorChanged()` и сохраняет дневной счётчик. |
| [StepTotals.java](app/src/main/java/com/example/sportnearby/StepTotals.java) | Формирует ключ дня, вычисляет прирост шагов и приблизительные показатели расстояния и энергозатрат по фиксированным коэффициентам. |
| [TrackerPage.java](app/src/main/java/com/example/sportnearby/TrackerPage.java) | Показывает сводку и подробный экран, управляет включением счётчика и ручным вводом. |

## 4. Что ещё есть в проекте

- [res/values](app/src/main/res/values) и [res/values-night](app/src/main/res/values-night) содержат ресурсы тем, в том числе цвета. Значение `?attr/sportAccent` в XML берётся из текущей темы.
- [res/drawable](app/src/main/res/drawable) и [res/drawable-nodpi](app/src/main/res/drawable-nodpi) содержат графику. В [res/anim](app/src/main/res/anim) лежат анимации. Переходы между вкладками также настраиваются в `PageHost`.
- [settings.gradle.kts](settings.gradle.kts) подключает модули. [build.gradle.kts](build.gradle.kts) задаёт общие настройки сборки, [app/build.gradle.kts](app/build.gradle.kts) — версию приложения, настройки Android и библиотеки. В [gradle/libs.versions.toml](gradle/libs.versions.toml) находятся версии зависимостей. Расширение `.kts` относится к настройкам сборки Gradle. Логика приложения написана на Java.
- [app/src/test](app/src/test/java/com/example/sportnearby) содержит проверки отдельных правил. Например, `BookingStatusTest` проверяет статусы, `VenueCatalogTest` — каталог. [LocalDbTest.java](app/src/androidTest/java/com/example/sportnearby/LocalDbTest.java) проверяет операции с базой в Android.
- Файлы в `build/` создаёт сборка. Исходники для редактирования ищи в `app/src/main/`.
- [ScreenTest.java](app/src/test/java/com/example/sportnearby/ScreenTest.java) проверяет переходы между страницами. [PageNavigationTest.java](app/src/androidTest/java/com/example/sportnearby/PageNavigationTest.java) на эмуляторе проверяет вход, поиск, профиль и обработку одной заявки в трёх ролях в отдельной тестовой базе.

## 5. Практика на пять минут без изменения кода

1. В [BookingPage.java](app/src/main/java/com/example/sportnearby/BookingPage.java) найди `a.bookings.reserve(` внутри `submit()`. Щёлкни по полю слева от номера строки, чтобы поставить точку останова.
2. Запусти приложение в режиме **Debug**. Под ролью спортсмена выбери свободное время и отправь заявку. На паузе посмотри значения `site.name`, `coach`, `date` и `moveId`.
3. Открой [LocalDb.java](app/src/main/java/com/example/sportnearby/LocalDb.java) и поставь вторую точку внутри `reserve()` на `db.beginTransaction()`. Нажми **Resume** и посмотри, как те же значения попали в метод базы. Снова нажми **Resume**.
4. В [SchedulePage.java](app/src/main/java/com/example/sportnearby/SchedulePage.java) поставь точку на `a.agenda.calendar(` и открой «Расписание». В `entries` будут записи, которые вернула база.
5. Сними точки останова и продолжи выполнение.
