package com.example.i18n

import com.example.game.FormationKind
import com.example.game.MapId
import com.example.game.RewardRelicId
import com.example.game.WeatherType

fun getStrings(lang: LangCode): UiStrings = when (lang) {
    LangCode.EN -> EN_STRINGS
    LangCode.RU -> ruStrings()
    LangCode.FR -> frStrings()
    LangCode.DE -> deStrings()
    LangCode.ES -> esStrings()
    LangCode.PT -> ptStrings()
    LangCode.ZH -> zhStrings()
    LangCode.AR -> arStrings()
    LangCode.UK -> ukStrings()
    LangCode.JA -> jaStrings()
    LangCode.PL -> plStrings()
    LangCode.IT -> itStrings()
    LangCode.VI -> viStrings()
    LangCode.FA -> faStrings()
    LangCode.ELVISH -> elvishStrings()
    LangCode.ORCISH -> orcishStrings()
}

private fun frStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Margraviat de Nordmark vs Duché de Schwarzwald · STR 1412",
        playBattle = "Entrer au Combat",
        resumeBattle = "Reprendre",
        newBattle = "Nouvelle bataille",
        mainMenu = "Menu",
        difficulty = "Difficulté",
        diffStory = "Récit",
        diffTactician = "Tacticien",
        diffNightmare = "Cauchemar",
        day = "Jour",
        night = "Nuit",
        dayBonus = "+15% Nordmark",
        nightBonus = "+15% Schwarzwald · Brume",
        reset = "Réinit.",
        tuning = "Réglages",
        styleBoard = "Style",
        music = "Musique",
        atkMove = "Atq-Mouv",
        stop = "Stop",
        leap = "Charge",
        holyLight = "Bénédiction",
        sunSlam = "Coup de Masse",
        wave = "Vague",
        raiders = "Ennemis",
        shrine = "Chapelle",
        controlsTitle = "Commandes Tactiques",
        language = "Langue",
        selectMap = "Champ de Bataille",
        nextMap = "Carte Suivante →",
        replayMap = "Rejouer",
        victoryTitle = "Victoire !",
        victoryDesc = "Les troupes du Schwarzwald ont été mises en déroute.",
        defeatTitle = "Défaite",
        defeatDesc = "L'avant-garde est tombée. Reformez les rangs.",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Gué de l'Elbe",
            MapId.MOONWELL_GLADE to "Clairière de Heidelberg",
            MapId.IRONCRAG_PASS to "Passe du Harz",
            MapId.ASHEN_MIRE to "Marais du Spreewald",
            MapId.BLOODTUSK_CITADEL to "Forteresse Schwarzwald",
        ),
        mapHints = mapOf(
            MapId.DUSKWOOD_FORD to "1 Pont · Escarmouche diurne équilibrée",
            MapId.MOONWELL_GLADE to "2 Ponts · Cycle Jour/Nuit dynamique",
            MapId.IRONCRAG_PASS to "Canyon sec · 3 Voies de flanc",
            MapId.ASHEN_MIRE to "Doubles ponts · Îlot brumeux",
            MapId.BLOODTUSK_CITADEL to "Douve pourpre · Siège renforcé",
        ),
    ),
)

private fun deStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Markgrafschaft Nordmark vs. Herzogtum Schwarzwald · Taktik-RTS 1412",
        playBattle = "Schlacht Betreten",
        resumeBattle = "Fortsetzen",
        mainMenu = "Menü",
        difficulty = "Schwierigkeit",
        diffStory = "Geschichte",
        diffTactician = "Taktiker",
        diffNightmare = "Albtraum",
        day = "Tag",
        night = "Nacht",
        dayBonus = "+15% Nordmark",
        nightBonus = "+15% Schwarzwald · Nebel",
        reset = "Neustart",
        tuning = "Feintuning",
        music = "Musik",
        atkMove = "Angr.-Zug",
        stop = "Halt",
        leap = "Sturmangriff",
        holyLight = "Feldsegen",
        sunSlam = "Streitkolbenstoß",
        wave = "Welle",
        raiders = "Feinde",
        shrine = "Kapelle",
        controlsTitle = "Taktische Steuerung",
        language = "Sprache",
        selectMap = "Schlachtfeld-Karte",
        nextMap = "Nächste Karte →",
        replayMap = "Wiederholen",
        victoryTitle = "Sieg!",
        victoryDesc = "Die Truppen des Schwarzwalds wurden zerschlagen.",
        defeatTitle = "Niederlage",
        defeatDesc = "Die Vorhut ist gefallen. Sammelt euch neu.",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Elbfurt",
            MapId.MOONWELL_GLADE to "Heidelberger Lichtung",
            MapId.IRONCRAG_PASS to "Harz-Granitpass",
            MapId.ASHEN_MIRE to "Spreewald-Moor",
            MapId.BLOODTUSK_CITADEL to "Schwarzwaldburg",
        ),
    ),
)

private fun esStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Margraviato de Nordmark vs. Ducado de Schwarzwald · RTS 1412",
        playBattle = "Entrar al Combate",
        resumeBattle = "Reanudar",
        mainMenu = "Menú",
        difficulty = "Dificultad",
        diffStory = "Historia",
        diffTactician = "Táctico",
        diffNightmare = "Pesadilla",
        day = "Día",
        night = "Noche",
        music = "Música",
        atkMove = "Atq-Mov",
        stop = "Alto",
        leap = "Carga",
        holyLight = "Bendición",
        sunSlam = "Golpe de Maza",
        selectMap = "Mapa de Batalla",
        nextMap = "Siguiente Mapa →",
        victoryTitle = "¡Victoria!",
        defeatTitle = "Derrota",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Vado del Elba",
            MapId.MOONWELL_GLADE to "Claro de Heidelberg",
            MapId.IRONCRAG_PASS to "Paso del Harz",
            MapId.ASHEN_MIRE to "Ciénaga de Spreewald",
            MapId.BLOODTUSK_CITADEL to "Fortaleza Schwarzwald",
        ),
    ),
)

private fun ptStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Margraviato de Nordmark vs. Ducado de Schwarzwald · RTS 1412",
        playBattle = "Entrar na Batalha",
        resumeBattle = "Continuar",
        mainMenu = "Menu",
        difficulty = "Dificuldade",
        diffStory = "História",
        diffTactician = "Tático",
        diffNightmare = "Pesadelo",
        day = "Dia",
        night = "Noite",
        music = "Música",
        victoryTitle = "Vitória!",
        defeatTitle = "Derrota",
        selectMap = "Mapa de Batalha",
        nextMap = "Próximo Mapa →",
    ),
)

private fun zhStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "北疆藩侯国 vs 黑林公国 · 1412 中欧战术即时战略",
        playBattle = "进入战场",
        resumeBattle = "继续战斗",
        mainMenu = "主菜单",
        difficulty = "难度",
        diffStory = "剧情",
        diffTactician = "战术",
        diffNightmare = "噩梦",
        day = "白昼",
        night = "黑夜",
        dayBonus = "北疆 +15% 攻击",
        nightBonus = "黑林 +15% · 迷雾",
        music = "音乐",
        atkMove = "攻击移动",
        stop = "停止",
        leap = "先锋冲锋",
        holyLight = "战地祝祷",
        sunSlam = "重锤震击",
        selectMap = "战场地图",
        nextMap = "下一张地图 →",
        victoryTitle = "胜利！",
        defeatTitle = "战败",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "易北河渡口",
            MapId.MOONWELL_GLADE to "海德堡林间空地",
            MapId.IRONCRAG_PASS to "哈尔茨花岗岩隘口",
            MapId.ASHEN_MIRE to "施普雷瓦尔德沼泽",
            MapId.BLOODTUSK_CITADEL to "黑林城堡",
        ),
    ),
)

private fun arStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "مارغرافية نوردمارك ضد دوقية شفارتزفالد · حرب 1412 التكتيكية",
        playBattle = "دخول المعركة",
        resumeBattle = "استئناف",
        mainMenu = "القائمة",
        difficulty = "الصعوبة",
        diffStory = "قصة",
        diffTactician = "تكتيكي",
        diffNightmare = "كابوس",
        day = "نهار",
        night = "ليل",
        music = "موسيقى",
        victoryTitle = "نصر!",
        defeatTitle = "هزيمة",
        selectMap = "خريطة المعركة",
        nextMap = "الخريطة التالية ←",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "معبر نهر إلبه",
            MapId.MOONWELL_GLADE to "سهل هايدلبرغ",
            MapId.IRONCRAG_PASS to "ممر جبال هارتس",
            MapId.ASHEN_MIRE to "مستنقع شبريفالد",
            MapId.BLOODTUSK_CITADEL to "قلعة شفارتزفالد",
        ),
    ),
)

private fun ukStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Маркграфство Нордмарк проти Герцогства Шварцвальд · RTS 1412",
        playBattle = "У бій",
        resumeBattle = "Продовжити",
        mainMenu = "Меню",
        difficulty = "Складність",
        diffStory = "Історія",
        diffTactician = "Тактик",
        diffNightmare = "Жахіття",
        day = "День",
        night = "Ніч",
        music = "Музика",
        victoryTitle = "Перемога!",
        defeatTitle = "Поразка",
        selectMap = "Мапа бою",
        nextMap = "Наступна мапа →",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Переправа через Ельбу",
            MapId.MOONWELL_GLADE to "Гайдельберзька галявина",
            MapId.IRONCRAG_PASS to "Гранітний перевал Гарц",
            MapId.ASHEN_MIRE to "Болота Шпреевальда",
            MapId.BLOODTUSK_CITADEL to "Фортеця Шварцвальд",
        ),
    ),
)

private fun jaStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "ノルトマルク辺境伯領 vs シュヴァルツヴァルト公国 · 1412戦術RTS",
        playBattle = "戦場へ",
        resumeBattle = "再開",
        mainMenu = "メニュー",
        difficulty = "難易度",
        diffStory = "ストーリー",
        diffTactician = "タクティシャン",
        diffNightmare = "ナイトメア",
        day = "昼",
        night = "夜",
        music = "音楽",
        victoryTitle = "勝利！",
        defeatTitle = "敗北",
        selectMap = "戦場マップ",
        nextMap = "次のマップ →",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "エルベ川の浅瀬",
            MapId.MOONWELL_GLADE to "ハイデルベルクの空地",
            MapId.IRONCRAG_PASS to "ハルツ花崗岩の峠",
            MapId.ASHEN_MIRE to "シュプレーヴァルト湿地",
            MapId.BLOODTUSK_CITADEL to "シュヴァルツヴァルト城塞",
        ),
    ),
)

private fun plStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Margrabstwo Nordmark vs. Księstwo Schwarzwald · RTS 1412",
        playBattle = "Wejdź do Bitwy",
        resumeBattle = "Wznów",
        mainMenu = "Menu",
        difficulty = "Poziom",
        day = "Dzień",
        night = "Noc",
        victoryTitle = "Zwycięstwo!",
        defeatTitle = "Porażka",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Bród na Łabie",
            MapId.MOONWELL_GLADE to "Polana Heidelbergu",
            MapId.IRONCRAG_PASS to "Przełęcz Harz",
            MapId.ASHEN_MIRE to "Bagna Spreewaldu",
            MapId.BLOODTUSK_CITADEL to "Twierdza Schwarzwald",
        ),
    ),
)

private fun itStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Margraviato del Nordmark vs. Ducato di Schwarzwald · RTS 1412",
        playBattle = "Entra in Battaglia",
        resumeBattle = "Riprendi",
        mainMenu = "Menu",
        difficulty = "Difficoltà",
        day = "Giorno",
        night = "Notte",
        victoryTitle = "Vittoria!",
        defeatTitle = "Sconfitta",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Guado dell'Elba",
            MapId.MOONWELL_GLADE to "Radura di Heidelberg",
            MapId.IRONCRAG_PASS to "Passo dello Harz",
            MapId.ASHEN_MIRE to "Palude dello Spreewald",
            MapId.BLOODTUSK_CITADEL to "Rocca Schwarzwald",
        ),
    ),
)

private fun viStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Phiên Hầu Quốc Nordmark vs. Công Quốc Schwarzwald · Chiến Thuật 1412",
        playBattle = "Vào Trận",
        resumeBattle = "Tiếp Tục",
        mainMenu = "Trình Đơn",
        difficulty = "Độ Khó",
        day = "Ngày",
        night = "Đêm",
        victoryTitle = "Chiến Thắng!",
        defeatTitle = "Thất Bại",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Bến Sông Elbe",
            MapId.MOONWELL_GLADE to "Trảng Rừng Heidelberg",
            MapId.IRONCRAG_PASS to "Đèo Đá Harz",
            MapId.ASHEN_MIRE to "Đầm Lầy Spreewald",
            MapId.BLOODTUSK_CITADEL to "Thành Trì Schwarzwald",
        ),
    ),
)

private fun faStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "مرزبان‌نشین نوردمارک در برابر دوک‌نشین شفارتزفالد · نبرد تاکتیکی ۱۴۱۲",
        playBattle = "ورود به نبرد",
        resumeBattle = "ادامه نبرد",
        mainMenu = "منو",
        difficulty = "سختی",
        day = "روز",
        night = "شب",
        victoryTitle = "پیروزی!",
        defeatTitle = "شکست",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "گذرگاه البه",
            MapId.MOONWELL_GLADE to "چمنزار هایدلبرگ",
            MapId.IRONCRAG_PASS to "تنگه هارتس",
            MapId.ASHEN_MIRE to "باتلاق اشپری‌والد",
            MapId.BLOODTUSK_CITADEL to "دژ شفارتزفالد",
        ),
    ),
)

private fun elvishStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Marcha Borealis contra Ducatus Silvae Nigrae · Bellum 1412",
        playBattle = "Inire Proelium",
        resumeBattle = "Resumere",
        mainMenu = "Tabula",
        difficulty = "Gradus",
        day = "Dies",
        night = "Nox",
        victoryTitle = "Victoria!",
        defeatTitle = "Clades",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Vadum Albis",
            MapId.MOONWELL_GLADE to "Campus Heidelbergensis",
            MapId.IRONCRAG_PASS to "Saltus Hercynius",
            MapId.ASHEN_MIRE to "Palus Sprevae",
            MapId.BLOODTUSK_CITADEL to "Arx Silvae Nigrae",
        ),
    ),
)

private fun orcishStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Markgrafschaft Nordmark gegen Herzogtum Schwarzwald · 1412",
        playBattle = "In de Slacht!",
        resumeBattle = "Wieter",
        mainMenu = "Menü",
        difficulty = "Sworheit",
        day = "Dag",
        night = "Nacht",
        victoryTitle = "Wunnen!",
        defeatTitle = "Verloren!",
    ),
    world = EN_STRINGS.world.copy(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Elv-Furt",
            MapId.MOONWELL_GLADE to "Heidelbarg-Wisch",
            MapId.IRONCRAG_PASS to "Harz-Steenpass",
            MapId.ASHEN_MIRE to "Spreewold-Moor",
            MapId.BLOODTUSK_CITADEL to "Swartwold-Borg",
        ),
    ),
)

private fun ruStrings(): UiStrings = EN_STRINGS.copy(
    core = EN_STRINGS.core.copy(
        subtitle = "Маркграфство Нордмарк против Герцогства Шварцвальд · RTS 1412",
        playBattle = "В бой",
        resumeBattle = "Продолжить бой",
        newBattle = "Новая битва",
        mainMenu = "Меню",
        difficulty = "Сложность",
        diffStory = "История",
        diffTactician = "Тактик",
        diffNightmare = "Кошмар",
        day = "День",
        night = "Ночь",
        dayBonus = "+15% Нордмарк",
        nightBonus = "+15% Шварцвальд · Мгла",
        reset = "Сброс",
        tuning = "Тюнинг",
        styleBoard = "Стиль",
        music = "Музыка",
        atkMove = "Атака-ход",
        stop = "Стоп",
        leap = "Натиск отряда",
        holyLight = "Молитва лекаря",
        sunSlam = "Молот рыцаря",
        wave = "Волна",
        raiders = "Враги",
        shrine = "Часовня",
        controlsTitle = "Тактическое управление",
        language = "Язык",
        selectMap = "Карта сражения",
        nextMap = "Следующая карта →",
        replayMap = "Заново",
        victoryTitle = "Победа!",
        victoryDesc = "Знамёна Шварцвальда повержены, а укрепления взяты штурмом.",
        defeatTitle = "Поражение",
        defeatDesc = "Авангард и ратуша Нордмарка пали. Перегруппируйтесь и ударьте снова.",
        gold = "Золото",
        lumber = "Дерево",
        weather = "Погода",
        weatherLabels = mapOf(
            WeatherType.CLEAR to "Ясно",
            WeatherType.RAIN to "Дождь",
            WeatherType.SNOW to "Снег",
            WeatherType.WIND to "Шторм",
        ),
        confirmLeaveTitle = "Покинуть текущий бой?",
        confirmLeaveBody = "Несохранённый прогресс в этой главе будет потерян. Выйти с поля боя?",
        confirmLeaveYes = "Выйти из боя",
        confirmLeaveStay = "Остаться",
        closeBtn = "Закрыть",
        settingsTitle = "Кампания и настройки",
    ),
    units = EN_STRINGS.units.copy(
        buildMenu = "Стройка",
        trainMenu = "Найм",
        buildingTownHall = "Ратуша",
        buildingBarracks = "Казармы",
        buildingTower = "Башня",
        buildingForge = "Кузница",
        upgradeArmor = "Кованые павезы",
        upgradeWeapons = "Кованые стволы",
        upgradeClerics = "Аптекарские свитки",
        researched = "Готово",
        formation = "Формация",
        formationLabels = mapOf(
            FormationKind.LINE to "Стена щитов",
            FormationKind.WEDGE to "Клин",
            FormationKind.SPREAD to "Рассыпной",
        ),
        creepPact = "Союз со стражем",
        summonGolem = "Призвать стража",
        baseAlert = "База под атакой!",
        bossSpottedAlert = "Замечен Древний Линдвурм!",
        warbossName = "Граф Вольфхарт",
        unitWorker = "Крестьянин",
        unitTank = "Ландскнехт",
        unitMarksman = "Аркебузир",
        unitCleric = "Фельдмедик",
        buildingFarm = "Подворье (+6)",
        buildingAltar = "Капелла курфюрстов",
        buildingWall = "Частокол",
        unitKnight = "Имперский рыцарь",
        unitSorceress = "Алхимик",
        unitGryphon = "Сокольничий",
        unitArchmage = "Гофмагистр",
        blizzard = "Шквальный град",
        healingTotemName = "Знамя лазарета",
        whirlwindName = "Взмах цвайхандера",
        merchantShop = "Ганзейский купец",
        mercCampTitle = "Лагерь наёмников",
        resumeBuild = "Достроить",
        cancelBuild = "Отмена (75%)",
    ),
    world = EN_STRINGS.world.copy(
        objectivesTitle = "Задачи миссии",
        primaryObjective = "Главная",
        bonusObjective = "Доп.",
        questComplete = "Задача выполнена!",
        dismissBriefing = "К оружию!",
        saveGame = "Сохранить",
        loadGame = "Загрузить",
        continueBattle = "Продолжить сохранённый бой",
        saveSlotsTitle = "Слоты сохранения кампании",
        slotEmpty = "Пустой слот",
        codexTitle = "Кодекс и арсенал",
        codexTabTech = "Технологии и Upkeep",
        codexTabUnits = "Войска и герои",
        codexTabWorld = "Мир и реликвии",
        codexTabChronicles = "Летопись",
        modeCampaign = "Кампания",
        modeSkirmish = "Схватка",
        factionLabel = "Княжество",
        factionAlliance = "Маркграфство Нордмарк",
        factionBloodtusk = "Герцогство Шварцвальд",
        worldMap = "Тактическая карта",
        closeMap = "Закрыть карту",
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Брод через Эльбу",
            MapId.MOONWELL_GLADE to "Гейдельбергская поляна",
            MapId.IRONCRAG_PASS to "Перевал Гарц",
            MapId.ASHEN_MIRE to "Топи Шпреевальда",
            MapId.BLOODTUSK_CITADEL to "Крепость Шварцвальд",
        ),
        rewardNames = mapOf(
            RewardRelicId.ELBE_SEAL to "Печать Эльбы",
            RewardRelicId.HANSE_CHARTER to "Ганзейская грамота",
            RewardRelicId.HARZ_SPUR to "Шпора Гарца",
            RewardRelicId.LINDWURM_SCALE to "Чешуя Линдвурма",
            RewardRelicId.EISENKRONE_CROWN to "Железная корона 1412",
        ),
    ),
    sys = EN_STRINGS.sys.copy(
        audioPlayer = "Саундтрек",
    ),
)
