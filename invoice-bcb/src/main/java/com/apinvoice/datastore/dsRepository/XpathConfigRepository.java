package com.apinvoice.datastore.dsRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.inject.Inject;

import org.slf4j.Logger;

import com.apinvoice.constant.Constants;
import com.apinvoice.datastore.dsModel.XpathConfig;
import com.j256.ormlite.support.ConnectionSource;
import com.workfusion.odf2.core.orm.OrmLiteRepository;

public class XpathConfigRepository extends OrmLiteRepository<XpathConfig> {

    @Inject
    public XpathConfigRepository(ConnectionSource connectionSource) throws SQLException {
        super(connectionSource, XpathConfig.class);
    }

    public List<XpathConfig> getAll() {
        return findAll();
    }

    public String getByKey(String key, Logger log) throws SQLException {
        return this.getDao().queryBuilder().selectColumns(Constants.VALUE)
                .where()
                .like(Constants.KEY, key)
                .query().get(0).getValue();
    }

    public Map<String, String> getXpathConfigurationMap() {
        try {
            return this.getDao().queryForAll().stream().collect(Collectors.toMap(XpathConfig::getKey, XpathConfig::getValue));
        } catch (SQLException e) {
            throw new RuntimeException("Exception occurred in config ds:" + e);
        }
    }
}