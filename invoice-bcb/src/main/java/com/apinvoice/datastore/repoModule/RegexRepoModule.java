package com.apinvoice.datastore.repoModule;

import java.sql.SQLException;

import javax.inject.Singleton;

import org.codejargon.feather.Provides;

import com.apinvoice.datastore.dsRepository.RegexRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;

public class RegexRepoModule implements OdfModule {
    @Provides
    @Singleton
    public RegexRepository regexRepository(ConnectionSource connectionSource) throws SQLException {
        return new RegexRepository(connectionSource);
    }
}
