package core.common.identity.authentication.utils;

/**
 * Created on Viet Duc, 2025
 *
 * @author Duc
 */
public class CommonConstants {

	// FIXME : Customize security constants for your application.

	/**
	 * Token expiration time 1 days.
	 */
    public static final String ACCESS_TOKEN = "ACCESS_TOKEN";

	public static final String DOMAIN ="money-care.com.vn";

    public static final String TENANT_HEADER = "X-Tenant-ID";

	public static final String TENANT_DEFAULT = "public";

	public static final String PACKAGE_BASE= "core.common.identity.authentication";

	public static final String ENTITY_MANAGER_FACTORY = "entityManagerFactory";

	private CommonConstants() {

		throw new UnsupportedOperationException();
	}

}
