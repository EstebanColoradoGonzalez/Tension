package com.estebancoloradogonzalez.tension.ui.navigation

import java.net.URLEncoder

object NavigationRoutes {
    const val REGISTER = "register"
    const val HOME = "home"
    const val PROFILE = "profile"
    const val WEIGHT_HISTORY = "weight-history"
    const val SETTINGS = "settings"
    const val EXERCISE_DICTIONARY = "exercise-dictionary"
    const val EXERCISE_DETAIL = "exercise-detail/{exerciseId}"
    /**
     * El formulario de creación, con el mismo destino desde el Diccionario y desde la
     * sesión activa (CA-43.02).
     *
     * El argumento es opcional a propósito: duplicar la pantalla para cambiar qué ocurre al
     * guardar habría sido la peor lectura de la exigencia de que el formulario sea "el mismo,
     * sin recortes".
     */
    const val CREATE_EXERCISE = "create-exercise?sessionId={sessionId}"
    const val TRAINING_PLAN = "training-plan"
    const val ROUTINE_LIST = "routine-list"
    const val ROUTINE_VERSIONS = "routine-versions/{routineId}"
    const val PLAN_VERSION_DETAIL = "plan-version-detail/{routineVersionId}"
    const val EXERCISE_HISTORY = "exercise-history/{exerciseId}"
    const val SESSION_HISTORY = "session-history"
    const val SESSION_DETAIL = "session-detail/{sessionId}"
    const val METRICS = "metrics"
    const val MUSCLE_VOLUME = "muscle-volume"
    const val PROGRESSION_TREND = "progression-trend"
    const val ONE_RM = "one-rm"
    const val ACTIVE_SESSION = "active-session/{sessionId}"
    /**
     * Set registration. `correction=true` opens the same form to correct the last set
     * registered in the session (HU-47); without the argument it registers a new one.
     */
    const val REGISTER_SET = "register-set/{sessionExerciseId}?correction={correction}"

    /**
     * Clave con la que el registro de serie devuelve a la sesión activa el aviso en directo de
     * la serie recién guardada (HU-46, CA-46.05).
     */
    const val SET_NOTICE_RESULT_KEY = "set_notice"
    /** Countdown of the bicycle of a session (HU-55). */
    const val CARDIO_COUNTDOWN = "cardio-countdown/{sessionId}"
    const val SESSION_SUMMARY = "session-summary/{sessionId}"
    const val ALERT_CENTER = "alert-center"
    const val ALERT_DETAIL = "alert-detail/{alertId}"
    const val EXPORT_BACKUP = "export-backup"
    const val IMPORT_BACKUP = "import-backup"
    const val SESSION_PREVIEW = "session-preview/{routineVersionId}/{routineName}/{versionNumber}"
    const val TREE = "tree"

    fun createExerciseRoute(sessionId: Long? = null) =
        if (sessionId == null) "create-exercise" else "create-exercise?sessionId=$sessionId"
    fun exerciseDetailRoute(exerciseId: Long) = "exercise-detail/$exerciseId"
    fun exerciseHistoryRoute(exerciseId: Long) = "exercise-history/$exerciseId"
    fun planVersionDetailRoute(routineVersionId: Long) = "plan-version-detail/$routineVersionId"
    fun activeSessionRoute(sessionId: Long) = "active-session/$sessionId"
    fun registerSetRoute(sessionExerciseId: Long) = "register-set/$sessionExerciseId"
    fun correctSetRoute(sessionExerciseId: Long) = "register-set/$sessionExerciseId?correction=true"
    fun cardioCountdownRoute(sessionId: Long) = "cardio-countdown/$sessionId"
    fun sessionSummaryRoute(sessionId: Long) = "session-summary/$sessionId"
    fun sessionDetailRoute(sessionId: Long) = "session-detail/$sessionId"
    fun alertDetailRoute(alertId: Long) = "alert-detail/$alertId"
    fun sessionPreviewRoute(routineVersionId: Long, routineName: String, versionNumber: Int) =
        "session-preview/$routineVersionId/${URLEncoder.encode(routineName, "UTF-8")}/$versionNumber"
    fun routineVersionsRoute(routineId: Long) = "routine-versions/$routineId"
}
