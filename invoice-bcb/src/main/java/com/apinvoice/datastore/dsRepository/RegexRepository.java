package com.apinvoice.datastore.dsRepository;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.RegexModel;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;
import org.slf4j.Logger;

import javax.inject.Inject;
import java.sql.SQLException;

public class RegexRepository extends OrmLiteRepository<RegexModel> {

    @Inject
    public RegexRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, RegexModel.class);
    }

    public String getByName(String regexName, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(Constants.REGEXP)
                .where()
                .like(Constants.REGEX_NAME, regexName)
                .query().get(0).getRegexPattern();
    }
}