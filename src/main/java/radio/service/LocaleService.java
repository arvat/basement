package radio.service;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

@Service
public class LocaleService {
	
	@Autowired
	private MessageSource messageSource;
	
	public static String getLanguage() {
		return LocaleContextHolder.getLocale().getLanguage();
	}
	
	public String getLocale(String fieldName) {
		return messageSource.getMessage(fieldName, null, fieldName, LocaleContextHolder.getLocale());
	}
	
	public String getLocaleWithParam(String fieldName, String[] param) {
		return messageSource.getMessage(fieldName, new Object[] {param}, fieldName, LocaleContextHolder.getLocale());
	}
	
	public String getLocale(String fieldName, String locale) {
		return messageSource.getMessage(fieldName, null, fieldName, locale != null ? Locale.forLanguageTag(locale) : Locale.forLanguageTag(getLanguage()));
	}
}