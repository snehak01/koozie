package com.apinvoice.datastore.repoModule;

import java.sql.SQLException;

import javax.inject.Singleton;

import org.codejargon.feather.Provides;

import com.apinvoice.datastore.dsRepository.ConfigRepository;
import com.apinvoice.datastore.dsRepository.XpathConfigRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;

public class ConfigRepoModule implements OdfModule {

    @Provides
    @Singleton
    public ConfigRepository configRepository(ConnectionSource connectionSource) throws SQLException {
        return new ConfigRepository(connectionSource);
    }
    @Provides
    @Singleton
    public XpathConfigRepository xpathConfigRepository(ConnectionSource connectionSource) throws SQLException {
        return new XpathConfigRepository(connectionSource);
    }
}
