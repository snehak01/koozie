package com.apinvoice.datastore.repoModule;

import com.apinvoice.datastore.dsRepository.InputRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;

import java.sql.SQLException;

public class InputRepoModule implements OdfModule {

    public InputRepository transactionRepository(ConnectionSource connectionSource) throws SQLException {
        return new InputRepository(connectionSource);
    }
}