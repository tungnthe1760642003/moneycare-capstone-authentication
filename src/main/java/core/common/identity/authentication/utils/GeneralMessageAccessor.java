package core.common.identity.authentication.utils;

import core.common.identity.authentication.service.MessageSourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Objects;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
@Service
@RequiredArgsConstructor
public class GeneralMessageAccessor {

	private final MessageSourceService messageSource;

	public String getMessage(Locale locale, String key, Object... parameter) {

		if (Objects.isNull(locale)) {
			return messageSource.get(key, parameter, ProjectConstants.VN_LOCALE);
		}

		return messageSource.get(key, parameter, locale);
	}

}
