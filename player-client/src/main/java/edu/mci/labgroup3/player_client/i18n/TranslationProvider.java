package edu.mci.labgroup3.player_client.i18n;

import com.vaadin.flow.i18n.I18NProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Connects Vaadin's translation mechanism ({@code getTranslation(...)} in components)
 * to Spring's {@link MessageSource}, which reads {@code messages*.properties}.
 */
@Component
@RequiredArgsConstructor
public class TranslationProvider implements I18NProvider {

    private final MessageSource messageSource;

    /**
     * Locales for which message files exist. The first entry is used by Vaadin
     * when the browser language matches none of them.
     *
     * @return the supported locales, German first
     */
    @Override
    public List<Locale> getProvidedLocales() {
        return List.of(Locale.GERMAN, Locale.ENGLISH);
    }

    @Override
    public String getTranslation(String key, Locale locale, Object... params) {
        // A visible marker instead of an exception, so a missing key does not break the whole page.
        return messageSource.getMessage(key, params, "!" + key + "!", locale);
    }
}