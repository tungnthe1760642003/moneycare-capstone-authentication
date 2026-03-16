package core.common.identity.authentication.utils;

import java.util.Locale;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
public final class ProjectConstants {

	// FIXME : Customize project constants for your application.

	public static final String DEFAULT_ENCODING = "UTF-8";

	public static final Locale TURKISH_LOCALE = new Locale.Builder().setLanguage("tr").setRegion("TR").build();

	//public static final Locale VN_LOCALE = new Locale.Builder().setLanguage("vi").setRegion("VN").build();
	public static final Locale VN_LOCALE = new Locale("vi", "VN");

	private ProjectConstants() {

		throw new UnsupportedOperationException();
	}

}
