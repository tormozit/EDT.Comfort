package tormozit;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;

/**
 * Инициализирует значения по умолчанию настроек плагина.
 * Регистрируется через точку расширения {@code org.eclipse.core.runtime.preferences}
 * в {@code plugin.xml}.
 */
public class ComfortInitializer extends AbstractPreferenceInitializer
{
    @Override
    public void initializeDefaultPreferences()
    {
        ContentAssistSettings settings =
            ContentAssistSettings.getInstance();
        if (settings == null)
            return; // Activator ещё не запущен — нормальная ситуация при первом запуске

        var store = settings.getPreferenceStore();
        store.setDefault(
            ContentAssistSettings.PREF_ENABLED,
            ContentAssistSettings.DEFAULT_ENABLED);
        store.setDefault(
            ContentAssistSettings.PREF_TIMEOUT,
            ContentAssistSettings.DEFAULT_TIMEOUT);
        store.setDefault(
            ComfortSettings.PREF_REPLACE_LIST_FILTERS,
            ComfortSettings.DEFAULT_REPLACE_LIST_FILTERS);
        store.setDefault(
            ComfortSettings.PREF_PROBLEM_VIEW_UPDATE_GATE,
            ComfortSettings.DEFAULT_PROBLEM_VIEW_UPDATE_GATE);
        store.setDefault(
            ComfortSettings.PREF_FILTER_MATCH_COLOR,
            ComfortSettings.DEFAULT_FILTER_MATCH_COLOR);
        store.setDefault(
            ComfortSettings.PREF_DEBUG_LOG,
            ComfortSettings.DEFAULT_DEBUG_LOG);
        store.setDefault(
            ComfortSettings.PREF_LOG_AUTOSCROLL,
            ComfortSettings.DEFAULT_LOG_AUTOSCROLL);
        store.setDefault(
            ComfortSettings.PREF_SERVER_CALL_HIGHLIGHTING_ENABLED,
            ComfortSettings.DEFAULT_SERVER_CALL_HIGHLIGHTING_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_SERVER_CALL_HIGHLIGHTING_COLOR,
            ComfortSettings.DEFAULT_SERVER_CALL_HIGHLIGHTING_COLOR);
        store.setDefault(
            ComfortSettings.PREF_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR,
            ComfortSettings.DEFAULT_SERVER_CALL_CONTEXT_HIGHLIGHTING_COLOR);
        store.setDefault(
            ComfortSettings.PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED,
            ComfortSettings.DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR,
            ComfortSettings.DEFAULT_IMPLICIT_VARIABLE_HIGHLIGHTING_COLOR);
        store.setDefault(
            ComfortSettings.PREF_QUERY_LITERAL_HIGHLIGHTING_ENABLED,
            ComfortSettings.DEFAULT_QUERY_LITERAL_HIGHLIGHTING_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_ECONOMICAL_METHOD_COMMENT,
            ComfortSettings.DEFAULT_ECONOMICAL_METHOD_COMMENT);
        store.setDefault(
            ComfortSettings.PREF_OPENING_VALIDATION_MIN_LINES,
            ComfortSettings.DEFAULT_OPENING_VALIDATION_MIN_LINES);
        store.setDefault(
            ComfortSettings.PREF_BRACKET_CONTENT_HINT_ENABLED,
            ComfortSettings.DEFAULT_BRACKET_CONTENT_HINT_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_BRACKET_CONTENT_HINT_MIN_LINES,
            ComfortSettings.DEFAULT_BRACKET_CONTENT_HINT_MIN_LINES);
        store.setDefault(
            ComfortSettings.PREF_NAPARNIK_REPLY_NOTIFICATION,
            ComfortSettings.DEFAULT_NAPARNIK_REPLY_NOTIFICATION);
        store.setDefault(
            ComfortSettings.PREF_NAPARNIK_ASSIST_ROW_ENABLED,
            ComfortSettings.DEFAULT_NAPARNIK_ASSIST_ROW_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_COLLAPSE_ASSIST_PARAMS,
            ComfortSettings.DEFAULT_COLLAPSE_ASSIST_PARAMS);
        store.setDefault(
            ComfortSettings.PREF_ASSIST_SIDE_HINT_DELAY,
            ComfortSettings.DEFAULT_ASSIST_SIDE_HINT_DELAY);
        ComfortSettings.applyIndentGuideDefaults(store);
        store.setDefault(
            ComfortSettings.PREF_CTRL_CLICK_SELECT_WORD,
            ComfortSettings.DEFAULT_CTRL_CLICK_SELECT_WORD);
        store.setDefault(
            ComfortSettings.PREF_MOXEL_FAST_CELL_NAVIGATION,
            ComfortSettings.DEFAULT_MOXEL_FAST_CELL_NAVIGATION);
        store.setDefault(
            ComfortSettings.PREF_COMPARE_CURRENT_LINES_VISIBLE,
            ComfortSettings.DEFAULT_COMPARE_CURRENT_LINES_VISIBLE);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_DICT_BASE_PATHS,
            ComfortSettings.DEFAULT_SPELLING_DICT_BASE_PATHS);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_BOOTSTRAPPED,
            ComfortSettings.DEFAULT_SPELLING_BOOTSTRAPPED);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_IGNORE_MIXED_BOOTSTRAPPED,
            ComfortSettings.DEFAULT_SPELLING_IGNORE_MIXED_BOOTSTRAPPED);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED,
            ComfortSettings.DEFAULT_SPELLING_IGNORE_DIGITS_BOOTSTRAPPED);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_CHECK_IDENTIFIERS_VISIBLE,
            ComfortSettings.DEFAULT_SPELLING_CHECK_IDENTIFIERS_VISIBLE);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS,
            ComfortSettings.DEFAULT_SPELLING_IGNORE_CAMEL_CASE_ABBREVIATIONS);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_ADD_TO_PROJECT_DICTIONARY,
            ComfortSettings.DEFAULT_SPELLING_ADD_TO_PROJECT_DICTIONARY);
        store.setDefault(
            ComfortSettings.PREF_SPELLING_COMMON_MORPH_PATH,
            ComfortSettings.DEFAULT_SPELLING_COMMON_MORPH_PATH);
        store.setDefault(
            ComfortSettings.PREF_ENABLE_HOVER_HINTS,
            ComfortSettings.DEFAULT_ENABLE_HOVER_HINTS);
        store.setDefault(
            ComfortSettings.PREF_GROUP_COMMON_MODULES_ENABLED,
            ComfortSettings.DEFAULT_GROUP_COMMON_MODULES_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_GROUP_COMMON_MODULES_SUFFIXES_1,
            ComfortSettings.DEFAULT_GROUP_COMMON_MODULES_SUFFIXES_1);
        store.setDefault(
            ComfortSettings.PREF_GROUP_COMMON_MODULES_SUFFIXES_2,
            ComfortSettings.DEFAULT_GROUP_COMMON_MODULES_SUFFIXES_2);
        store.setDefault(
            ComfortSettings.PREF_ALPHABETIC_COMMON_NODE_ENABLED,
            ComfortSettings.DEFAULT_ALPHABETIC_COMMON_NODE_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_ALPHABETIC_METHODS_ENABLED,
            ComfortSettings.DEFAULT_ALPHABETIC_METHODS_ENABLED);
        store.setDefault(
            ComfortSettings.PREF_MD_EDITOR_VERTICAL_TABS,
            ComfortSettings.DEFAULT_MD_EDITOR_VERTICAL_TABS);
        store.setDefault(
            ComfortSettings.PREF_CONTROL_MD_REFERENCES,
            ComfortSettings.DEFAULT_CONTROL_MD_REFERENCES);
    }
}
