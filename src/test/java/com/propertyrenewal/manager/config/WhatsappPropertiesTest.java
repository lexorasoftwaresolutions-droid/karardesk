package com.propertyrenewal.manager.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WhatsappPropertiesTest {

    @Test
    void missingProviderMeansLoggingOnly() {
        assertThat(new WhatsappProperties(null, null, null, null, null, null).providerOrDefault()).isEqualTo("LOGGING");
        assertThat(new WhatsappProperties("  ", null, null, null, null, null).providerOrDefault()).isEqualTo("LOGGING");
    }

    @Test
    void providerNameIsNormalised() {
        assertThat(new WhatsappProperties(" meta_cloud ", null, null, null, null, null).providerOrDefault())
                .isEqualTo(WhatsappProperties.PROVIDER_META_CLOUD);
    }
}
