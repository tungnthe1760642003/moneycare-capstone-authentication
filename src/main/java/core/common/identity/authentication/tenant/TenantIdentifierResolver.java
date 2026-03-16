package core.common.identity.authentication.tenant;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;
import core.common.identity.authentication.utils.CommonConstants;
@Component
public class TenantIdentifierResolver implements CurrentTenantIdentifierResolver {
    @Override
    public String resolveCurrentTenantIdentifier() {
        String tenantId = TenantContext.getTenant();
        return (tenantId != null) ? tenantId : CommonConstants.TENANT_DEFAULT;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
