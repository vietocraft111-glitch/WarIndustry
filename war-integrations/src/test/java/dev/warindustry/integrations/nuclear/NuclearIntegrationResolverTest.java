package dev.warindustry.integrations.nuclear;

import dev.warindustry.core.config.IntegrationSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NuclearIntegrationResolverTest {

    private static NuclearStatus status(boolean enabled, String name, boolean present) {
        return NuclearIntegrationResolver
                .resolve(new IntegrationSettings(enabled, name), plugin -> present)
                .status();
    }

    @Test
    void everyCombinationIsSafe() {
        assertEquals(NuclearStatus.DISABLED, status(false, "Nukes", true));
        assertEquals(NuclearStatus.NOT_CONFIGURED, status(true, "", true));
        assertEquals(NuclearStatus.PLUGIN_MISSING, status(true, "Nukes", false));
        assertEquals(NuclearStatus.ADAPTER_REQUIRED, status(true, "Nukes", true));
    }

    @Test
    void functionsStayOffWithoutAdapterAndOnlyTwoNationsQualify() {
        NuclearIntegration integration = NuclearIntegrationResolver
                .resolve(new IntegrationSettings(true, "Nukes"), plugin -> true);

        assertFalse(integration.isAvailable());
        assertTrue(integration.supportsNation("USSR"));
        assertTrue(integration.supportsNation("usa"));
        assertFalse(integration.supportsNation("france"));
    }
}
