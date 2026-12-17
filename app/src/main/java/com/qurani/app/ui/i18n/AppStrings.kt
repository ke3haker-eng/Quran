package com.qurani.app.ui.i18n

import com.qurani.app.data.model.AppLanguage

interface AppStrings {
    val appName: String
    val bismillah: String
    val tabPractice: String
    val tabMushaf: String
    val tabScores: String
    val tabProfile: String
    val recite: String
    val listening: String
    val loadingModel: String
    val juzLabel: String
    val pageLabel: String
    val surahLabel: String
    val surahsTab: String
    val juzsTab: String
    val pagesTab: String
    val searchSurahPlaceholder: String
    val jumpToPageBtn: String
    val makkiLabel: String
    val madaniLabel: String
    val searchPlaceholder: String
    val noResults: String
    val readingTab: String
    val translationTab: String
    val wordsTab: String
    val pageColour: String
    val themeNight: String
    val themeCharcoal: String
    val themeSepia: String
    val themePaper: String
    val textColour: String
    val toneStandard: String
    val toneSoft: String
    val toneWarm: String
    val fontStyleLabel: String
    val fontKfgqpcHafsV30: String
    val fontUthmanic: String
    val fontAmiri: String
    val fitMushaf15Lines: String
    val fitMushaf15LinesDesc: String
    val pinchToZoom: String
    val pinchToZoomDesc: String
    val resetToDefaults: String
    val resetToDefaultsDesc: String
    val resetConfirmTitle: String
    val resetConfirmBody: String
    val resetConfirmBtn: String
    val resetDoneMsg: String
    val endAyahLabel: String
    val selectSurahLabel: String
    val hifzMaskWordsOption: String
    val hifzRangeCompleteTitle: String
    val hifzRangeAccuracyLabel: String
    val repeatRangeBtn: String
    val arabicSize: String
    val meaningSize: String
    val lineSpacing: String
    val recitationAndScreen: String
    val followMyRecitation: String
    val followMyRecitationDesc: String
    val showMistakes: String
    val lockSurahNoJump: String
    val lockSurahNoJumpDesc: String
    val autoLockSurahLabel: String
    val autoLockSurahDesc: String
    val noiseSuppressionLabel: String
    val noiseSuppressionDesc: String
    val strictHifzLabel: String
    val strictHifzDesc: String
    val mistakeHifzRetryMsg: String
    val unlockSurahHint: String
    val surahLockedShort: String
    val fastResponseLabel: String
    val fastResponseDesc: String
    val verificationLevelLabel: String
    val verificationLenient: String
    val verificationBalanced: String
    val verificationStrict: String
    val recitationPaceLabel: String
    val paceFast: String
    val paceBalanced: String
    val paceSlow: String
    val autoSkipMistakesLabel: String
    val autoSkipMistakesDesc: String
    val doubleTapFullscreenLabel: String
    val doubleTapFullscreenDesc: String
    val surahUnlockedShort: String
    val lockSurahBtnDesc: String
    val longPressHelpHint: String
    val settingHelpImpactPrefix: String
    val settingsSectionTracking: String
    val settingsSectionHifz: String
    val settingsSectionDisplayScreen: String
    val settingsSectionAudioScroll: String
    val audioManagerTitle: String
    val audioManagerSubtitle: String
    val reciterLabel: String
    val wifiOnlyDownload: String
    val downloadSurah: String
    val downloadedLabel: String
    val bundledLabel: String
    val storageUsedLabel: String
    val wifiRequiredError: String
    val hintFirstLetter: String
    val errorAlertLabel: String
    val errorAlertDesc: String
    val mistakeExpectedPrefix: String
    val mistakeHeardPrefix: String
    val tajweedColours: String
    val tajweedColoursDesc: String
    val hifzHideMode: String
    val hifzHideModeDesc: String
    val spotlightMode: String
    val spotlightModeDesc: String
    val lineLockedMode: String
    val lineLockedModeDesc: String
    val hintNextWord: String
    val tafsirTitle: String
    val bookmarkAdd: String
    val bookmarkRemove: String
    val noteLabel: String
    val notePlaceholder: String
    val shareAyahCard: String
    val bookmarksTitle: String
    val bookmarksEmpty: String
    val khatmahTitle: String
    val khatmahDailyPages: String
    val khatmahRemainingDays: String
    val hifzRangeTitle: String
    val hifzRangeSubtitle: String
    val startAyahLabel: String
    val startDrillBtn: String
    val audioSpeedLabel: String
    val audioLoopLabel: String
    val mutashabihatTitle: String
    val mutashabihatSubtitle: String
    val weakAreasTitle: String
    val weakAreasEmpty: String
    val azkarTitle: String
    val azkarSubtitle: String
    val reciteTogetherTitle: String
    val reciteTogetherSubtitle: String
    val playSurahAudio: String
    val stopAudio: String
    val readingCursor: String
    val cursorGlow: String
    val cursorGlass: String
    val hideControls: String
    val hideControlsDesc: String
    val keepScreenOn: String
    val arabicPageHeadings: String
    val arabicPageHeadingsDesc: String
    val autoScroll: String
    val sensitivity: String
    val scrollSpeed: String
    val salaamGreeting: String
    val beginAgainHint: String
    val continueBtn: String
    val todayTitle: String
    val allGoals: String
    val alKahfGoal: String
    val everyFriday: String
    val practiceSection: String
    val imitateTitle: String
    val imitateSubtitle: String
    val customTextsTitle: String
    val customTextsSubtitle: String
    val addText: String
    val importFile: String
    val titleLabel: String
    val categoryLabel: String
    val bodyLabel: String
    val saveBtn: String
    val cancelBtn: String
    val deleteBtn: String
    val editBtn: String
    val scoresTitle: String
    val totalXp: String
    val totalAyat: String
    val totalMinutes: String
    val totalSessions: String
    val streakDays: String
    val profileTitle: String
    val languageSetting: String
    val dailyReminders: String
    val dailyRemindersDesc: String
    val userNameLabel: String
    val micWelcomeTitle: String
    val micWelcomeDesc: String
    val allowMicBtn: String
    val ayahsCount: String
    val sampleArabicWord: String
    val voicePacksTitle: String
    val voicePacksSubtitle: String
    val voicePackActiveBadge: String
    val voicePackActivateBtn: String
    val voicePackDownloadBtn: String
    val voicePackPauseBtn: String
    val voicePackResumeBtn: String
    val voicePackCancelBtn: String
    val voicePackDeleteBtn: String
    val voicePackEffectivenessLabel: String
    val voicePackDrawbacksLabel: String
    val maddHintsLabel: String
    val maddHintsDesc: String
    val tashkeelFixLabel: String
    val tashkeelFixDesc: String
    val uthmaniMarksFixLabel: String
    val uthmaniMarksFixDesc: String
    val justifyMushafLinesLabel: String
    val justifyMushafLinesDesc: String
    val hifzErrorPolicyLabel: String
    val hifzPolicyStrict: String
    val hifzPolicyAutoSkip: String
    val hifzMaskStyleLabel: String
    val hifzMaskDotted: String
    val hifzMaskPill: String
    val hifzMaskFaint: String
    val prioritizeForwardLabel: String
    val prioritizeForwardDesc: String
    val floatingMicLabel: String
    val floatingMicDesc: String
    val floatingMicDraggableLabel: String
    val floatingMicDraggableDesc: String
    val manageVoicePacksBtn: String
    val accentColorLabel: String
    val voiceSearchHoldHint: String
    val voiceSearchResultsTitle: String
    val disabledInFit15Note: String
    val voicePackErrorShort: String
    val voiceDiagnosticsTitle: String
    val copyErrorBtn: String
    val copiedToastMsg: String
    val fallbackBuiltinBtn: String
    val stayInAyahContextLabel: String
    val stayInAyahContextDesc: String
    val fontMadani15Qpc: String
    val fontMadaniQcfV2: String
    val qcfPackTitle: String
    val qcfPackDesc: String
    val qcfPackDownloadBtn: String
    val qcfPackReady: String
    val qcfPackDownloading: String
    val hifzEyeToggleDesc: String
    val hifzMistakesReportTitle: String
    val hifzNoMistakesMsg: String
    val hifzExpectedLabel: String
    val hifzSpokenLabel: String
    val hifzReasonLabel: String
    val hifzPolicyFreeFlow: String
    val hifzPolicyAccurate: String
    val hifzRevealAnimLabel: String
    val hifzRevealAnimDesc: String
    val pageTransitionLabel: String
    val transBookCurl: String
    val transDepthFade: String
    val transCardStack: String
    val transSnappySlide: String
    val transInstant: String
    val autoAdvanceSurahEndLabel: String
    val autoAdvanceSurahEndDesc: String
    val multiSelectLabel: String
    val downloadSelectedBtn: String
    val downloadJuzLabel: String
    val addSurahRangeBtn: String
    val selectedRangesLabel: String
    val recitationHistoryTitle: String
    val recitationHistoryDesc: String
    val noRecitationHistory: String
    val clearHistoryBtn: String
    val accuracyLabel: String
    val mistakesLogLabel: String
    val retryThisSurahBtn: String
}

private object ArabicStrings : AppStrings {
    override val appName = "قرآني"
    override val bismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"
    override val tabPractice = "التدريب"
    override val tabMushaf = "المصحف"
    override val tabScores = "الإنجازات"
    override val tabProfile = "حسابي"
    override val recite = "تلاوة"
    override val listening = "جارٍ الاستماع..."
    override val loadingModel = "تجهيز محرك التلاوة..."
    override val juzLabel = "الجزء"
    override val pageLabel = "صفحة"
    override val surahLabel = "سورة"
    override val surahsTab = "السور"
    override val juzsTab = "الأجزاء"
    override val pagesTab = "الصفحات"
    override val searchSurahPlaceholder = "ابحث باسم السورة أو رقمها..."
    override val jumpToPageBtn = "انتقال للصفحة"
    override val makkiLabel = "مكية"
    override val madaniLabel = "مدنية"
    override val searchPlaceholder = "ابحث عن آية أو سورة..."
    override val noResults = "لا توجد نتائج مطابقة"
    override val readingTab = "القراءة"
    override val translationTab = "الترجمة"
    override val wordsTab = "الكلمات"
    override val pageColour = "لون الصفحة"
    override val themeNight = "ليلي"
    override val themeCharcoal = "فحمي"
    override val themeSepia = "سيبيا"
    override val themePaper = "ورقي"
    override val textColour = "لون النص"
    override val toneStandard = "قياسي"
    override val toneSoft = "هادئ"
    override val toneWarm = "دافئ"
    override val fontStyleLabel = "نوع خط المصحف"
    override val fontKfgqpcHafsV30 = "حفص عن عاصم 3.0"
    override val fontUthmanic = "العثماني (المدينة)"
    override val fontAmiri = "أميري قرآن"
    override val fitMushaf15Lines = "تناسب الصفحة (١٥ سطراً)"
    override val fitMushaf15LinesDesc = "يضبط الخط تلقائياً ليظهر كامل الصفحة بعرض الشاشة دون تمرير."
    override val pinchToZoom = "التكبير والتصغير بالأصبعين"
    override val pinchToZoomDesc = "اسحب بأصبعين على صفحة المصحف لتكبير الخط أو تصغيره."
    override val resetToDefaults = "استعادة الإعدادات الافتراضية"
    override val resetToDefaultsDesc = "إرجاع الخط والألوان وخيارات التلاوة للوضع الافتراضي."
    override val resetConfirmTitle = "استعادة الإعدادات الافتراضية؟"
    override val resetConfirmBody = "سيتم إرجاع مظهر المصحف وإعدادات الصوت والتتبع إلى القيم الافتراضية مع الاحتفاظ بنقاطك وعلاماتك."
    override val resetConfirmBtn = "استعادة"
    override val resetDoneMsg = "تمت استعادة الإعدادات الافتراضية"
    override val endAyahLabel = "إلى الآية"
    override val selectSurahLabel = "اختر السورة"
    override val hifzMaskWordsOption = "إخفاء كلمات المقطع (تظهر أثناء التلاوة)"
    override val hifzRangeCompleteTitle = "أحسنت! أتممت تسميع المقطع"
    override val hifzRangeAccuracyLabel = "الدقة"
    override val repeatRangeBtn = "إعادة المقطع"
    override val arabicSize = "حجم الخط العربي"
    override val meaningSize = "حجم المعنى"
    override val lineSpacing = "تباعد الأسطر"
    override val recitationAndScreen = "التلاوة والشاشة"
    override val followMyRecitation = "متابعة تلاوتي"
    override val followMyRecitationDesc = "تقليب الصفحات والتمرير تلقائياً أثناء التلاوة"
    override val showMistakes = "إظهار الأخطاء"
    override val lockSurahNoJump = "قفل السورة ومنع القفز للمتشابهات"
    override val lockSurahNoJumpDesc = "البقاء في السورة الحالية عند الخطأ بدلاً من الانتقال لسورة أخرى"
    override val autoLockSurahLabel = "قفل السورة تلقائياً أثناء التلاوة"
    override val autoLockSurahDesc = "عند فتح المايك والانتظام في سورة يتم قفلها تلقائياً مع زر فك سريع"
    override val noiseSuppressionLabel = "عزل الضوضاء المحيطة"
    override val noiseSuppressionDesc = "تفعيل مرشح عزل الضوضاء والصدى للتركيز على صوت القارئ"
    override val strictHifzLabel = "التحقق الصارم في التسميع الغيبي"
    override val strictHifzDesc = "عدم إظهار الكلمة الخاطئة أو باقي الآية حتى يتم تصحيح الخطأ"
    override val mistakeHifzRetryMsg = "خطأ أو تجاوز — أعد الكلمة أو اطلب تلميحاً"
    override val unlockSurahHint = "مقفلة • اضغط للفك"
    override val surahLockedShort = "مقفلة"
    override val fastResponseLabel = "استجابة فائقة للكلام"
    override val fastResponseDesc = "تتبع فوري كلمة بكلمة وبحث سريع عند بدء التلاوة"
    override val verificationLevelLabel = "نمط التدقيق الصوتي"
    override val verificationLenient = "ميسّر (كلمات)"
    override val verificationBalanced = "متوازن"
    override val verificationStrict = "أحكام ومخارج"
    override val recitationPaceLabel = "سرعة القراءة"
    override val paceFast = "سريعة (حدر)"
    override val paceBalanced = "متوازنة"
    override val paceSlow = "بطيئة (مدود)"
    override val autoSkipMistakesLabel = "تجاوز الأخطاء البسيطة تلقائياً"
    override val autoSkipMistakesDesc = "يتجاوز الكلمة المتعثرة بعد 3 محاولات لتكمل التسميع دون توقف"
    override val doubleTapFullscreenLabel = "ضغطتان لملء الشاشة"
    override val doubleTapFullscreenDesc = "اضغط مرتين في أي مكان بالصفحة لإخفاء أو إظهار الأزرار"
    override val surahUnlockedShort = "قفل"
    override val lockSurahBtnDesc = "اضغط لقفل القراءة على السورة الحالية أو فك القفل"
    override val longPressHelpHint = "تلميح: اضغط مطولاً على أي إعداد لمعرفة وظيفته وتأثيره على بقية الخيارات"
    override val settingHelpImpactPrefix = "تأثيره على الإعدادات الأخرى:"
    override val settingsSectionTracking = "التتبع الصوتي والذكاء الاصطناعي"
    override val settingsSectionHifz = "التسميع الغيبي والتجويد"
    override val settingsSectionDisplayScreen = "الشاشة والتنسيق"
    override val settingsSectionAudioScroll = "الصوت والتمرير"
    override val audioManagerTitle = "تحميل وإدارة السور الصوتية"
    override val audioManagerSubtitle = "اختر القارئ وحمّل أي سورة للاستماع أوفلاين من داخل التطبيق"
    override val reciterLabel = "القارئ"
    override val wifiOnlyDownload = "التحميل عبر Wi-Fi فقط"
    override val downloadSurah = "تحميل السورة"
    override val downloadedLabel = "محمّلة"
    override val bundledLabel = "مدمجة"
    override val storageUsedLabel = "المساحة المستخدمة"
    override val wifiRequiredError = "التحميل مقيد بشبكة Wi-Fi فقط من الإعدادات"
    override val hintFirstLetter = "أول حرف"
    override val errorAlertLabel = "تنبيه فوري عند الخطأ"
    override val errorAlertDesc = "عرض الكلمة المتوقعة مع اهتزاز خفيف عند الخطأ في كلمة أو حرف"
    override val mistakeExpectedPrefix = "المتوقع:"
    override val mistakeHeardPrefix = "المسموع:"
    override val tajweedColours = "ألوان التجويد"
    override val tajweedColoursDesc = "تلوين المدود والغنة والقلقلة داخل الآيات"
    override val hifzHideMode = "وضع التسميع الغيبي"
    override val hifzHideModeDesc = "إخفاء الكلمات وإظهارها تلقائياً عند نطقها"
    override val spotlightMode = "وضع التركيز الليلي"
    override val spotlightModeDesc = "إبراز الآية الحالية وتخفيف إضاءة ما حولها"
    override val lineLockedMode = "محاذاة مصحف المدينة الثابتة"
    override val lineLockedModeDesc = "توسيط وتنسيق الأسطر على نمط المصحف المطبوع"
    override val hintNextWord = "تلميح"
    override val tafsirTitle = "التفسير الميسر"
    override val bookmarkAdd = "حفظ إشارة مرجعية"
    override val bookmarkRemove = "إزالة الإشارة"
    override val noteLabel = "ملاحظة شخصية على الآية"
    override val notePlaceholder = "اكتب ملاحظة أو فائدة تدبرية..."
    override val shareAyahCard = "مشاركة بطاقة الآية"
    override val bookmarksTitle = "الإشارات المرجعية والملاحظات"
    override val bookmarksEmpty = "اضغط مطولاً على أي آية لإضافة إشارة مرجعية أو ملاحظة."
    override val khatmahTitle = "خطة الختمة اليومية"
    override val khatmahDailyPages = "صفحات يومياً"
    override val khatmahRemainingDays = "يوم متبقٍ"
    override val hifzRangeTitle = "تسميع مقطع محدد"
    override val hifzRangeSubtitle = "اختر السورة ورقم الآية وابدأ التسميع الغيبي مع قفل السورة"
    override val startAyahLabel = "البدء من الآية"
    override val startDrillBtn = "بدء التسميع"
    override val audioSpeedLabel = "سرعة التلاوة الصوتية"
    override val audioLoopLabel = "تكرار السورة تلقائياً"
    override val mutashabihatTitle = "متشابهات القرآن"
    override val mutashabihatSubtitle = "مقارنة الآيات المتشابهة لتثبيت الحفظ"
    override val weakAreasTitle = "المراجعة المتباعدة ونقاط الضعف"
    override val weakAreasEmpty = "ممتاز، لا توجد آيات متعثرة حالياً."
    override val azkarTitle = "الأذكار والتسبيح"
    override val azkarSubtitle = "أذكار الصباح والمساء وعداد التسبيح أوفلاين"
    override val reciteTogetherTitle = "تلاوة مشتركة (جهاز واحد)"
    override val reciteTogetherSubtitle = "التناوب آية بآية مع زميلك محلياً"
    override val playSurahAudio = "استماع للسورة (أوفلاين)"
    override val stopAudio = "إيقاف الصوت"
    override val readingCursor = "مؤشر القراءة"
    override val cursorGlow = "توهج"
    override val cursorGlass = "زجاجي"
    override val hideControls = "إخفاء الأزرار أثناء القراءة"
    override val hideControlsDesc = "اضغط على الصفحة لإظهارها مجدداً"
    override val keepScreenOn = "إبقاء الشاشة مضاءة"
    override val arabicPageHeadings = "عناوين الصفحات بالعربية"
    override val arabicPageHeadingsDesc = "عرض أسماء السور والأجزاء والأرقام بالعربية"
    override val autoScroll = "التمرير التلقائي"
    override val sensitivity = "حساسية التتبع الصوتي"
    override val scrollSpeed = "سرعة الانتقال"
    override val salaamGreeting = "السلام عليكم،"
    override val beginAgainHint = "ابدأ ولو بآية واحدة."
    override val continueBtn = "متابعة القراءة"
    override val todayTitle = "ورد اليوم"
    override val allGoals = "كل الأهداف"
    override val alKahfGoal = "سورة الكهف"
    override val everyFriday = "كل جمعة"
    override val practiceSection = "التدريب والحفظ"
    override val imitateTitle = "محاكاة التلاوة (جزء تبارك وعمّ)"
    override val imitateSubtitle = "استمع للتلاوة الأوفلاين وحاكِ القارئ آية بآية"
    override val customTextsTitle = "نصوصي الخاصة"
    override val customTextsSubtitle = "أضف نصوصك أو استورد ملفات txt و json واقرأها بالتتبع الصوتي"
    override val addText = "إضافة نص"
    override val importFile = "استيراد ملف"
    override val titleLabel = "العنوان"
    override val categoryLabel = "التصنيف / الصفحة"
    override val bodyLabel = "النص"
    override val saveBtn = "حفظ"
    override val cancelBtn = "إلغاء"
    override val deleteBtn = "حذف"
    override val editBtn = "تعديل"
    override val scoresTitle = "إحصائيات التلاوة"
    override val totalXp = "نقاط الخبرة"
    override val totalAyat = "الآيات المقروءة"
    override val totalMinutes = "دقائق التلاوة"
    override val totalSessions = "جلسات القراءة"
    override val streakDays = "سلسلة الأيام"
    override val profileTitle = "الإعدادات والحساب"
    override val languageSetting = "لغة التطبيق"
    override val dailyReminders = "التذكير اليومي"
    override val dailyRemindersDesc = "تنبيه يومي لطيف للمحافظة على وردك"
    override val userNameLabel = "اسم القارئ"
    override val micWelcomeTitle = "تفعيل التتبع الصوتي الذكي"
    override val micWelcomeDesc = "يستخدم تطبيق قرآني الميكروفون محلياً 100% بدون إنترنت لتتبع تلاوتك وتظليل الكلمات والتنبيه على الأخطاء."
    override val allowMicBtn = "السماح بالميكروفون والبدء"
    override val ayahsCount = "آية"
    override val sampleArabicWord = "اقْرَأْ"
    override val voicePacksTitle = "حزم الذكاء الاصطناعي الصوتية (أوفلاين)"
    override val voicePacksSubtitle = "حمّل نماذج إضافية من داخل الإعدادات مع إمكانية الإيقاف المؤقت أو الإلغاء ومتابعة التقدم من شريط الإشعارات"
    override val voicePackActiveBadge = "مُفعّل"
    override val voicePackActivateBtn = "تفعيل"
    override val voicePackDownloadBtn = "تحميل"
    override val voicePackPauseBtn = "إيقاف مؤقت"
    override val voicePackResumeBtn = "استئناف"
    override val voicePackCancelBtn = "إلغاء"
    override val voicePackDeleteBtn = "حذف"
    override val voicePackEffectivenessLabel = "الفعالية:"
    override val voicePackDrawbacksLabel = "العيوب:"
    override val maddHintsLabel = "تحليل مدة المدود والغنة (صفر حمل)"
    override val maddHintsDesc = "يستخدم طوابع التوقيت الداخلية للمحرك لضبط توقيت المدود والغنة دون استهلاك إضافي للمعالج"
    override val tashkeelFixLabel = "ضبط مواضع التشكيل والربط (OpenType)"
    override val tashkeelFixDesc = "تفعيل خصائص mark/mkmk وإلغاء تباعد الأحرف لمنع إزاحة الحركات عن مواضعها في الخط العثماني"
    override val uthmaniMarksFixLabel = "تصحيح علامات الإقلاب والصفر المستدير"
    override val uthmaniMarksFixDesc = "إظهار ميم الإقلاب قبل الباء فقط وإزالة الدائرة المنقوطة (◌) في الخط العثماني"
    override val justifyMushafLinesLabel = "محاذاة الأسطر من الجوانب (ضبط كامل)"
    override val justifyMushafLinesDesc = "ملء عرض صفحة المصحف بالكامل بدون فراغات في نهاية السطر عند القراءة"
    override val hifzErrorPolicyLabel = "سياسة التعامل مع أخطاء التسميع"
    override val hifzPolicyStrict = "صارم (توقف حتى التصحيح)"
    override val hifzPolicyAutoSkip = "تجاوز تلقائي بعد 3 محاولات"
    override val hifzMaskStyleLabel = "نمط إخفاء الكلمات في التسميع الغيبي"
    override val hifzMaskDotted = "خط منقّط"
    override val hifzMaskPill = "كبسولة ناعمة"
    override val hifzMaskFaint = "تعتيم خفيف"
    override val prioritizeForwardLabel = "أولوية التقدم ومنع الرجوع للخلف"
    override val prioritizeForwardDesc = "تفضيل الآية التالية عند تشابه الكلمات وعدم الرجوع إلا بتطابق 3 كلمات متتالية"
    override val floatingMicLabel = "ميكروفون عائم في وضع ملء الشاشة"
    override val floatingMicDesc = "إظهار زر ميكروفون شفاف على جانب الشاشة عند إخفاء الأشرطة"
    override val floatingMicDraggableLabel = "السماح بسحب الميكروفون العائم"
    override val floatingMicDraggableDesc = "تحريك زر الميكروفون العائم باللمس لأي مكان على الشاشة"
    override val manageVoicePacksBtn = "إدارة حزم الذكاء الاصطناعي الصوتية"
    override val accentColorLabel = "لون التطبيق الرئيسي"
    override val voiceSearchHoldHint = "استمر بالضغط على الميكروفون للبحث بالصوت ثم أفلت"
    override val voiceSearchResultsTitle = "نتائج البحث الصوتي"
    override val disabledInFit15Note = "يُضبط تلقائياً في وضع صفحة ١٥ سطراً"
    override val voicePackErrorShort = "خطأ في الحزمة"
    override val voiceDiagnosticsTitle = "تشخيص المحرك الصوتي"
    override val copyErrorBtn = "نسخ الخطأ"
    override val copiedToastMsg = "تم نسخ تفاصيل الخطأ"
    override val fallbackBuiltinBtn = "الرجوع للمحرك المدمج"
    override val stayInAyahContextLabel = "تثبيت التتبع في سياق الآية الحالية"
    override val stayInAyahContextDesc = "يمنع القفز إلى كلمات أو آيات مشابهة في الصفحة، ويلتزم بالتدرج داخل الآية سواءً في القراءة أو التسميع"
    override val fontMadani15Qpc = "المدني ١٥ سطراً (QPC)"
    override val fontMadaniQcfV2 = "نسخ قرآني أصيل"
    override val qcfPackTitle = "حزمة خطوط المصحف المدني (QCF V2)"
    override val qcfPackDesc = "خطوط مخصصة لكل صفحة (~65 MB) لعرض رسم المصحف بدقة عالية أوفلاين بعد التحميل مع دعم التكبير والتصغير"
    override val qcfPackDownloadBtn = "تحميل حزمة الخطوط (604 صفحة)"
    override val qcfPackReady = "حزمة QCF V2 جاهزة أوفلاين (604/604)"
    override val qcfPackDownloading = "جارٍ تحميل صفحات الخط:"
    override val hifzEyeToggleDesc = "تبديل وضع التسميع الغيبي فوراً"
    override val hifzMistakesReportTitle = "تقرير الأخطاء وأسبابها"
    override val hifzNoMistakesMsg = "تلاوة متقنة! لم تُسجَّل أي أخطاء في هذا المقطع."
    override val hifzExpectedLabel = "الصواب"
    override val hifzSpokenLabel = "المسموع"
    override val hifzReasonLabel = "السبب"
    override val hifzPolicyFreeFlow = "حر (بدون تقييد)"
    override val hifzPolicyAccurate = "دقيق (احتساب الأخطاء)"
    override val hifzRevealAnimLabel = "تأثير ظهور الكلمات في التسميع"
    override val hifzRevealAnimDesc = "ظهور ناعم ومريح للكلمات عند نطقها في التسميع الغيبي"
    override val pageTransitionLabel = "تأثير تقليب الصفحات"
    override val transBookCurl = "طيّ صفحة 3D"
    override val transDepthFade = "عمق وتلاشي"
    override val transCardStack = "انزلاق متراكب"
    override val transSnappySlide = "انزلاق سريع"
    override val transInstant = "فوري"
    override val autoAdvanceSurahEndLabel = "الانتقال التلقائي عند انتهاء السورة"
    override val autoAdvanceSurahEndDesc = "إذا انتهت السورة المقفولة وأكملت التلاوة ينتقل تلقائياً للسورة التالية"
    override val multiSelectLabel = "تحديد عدة سور"
    override val downloadSelectedBtn = "تحميل المحدد"
    override val downloadJuzLabel = "تحميل جزء كامل"
    override val addSurahRangeBtn = "إضافة سورة للنطاق"
    override val selectedRangesLabel = "المقاطع المختارة للتسميع"
    override val recitationHistoryTitle = "سجل التسميع والأخطاء"
    override val recitationHistoryDesc = "استعرض نتائج جلساتك السابقة ومواضع الأخطاء لمراجعتها"
    override val noRecitationHistory = "لا توجد جلسات تسميع محفوظة بعد."
    override val clearHistoryBtn = "مسح السجل"
    override val accuracyLabel = "الدقة"
    override val mistakesLogLabel = "الأخطاء المسجلة"
    override val retryThisSurahBtn = "إعادة تسميع السورة"
}

private object EnglishStrings : AppStrings {
    override val appName = "Qurani"
    override val bismillah = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"
    override val tabPractice = "Practice"
    override val tabMushaf = "Mushaf"
    override val tabScores = "Scores"
    override val tabProfile = "Profile"
    override val recite = "Recite"
    override val listening = "Listening..."
    override val loadingModel = "Preparing Quran ASR..."
    override val juzLabel = "Juz"
    override val pageLabel = "Page"
    override val surahLabel = "Surah"
    override val surahsTab = "Surahs"
    override val juzsTab = "Juz"
    override val pagesTab = "Pages"
    override val searchSurahPlaceholder = "Search surah name or number..."
    override val jumpToPageBtn = "Go to Page"
    override val makkiLabel = "Meccan"
    override val madaniLabel = "Medinan"
    override val searchPlaceholder = "Search ayah or surah..."
    override val noResults = "No matching verses found"
    override val readingTab = "Reading"
    override val translationTab = "Translation"
    override val wordsTab = "Words"
    override val pageColour = "Page Colour"
    override val themeNight = "Night"
    override val themeCharcoal = "Charcoal"
    override val themeSepia = "Sepia"
    override val themePaper = "Paper"
    override val textColour = "Text Colour"
    override val toneStandard = "Standard"
    override val toneSoft = "Soft"
    override val toneWarm = "Warm"
    override val fontStyleLabel = "Mushaf Font"
    override val fontKfgqpcHafsV30 = "Hafs V3.0 (KFGQPC)"
    override val fontUthmanic = "Uthmanic Hafs"
    override val fontAmiri = "Amiri Quran"
    override val fitMushaf15Lines = "Fit Page (15-Line Mushaf)"
    override val fitMushaf15LinesDesc = "Auto-scales text to fit the entire page width cleanly without scrolling."
    override val pinchToZoom = "Pinch-to-Zoom"
    override val pinchToZoomDesc = "Use two fingers on the Mushaf page to zoom text in or out."
    override val resetToDefaults = "Reset to Default Settings"
    override val resetToDefaultsDesc = "Restore default font, page fit, colors, and tracking options."
    override val resetConfirmTitle = "Reset to Default Settings?"
    override val resetConfirmBody = "This restores Mushaf layout, audio, and voice tracking to defaults while keeping your XP and bookmarks."
    override val resetConfirmBtn = "Reset"
    override val resetDoneMsg = "Settings restored to defaults"
    override val endAyahLabel = "To Ayah"
    override val selectSurahLabel = "Select Surah"
    override val hifzMaskWordsOption = "Hide range words (reveal as recited)"
    override val hifzRangeCompleteTitle = "MashaAllah! Range Completed"
    override val hifzRangeAccuracyLabel = "Accuracy"
    override val repeatRangeBtn = "Repeat Range"
    override val arabicSize = "Arabic Size"
    override val meaningSize = "Meaning Size"
    override val lineSpacing = "Line Spacing"
    override val recitationAndScreen = "Recitation and Screen"
    override val followMyRecitation = "Follow My Recitation"
    override val followMyRecitationDesc = "Turns the page and scrolls smoothly as you recite."
    override val showMistakes = "Show Mistakes"
    override val lockSurahNoJump = "Lock Surah (No Mutashabihat Jump)"
    override val lockSurahNoJumpDesc = "Stay on current Surah instead of jumping to similar verses."
    override val autoLockSurahLabel = "Auto-Lock Surah During Recitation"
    override val autoLockSurahDesc = "Automatically locks onto the active Surah after 4 consecutive words, with 1-tap unlock."
    override val noiseSuppressionLabel = "Ambient Noise Suppression"
    override val noiseSuppressionDesc = "Uses hardware noise & echo filters to isolate the reciter's voice."
    override val strictHifzLabel = "Strict Hifz Gate"
    override val strictHifzDesc = "Freezes cursor and hides remaining words until a slip-up is corrected."
    override val mistakeHifzRetryMsg = "Slip-up — retry word or tap Hint"
    override val unlockSurahHint = "Locked • Tap to unlock"
    override val surahLockedShort = "Locked"
    override val fastResponseLabel = "Ultra-Fast Speech Response"
    override val fastResponseDesc = "Instant word-by-word tracking and faster initial Surah detection"
    override val verificationLevelLabel = "Verification Strictness"
    override val verificationLenient = "Lenient (Words)"
    override val verificationBalanced = "Balanced"
    override val verificationStrict = "Strict (Tajweed)"
    override val recitationPaceLabel = "Recitation Pace"
    override val paceFast = "Fast (Hadr)"
    override val paceBalanced = "Balanced"
    override val paceSlow = "Slow (Madd)"
    override val autoSkipMistakesLabel = "Auto-Skip Minor Slip-ups"
    override val autoSkipMistakesDesc = "Gently advances past a misheard word after 3 tries so recitation never stalls"
    override val doubleTapFullscreenLabel = "Double-Tap Fullscreen"
    override val doubleTapFullscreenDesc = "Double-tap anywhere on the page to hide or show all controls"
    override val surahUnlockedShort = "Lock"
    override val lockSurahBtnDesc = "Tap to lock or unlock reading on the current Surah"
    override val longPressHelpHint = "Tip: Long-press any setting to see its exact behavior and interactions"
    override val settingHelpImpactPrefix = "Effect on other settings:"
    override val settingsSectionTracking = "Voice Tracking & AI"
    override val settingsSectionHifz = "Hifz & Tajweed"
    override val settingsSectionDisplayScreen = "Screen & Layout"
    override val settingsSectionAudioScroll = "Audio & Scrolling"
    override val audioManagerTitle = "Surah Audio Manager"
    override val audioManagerSubtitle = "Pick a reciter and download any Surah offline in-app"
    override val reciterLabel = "Reciter"
    override val wifiOnlyDownload = "Download over Wi-Fi only"
    override val downloadSurah = "Download Surah"
    override val downloadedLabel = "Downloaded"
    override val bundledLabel = "Bundled"
    override val storageUsedLabel = "Storage Used"
    override val wifiRequiredError = "Downloads are restricted to Wi-Fi in Settings"
    override val hintFirstLetter = "1st Letter"
    override val errorAlertLabel = "Instant Mistake Alert"
    override val errorAlertDesc = "Shows expected word and subtle haptic alert on slip-ups."
    override val mistakeExpectedPrefix = "Expected:"
    override val mistakeHeardPrefix = "Heard:"
    override val tajweedColours = "Tajweed Colours"
    override val tajweedColoursDesc = "Highlights madd, ghunnah, and qalqalah in verses."
    override val hifzHideMode = "Hifz Memorization Mode"
    override val hifzHideModeDesc = "Hide words and reveal them automatically as you recite."
    override val spotlightMode = "Spotlight Focus Mode"
    override val spotlightModeDesc = "Dims surrounding verses to focus on your current ayah."
    override val lineLockedMode = "Mushaf Centered Alignment"
    override val lineLockedModeDesc = "Balances line alignment like a printed Mushaf."
    override val hintNextWord = "Hint"
    override val tafsirTitle = "Tafsir Al-Muyassar"
    override val bookmarkAdd = "Bookmark Ayah"
    override val bookmarkRemove = "Remove Bookmark"
    override val noteLabel = "Personal Ayah Note"
    override val notePlaceholder = "Write a reflection or hifz note..."
    override val shareAyahCard = "Share Ayah Card"
    override val bookmarksTitle = "Bookmarks & Notes"
    override val bookmarksEmpty = "Long-press any ayah in the Mushaf to bookmark or add a note."
    override val khatmahTitle = "Daily Khatmah Planner"
    override val khatmahDailyPages = "pages / day"
    override val khatmahRemainingDays = "days left"
    override val hifzRangeTitle = "Hifz Range Drill"
    override val hifzRangeSubtitle = "Pick a surah & starting ayah with Surah Lock enabled"
    override val startAyahLabel = "Start from Ayah"
    override val startDrillBtn = "Start Drill"
    override val audioSpeedLabel = "Audio Playback Speed"
    override val audioLoopLabel = "Loop Surah Audio"
    override val mutashabihatTitle = "Mutashabihat Drill"
    override val mutashabihatSubtitle = "Compare similar verses side by side offline."
    override val weakAreasTitle = "Spaced Repetition & Weak Areas"
    override val weakAreasEmpty = "Great job! No weak verses recorded yet."
    override val azkarTitle = "Azkar & Tasbih"
    override val azkarSubtitle = "Offline morning/evening Azkar and digital counter."
    override val reciteTogetherTitle = "Recite Together (Local)"
    override val reciteTogetherSubtitle = "Take turns ayah by ayah on the same device."
    override val playSurahAudio = "Listen Offline"
    override val stopAudio = "Stop Audio"
    override val readingCursor = "Reading Cursor"
    override val cursorGlow = "Glow"
    override val cursorGlass = "Glass"
    override val hideControls = "Hide Controls While Reading"
    override val hideControlsDesc = "Tap the page to bring them back."
    override val keepScreenOn = "Keep Screen On"
    override val arabicPageHeadings = "Arabic Page Headings"
    override val arabicPageHeadingsDesc = "Display surah, juz and page headings in Arabic."
    override val autoScroll = "Auto-Scroll"
    override val sensitivity = "Voice Sensitivity"
    override val scrollSpeed = "Scroll Speed"
    override val salaamGreeting = "Salaam,"
    override val beginAgainHint = "Begin again. Just one ayah."
    override val continueBtn = "Continue"
    override val todayTitle = "Today"
    override val allGoals = "All Goals"
    override val alKahfGoal = "Al-Kahf"
    override val everyFriday = "Every Friday"
    override val practiceSection = "Practice & Hifz"
    override val imitateTitle = "Imitate (Juz Tabarak & Amma)"
    override val imitateSubtitle = "Offline audio for Surahs 67-114 with live tracking"
    override val customTextsTitle = "My Custom Texts"
    override val customTextsSubtitle = "Add, edit, or import .txt/.json texts with live tracking"
    override val addText = "Add Text"
    override val importFile = "Import File"
    override val titleLabel = "Title"
    override val categoryLabel = "Category / Page"
    override val bodyLabel = "Text Content"
    override val saveBtn = "Save"
    override val cancelBtn = "Cancel"
    override val deleteBtn = "Delete"
    override val editBtn = "Edit"
    override val scoresTitle = "Recitation Scores"
    override val totalXp = "Total XP"
    override val totalAyat = "Ayat Recited"
    override val totalMinutes = "Minutes"
    override val totalSessions = "Sessions"
    override val streakDays = "Day Streak"
    override val profileTitle = "Profile & Settings"
    override val languageSetting = "App Language"
    override val dailyReminders = "Daily Reminders"
    override val dailyRemindersDesc = "One gentle reminder a day."
    override val userNameLabel = "Reader Name"
    override val micWelcomeTitle = "Enable Offline Voice Tracking"
    override val micWelcomeDesc = "Qurani processes your voice 100% offline on-device to highlight every word and alert you on slip-ups."
    override val allowMicBtn = "Allow Microphone & Continue"
    override val ayahsCount = "ayahs"
    override val sampleArabicWord = "اقْرَأْ"
    override val voicePacksTitle = "AI Voice Recognition Packs (Offline)"
    override val voicePacksSubtitle = "Download optional models in-app with pause/resume, cancel, and live notification progress"
    override val voicePackActiveBadge = "Active"
    override val voicePackActivateBtn = "Activate"
    override val voicePackDownloadBtn = "Download"
    override val voicePackPauseBtn = "Pause"
    override val voicePackResumeBtn = "Resume"
    override val voicePackCancelBtn = "Cancel"
    override val voicePackDeleteBtn = "Delete"
    override val voicePackEffectivenessLabel = "Effectiveness:"
    override val voicePackDrawbacksLabel = "Drawbacks:"
    override val maddHintsLabel = "Madd & Ghunnah Timing Hints (Zero Overhead)"
    override val maddHintsDesc = "Uses internal CTC timestamps to refine timing checks without extra CPU load"
    override val tashkeelFixLabel = "Uthmani Tashkeel Alignment (OpenType)"
    override val tashkeelFixDesc = "Enables mark/mkmk OpenType features and 0.sp letter spacing so harakat stay anchored cleanly"
    override val uthmaniMarksFixLabel = "Fix Iqlab Meem & Dotted Circle"
    override val uthmaniMarksFixDesc = "Keeps Iqlab Meem only before Baa and prevents dotted circles (◌) in Uthmanic font"
    override val justifyMushafLinesLabel = "Full-Width Line Justification"
    override val justifyMushafLinesDesc = "Stretches Mushaf lines flush edge-to-edge without trailing gaps in reading view"
    override val hifzErrorPolicyLabel = "Hifz Mistake Handling"
    override val hifzPolicyStrict = "Strict (Hold until fixed)"
    override val hifzPolicyAutoSkip = "Auto-skip after 3 tries"
    override val hifzMaskStyleLabel = "Hifz Word Masking Style"
    override val hifzMaskDotted = "Dotted Line"
    override val hifzMaskPill = "Soft Pill"
    override val hifzMaskFaint = "Faint Hint"
    override val prioritizeForwardLabel = "Prioritize Forward Progress"
    override val prioritizeForwardDesc = "Prefer the next verse on similar phrases; only step back on 3+ consecutive words"
    override val floatingMicLabel = "Floating Mic in Fullscreen"
    override val floatingMicDesc = "Show a translucent mic button on the edge when controls are hidden"
    override val floatingMicDraggableLabel = "Draggable Floating Mic"
    override val floatingMicDraggableDesc = "Drag the fullscreen floating mic anywhere on the screen"
    override val manageVoicePacksBtn = "Manage AI Voice Packs"
    override val accentColorLabel = "App Theme Accent Color"
    override val voiceSearchHoldHint = "Hold mic to search by voice, release to find"
    override val voiceSearchResultsTitle = "Voice Search Matches"
    override val disabledInFit15Note = "Auto-managed in 15-line page mode"
    override val voicePackErrorShort = "Pack Error"
    override val voiceDiagnosticsTitle = "Voice Engine Diagnostics"
    override val copyErrorBtn = "Copy Error"
    override val copiedToastMsg = "Error details copied"
    override val fallbackBuiltinBtn = "Switch to Built-in"
    override val stayInAyahContextLabel = "Stay in Current Ayah Context"
    override val stayInAyahContextDesc = "Prevents jumping to similar words or earlier/later ayahs on the page in both Reading and Hifz modes"
    override val fontMadani15Qpc = "Madani 15-Line (QPC)"
    override val fontMadaniQcfV2 = "Madani Quranic Naskh"
    override val qcfPackTitle = "Madani QCF V2 Font Pack"
    override val qcfPackDesc = "Per-page Mushaf fonts (~65 MB) cached offline with full pinch-to-zoom support"
    override val qcfPackDownloadBtn = "Download Font Pack (604 pages)"
    override val qcfPackReady = "QCF V2 pack ready offline (604/604)"
    override val qcfPackDownloading = "Downloading font pages:"
    override val hifzEyeToggleDesc = "Toggle Hifz hide mode instantly"
    override val hifzMistakesReportTitle = "Mistakes & Causes Report"
    override val hifzNoMistakesMsg = "Flawless recitation! Zero mistakes recorded in this range."
    override val hifzExpectedLabel = "Expected"
    override val hifzSpokenLabel = "Heard"
    override val hifzReasonLabel = "Reason"
    override val hifzPolicyFreeFlow = "Free (No Hold)"
    override val hifzPolicyAccurate = "Accurate (Count Errors)"
    override val hifzRevealAnimLabel = "Word Reveal Animation"
    override val hifzRevealAnimDesc = "Soft, comfortable fade-in glow when revealing recited words"
    override val pageTransitionLabel = "Page Turn Effect"
    override val transBookCurl = "3D Book Curl"
    override val transDepthFade = "Depth Fade"
    override val transCardStack = "Card Stack"
    override val transSnappySlide = "Snappy Slide"
    override val transInstant = "Instant"
    override val autoAdvanceSurahEndLabel = "Auto-advance at Surah end"
    override val autoAdvanceSurahEndDesc = "Continue to the next Surah automatically when a locked Surah finishes"
    override val multiSelectLabel = "Multi-select Surahs"
    override val downloadSelectedBtn = "Download Selected"
    override val downloadJuzLabel = "Download Full Juz"
    override val addSurahRangeBtn = "Add Surah to Plan"
    override val selectedRangesLabel = "Selected Recitation Segments"
    override val recitationHistoryTitle = "Recitation & Mistake Log"
    override val recitationHistoryDesc = "Review past recitation sessions and exact word mistakes"
    override val noRecitationHistory = "No saved recitation sessions yet."
    override val clearHistoryBtn = "Clear Log"
    override val accuracyLabel = "Accuracy"
    override val mistakesLogLabel = "Recorded Mistakes"
    override val retryThisSurahBtn = "Retry Surah"
}

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.AR -> ArabicStrings
    AppLanguage.EN -> EnglishStrings
}
