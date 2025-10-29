package com.apinvoice.datastore.repoModule;

import com.apinvoice.datastore.dsRepository.TransactionRepository;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.cdi.OdfModule;
import org.codejargon.feather.Provides;

import javax.inject.Singleton;
import java.sql.SQLException;

public class TransactionRepoModule implements OdfModule {

	@Provides
	@Singleton
	public TransactionRepository inputRepository(ConnectionSource connectionSource) throws SQLException {
		return new TransactionRepository(connectionSource);
	}
}
